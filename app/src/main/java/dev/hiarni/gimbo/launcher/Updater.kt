package dev.hiarni.gimbo.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.PackageInfoCompat
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

// Updates von GitHub
data class UpdateInfo(val version: String, val url: String, val size: Long, val notes: String)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class Installing(val info: UpdateInfo) : UpdateState
    data class Failed(val message: String, val info: UpdateInfo?) : UpdateState
}

object Updater {
    private const val API = "https://api.github.com/repos/Hiarni/Gimbo-Launcher/releases/latest"
    private const val LATEST = "https://github.com/Hiarni/Gimbo-Launcher/releases/latest"
    private const val PREFS = "gimbo"
    private const val KEY_CHECKED = "update_checked_at"
    private const val KEY_INFO = "update_info"
    const val KEY_REOPEN = "update_reopen"
    const val KEY_REOPEN_AT = "update_reopen_at"
    private const val KEY_FAILED = "update_failed_at"
    private const val RETRY_MS = 20 * 60 * 1000L
    private const val ACTION_STATUS = "dev.hiarni.gimbo.launcher.UPDATE_STATUS"
    private const val KEY_CHECKED_VERSION = "update_checked_version"
    private const val CHECK_INTERVAL_MS = 3 * 60 * 60 * 1000L

    var state by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    val available: UpdateInfo?
        get() = when (val s = state) {
            is UpdateState.Available -> s.info
            is UpdateState.Downloading -> s.info
            is UpdateState.Installing -> s.info
            is UpdateState.Failed -> s.info
            else -> null
        }

    val busy: Boolean get() = state is UpdateState.Checking || state is UpdateState.Downloading || state is UpdateState.Installing

    fun currentVersion(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

    fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").split('.', '-').map { it.toIntOrNull() ?: 0 }
        val a = parts(remote)
        val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun restore(context: Context) {
        if (state != UpdateState.Idle) return
        val json = prefs(context).getString(KEY_INFO, null) ?: return
        val info = runCatching {
            val o = JSONObject(json)
            UpdateInfo(o.getString("version"), o.getString("url"), o.getLong("size"), o.optString("notes"))
        }.getOrNull() ?: return
        if (isNewer(info.version, currentVersion(context))) state = UpdateState.Available(info)
    }

    fun dueForCheck(context: Context): Boolean {
        if (busy) return false
        val p = prefs(context)
        val now = System.currentTimeMillis()
        // Nach einem Fehlschlag (kein Netz, GitHub-Limit) nicht bei jedem Home erneut fragen
        if (now - p.getLong(KEY_FAILED, 0L) in 0 until RETRY_MS) return false
        if (p.getString(KEY_CHECKED_VERSION, null) != currentVersion(context)) return true
        val age = now - p.getLong(KEY_CHECKED, 0L)
        return age > CHECK_INTERVAL_MS || age < 0
    }

    // Läuft zu Ende, auch wenn die Seitenleiste vorher geschlossen wird; sonst bliebe der Zustand auf „Suche …“ hängen
    suspend fun check(context: Context): UpdateInfo? = withContext(NonCancellable) { checkNow(context) }

    suspend fun install(context: Context) = withContext(NonCancellable) { installNow(context) }

    private var installingSince = 0L

    // Wurde die Installer-Abfrage ohne Antwort verlassen (z. B. mit Home), kommt keine Rückmeldung: wieder anbieten
    fun releaseStale() {
        val s = state
        if (s is UpdateState.Installing && SystemClock.elapsedRealtime() - installingSince > 60_000L) state = UpdateState.Available(s.info)
    }

    private suspend fun checkNow(context: Context): UpdateInfo? {
        if (busy) return available
        val previous = available
        state = UpdateState.Checking
        val result = withContext(Dispatchers.IO) { runCatching { fetchLatest() } }
        val info = result.getOrNull()
        if (result.isFailure) {
            prefs(context).edit().putLong(KEY_FAILED, System.currentTimeMillis()).apply()
            state = previous?.let { UpdateState.Available(it) }
                ?: UpdateState.Failed(tr("Keine Verbindung zu GitHub", "Can't reach GitHub"), null)
            return previous
        }
        val edit = prefs(context).edit()
            .putLong(KEY_CHECKED, System.currentTimeMillis())
            .remove(KEY_FAILED)
            .putString(KEY_CHECKED_VERSION, currentVersion(context))
        if (info != null && isNewer(info.version, currentVersion(context))) {
            edit.putString(
                KEY_INFO,
                JSONObject().put("version", info.version).put("url", info.url).put("size", info.size).put("notes", info.notes).toString(),
            ).apply()
            state = UpdateState.Available(info)
            return info
        }
        edit.remove(KEY_INFO).apply()
        state = UpdateState.UpToDate
        return null
    }

    private suspend fun installNow(context: Context) {
        val info = available ?: return
        if (state is UpdateState.Downloading || state is UpdateState.Installing) return
        state = UpdateState.Downloading(info, 0f)
        val app = context.applicationContext
        val file = withContext(Dispatchers.IO) { runCatching { download(app, info) }.getOrNull() }
        if (file == null) {
            state = UpdateState.Failed(tr("Download fehlgeschlagen", "Download failed"), info)
            return
        }
        if (!withContext(Dispatchers.IO) { verify(app, file) }) {
            file.delete()
            state = UpdateState.Failed(tr("Die Datei ist kein gültiges Update", "The file isn't a valid update"), info)
            return
        }
        state = UpdateState.Installing(info)
        installingSince = SystemClock.elapsedRealtime()
        val ok = withContext(Dispatchers.IO) { runCatching { commit(app, file) }.isSuccess.also { file.delete() } }
        if (!ok) state = UpdateState.Failed(tr("Installation fehlgeschlagen", "Installation failed"), info)
    }

    fun onInstallStatus(context: Context, intent: Intent) =
        ApkInstall.onStatus(context, intent, onFail = { fail(context, it) })

    private fun fail(context: Context, message: String) {
        prefs(context).edit().remove(KEY_REOPEN).apply()
        state = UpdateState.Failed(message, available)
    }

    private fun fetchLatest(): UpdateInfo? {
        val c = ApkInstall.open(API)
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = c.responseCode
            // GitHub-Limit (60 Anfragen pro Stunde je IPv4-Adresse, bei DS-Lite teilen sich viele Anschlüsse eine):
            // Version aus der Weiterleitung der Release-Seite, Datei unter festem Namen, dann eben ohne Notizen
            if (code == 403 || code == 429) return fetchLatestWithoutApi()
            kotlin.check(code == 200) { "HTTP $code" }
            val root = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val assets = root.optJSONArray("assets") ?: return null
            // Im Release liegt auch die Home-Brücke (für den Fernseher): nur die Launcher-APK nehmen
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name").let { n -> n.startsWith("Gimbo-Launcher") && n.endsWith(".apk") } } ?: return null
            return UpdateInfo(
                version = root.getString("tag_name").removePrefix("v"),
                url = apk.getString("browser_download_url"),
                size = apk.optLong("size"),
                notes = root.optString("body"),
            )
        } finally {
            c.disconnect()
        }
    }

    private fun fetchLatestWithoutApi(): UpdateInfo {
        val c = ApkInstall.open(LATEST).apply {
            instanceFollowRedirects = false
            requestMethod = "HEAD"
        }
        try {
            val code = c.responseCode
            kotlin.check(code in 300..399) { "HTTP $code" }
            val tag = c.getHeaderField("Location").orEmpty().substringAfterLast("/tag/", "").substringBefore('?')
            kotlin.check(tag.isNotEmpty()) { "kein Tag" }
            return UpdateInfo(version = tag.removePrefix("v"), url = "$LATEST/download/Gimbo-Launcher.apk", size = -1L, notes = "")
        } finally {
            c.disconnect()
        }
    }

    private fun download(context: Context, info: UpdateInfo): File {
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "Gimbo-Launcher-${info.version}.apk")
        ApkInstall.download(info.url, info.size, file) { state = UpdateState.Downloading(info, it) }
        return file
    }

    private fun verify(context: Context, file: File): Boolean = runCatching {
        val pm = context.packageManager
        val archive = pm.getPackageArchiveInfo(file.path, 0) ?: return false
        val installed = pm.getPackageInfo(context.packageName, 0)
        archive.packageName == context.packageName &&
            PackageInfoCompat.getLongVersionCode(archive) > PackageInfoCompat.getLongVersionCode(installed)
    }.getOrDefault(false)

    private fun commit(context: Context, file: File) {
        val status = Intent(context, UpdateReceiver::class.java).setAction(ACTION_STATUS)
        try {
            ApkInstall.commit(context, file, context.packageName, status) {
                prefs(context).edit().putBoolean(KEY_REOPEN, true).putLong(KEY_REOPEN_AT, System.currentTimeMillis()).commit()
            }
        } catch (e: Exception) {
            prefs(context).edit().remove(KEY_REOPEN).remove(KEY_REOPEN_AT).apply()
            throw e
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun notesFor(info: UpdateInfo): List<String> = info.notes.lines()
        .map { it.trim() }
        .filter { it.startsWith("- ") }
        .map { line ->
            val text = line.removePrefix("- ")
            val parts = text.split(" · ")
            if (parts.size == 2) (if (I18n.code == "de") parts[0] else parts[1]) else text
        }
}

// Rückmeldung der Installation (eigenes Update oder Update einer anderen App)
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) =
        if (intent.action == AppUpdates.ACTION_STATUS) AppUpdates.onInstallStatus(context, intent) else Updater.onInstallStatus(context, intent)
}
