package dev.hiarni.gimbo.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.PackageInfoCompat
import android.os.SystemClock
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

// sha256: Prüfsumme der APK, nur gesetzt, wenn sie eine gültige Gimbo-Signatur trägt
data class UpdateInfo(val version: String, val url: String, val size: Long, val notes: String, val sha256: String? = null)

sealed interface UpdateState {
    data object Idle : UpdateState
    // info: schon bekanntes Update, damit sein Knopf während der Suche stehen bleibt
    data class Checking(val info: UpdateInfo?) : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class Installing(val info: UpdateInfo) : UpdateState
    data class Failed(val message: String, val info: UpdateInfo?) : UpdateState
}

object Updater {
    private const val API = "https://api.github.com/repos/Hiarni/Gimbo-Launcher/releases/latest"
    private const val PREFS = "gimbo"
    private const val KEY_CHECKED = "update_checked_at"
    private const val KEY_INFO = "update_info"
    const val KEY_REOPEN = "update_reopen"
    const val KEY_REOPEN_AT = "update_reopen_at"
    private const val KEY_FAILED = "update_failed_at"
    private const val KEY_LIMIT = "update_limit_until"
    private const val RETRY_MS = 20 * 60 * 1000L
    private const val ACTION_STATUS = "dev.hiarni.gimbo.launcher.UPDATE_STATUS"
    private const val KEY_CHECKED_VERSION = "update_checked_version"
    private const val CHECK_INTERVAL_MS = 3 * 60 * 60 * 1000L

    /** Öffentlicher Gimbo-Release-Schlüssel (ECDSA P-256), derselbe in allen Gimbo-Apps. Nie austauschen: sonst nimmt Gimbo kein Update mehr an. */
    const val RELEASE_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEY17IkfehibhVpfmGC4h0kt1b6QXaCzVynZzdr0Ibz7iSvvnkT+8VSGMuR5zUBccxXTsyIMCxtP+lw90BXVDVWg=="

    var state by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    val available: UpdateInfo?
        get() = when (val s = state) {
            is UpdateState.Checking -> s.info
            is UpdateState.Available -> s.info
            is UpdateState.Downloading -> s.info
            is UpdateState.Installing -> s.info
            is UpdateState.Failed -> s.info
            else -> null
        }

    val busy: Boolean get() = state is UpdateState.Checking || state is UpdateState.Downloading || state is UpdateState.Installing

    fun currentVersion(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

    fun restore(context: Context) {
        if (state != UpdateState.Idle) return
        val json = prefs(context).getString(KEY_INFO, null) ?: return
        val info = runCatching {
            val o = JSONObject(json)
            UpdateInfo(o.getString("version"), o.getString("url"), o.getLong("size"), o.optString("notes"), o.optString("sha256").takeIf { it.length == 64 })
        }.getOrNull()?.takeIf { it.sha256 != null } ?: return
        if (AppUpdates.isNewer(currentVersion(context), info.version)) state = UpdateState.Available(info)
    }

    fun dueForCheck(context: Context): Boolean {
        if (busy) return false
        val p = prefs(context)
        val now = System.currentTimeMillis()
        // Nach einem Fehlschlag (kein Netz) nicht bei jedem Home erneut fragen, nach einem GitHub-Limit bis zu dessen Ende
        if (now - p.getLong(KEY_FAILED, 0L) in 0 until RETRY_MS) return false
        if (AppUpdates.limited(p.getLong(KEY_LIMIT, 0L), now)) return false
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
        // Auch von Hand nicht während eines GitHub-Limits fragen: das verlängert es nur
        if (AppUpdates.limited(prefs(context).getLong(KEY_LIMIT, 0L))) {
            state = previous?.let { UpdateState.Available(it) }
                ?: UpdateState.Failed(tr("GitHub-Limit erreicht, später erneut versuchen", "GitHub limit reached, try again later"), null)
            return previous
        }
        state = UpdateState.Checking(previous)
        val result = withContext(Dispatchers.IO) { runCatching { fetchLatest() } }
        val info = result.getOrNull()
        if (result.isFailure) {
            val limit = (result.exceptionOrNull() as? RateLimited)?.until
            val edit = prefs(context).edit()
            if (limit != null) edit.putLong(KEY_LIMIT, limit) else edit.putLong(KEY_FAILED, System.currentTimeMillis())
            edit.apply()
            state = previous?.let { UpdateState.Available(it) } ?: UpdateState.Failed(
                if (limit != null) tr("GitHub-Limit erreicht, später erneut versuchen", "GitHub limit reached, try again later")
                else tr("Keine Verbindung zu GitHub", "Can't reach GitHub"),
                null,
            )
            return previous
        }
        val edit = prefs(context).edit()
            .putLong(KEY_CHECKED, System.currentTimeMillis())
            .remove(KEY_FAILED)
            .remove(KEY_LIMIT)
            .putString(KEY_CHECKED_VERSION, currentVersion(context))
        if (info != null && AppUpdates.isNewer(currentVersion(context), info.version) && info.sha256 == null) {
            edit.remove(KEY_INFO).apply()
            state = UpdateState.Failed(tr("Das Update hat keine gültige Gimbo-Signatur und wird nicht installiert", "The update has no valid Gimbo signature and won't be installed"), null)
            return null
        }
        if (info != null && AppUpdates.isNewer(currentVersion(context), info.version)) {
            edit.putString(
                KEY_INFO,
                JSONObject().put("version", info.version).put("url", info.url).put("size", info.size).put("notes", info.notes)
                    .put("sha256", info.sha256).toString(),
            ).apply()
            state = UpdateState.Available(info)
            return info
        }
        edit.remove(KEY_INFO).apply()
        state = UpdateState.UpToDate
        return null
    }

    private suspend fun installNow(context: Context) {
        // Während einer Suche gedrückt: deren Ende abwarten, dann installieren
        while (state is UpdateState.Checking) delay(100)
        // „Erneut versuchen“ ohne bekanntes Update: noch einmal suchen
        val info = available ?: run { if (state is UpdateState.Failed) checkNow(context); return }
        if (busy) return
        state = UpdateState.Downloading(info, 0f)
        val app = context.applicationContext
        val file = withContext(Dispatchers.IO) { runCatching { download(app, info) }.getOrNull() }
        if (file == null) {
            state = UpdateState.Failed(tr("Download fehlgeschlagen", "Download failed"), info)
            return
        }
        if (!withContext(Dispatchers.IO) { verify(app, file, info) }) {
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

    private class RateLimited(val until: Long) : Exception("GitHub-Limit")

    private fun fetchLatest(): UpdateInfo? {
        val c = ApkInstall.open(API)
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = c.responseCode
            // GitHub-Limit (60 Anfragen pro Stunde je IPv4-Adresse, bei DS-Lite teilen sich viele eine): bis zu dessen Ende
            // warten; ohne die Notizen gäbe es keine Signatur, darum kein Rückfall ohne API
            if (code == 403 || code == 429) throw RateLimited(AppUpdates.limitEnd(c))
            kotlin.check(code == 200) { "HTTP $code" }
            val root = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val assets = root.optJSONArray("assets") ?: return null
            val tag = root.getString("tag_name")
            // Im Release liegen auch Brücke, Kachel und Handy-App: nur die Launcher-APK genau dieser Version
            val name = "Gimbo-Launcher-$tag.apk"
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }.firstOrNull { it.optString("name") == name } ?: return null
            val sha = apk.optString("digest").removePrefix("sha256:").lowercase().takeIf { it.length == 64 }
            val notes = root.optString("body")
            return UpdateInfo(
                version = tag.removePrefix("v"),
                url = apk.getString("browser_download_url"),
                size = apk.optLong("size"),
                notes = notes,
                sha256 = sha.takeIf { trusted(tag, name, sha, notes) },
            )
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

    private fun verify(context: Context, file: File, info: UpdateInfo): Boolean = runCatching {
        if (info.sha256 == null || sha256(file) != info.sha256) return false
        val pm = context.packageManager
        val archive = pm.getPackageArchiveInfo(file.path, 0) ?: return false
        val installed = pm.getPackageInfo(context.packageName, 0)
        archive.packageName == context.packageName &&
            PackageInfoCompat.getLongVersionCode(archive) > PackageInfoCompat.getLongVersionCode(installed)
    }.getOrDefault(false)

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Nur ein Paket genau dieser Version mit gültiger Signatur über seine Prüfsumme: eine alte Signatur trägt kein anderes Paket. */
    fun trusted(tag: String, name: String, sha: String?, notes: String?, key: String = RELEASE_KEY, b64: (String) -> ByteArray = { Base64.decode(it, Base64.DEFAULT) }) =
        sha != null && tag.isNotEmpty() && name.contains("-$tag", ignoreCase = true) && isSigned(notes, name, sha, key, b64)

    /**
     * Am Ende der Release-Notizen steht ein versteckter Block, eine Zeile je Paket: „<Name> <Signatur base64>“, signiert über
     * „<Name>\n<sha256 klein>“ (sign-release.py am PC). Die Signatur kommt als r||s (64 Bytes), Java erwartet DER.
     */
    private fun isSigned(notes: String?, name: String, sha: String, key: String, b64: (String) -> ByteArray): Boolean {
        val m = Regex("^${Regex.escape(name)} ([A-Za-z0-9+/]+={0,2})\\s*$", RegexOption.MULTILINE).find(notes ?: return false) ?: return false
        return runCatching {
            val raw = b64(m.groupValues[1])
            if (raw.size != 64) return false
            fun int(b: ByteArray): ByteArray {
                var i = 0
                while (i < b.size - 1 && b[i] == 0.toByte()) i++
                val v = b.copyOfRange(i, b.size)
                return if (v[0] < 0) byteArrayOf(0) + v else v
            }
            val r = int(raw.copyOfRange(0, 32))
            val s = int(raw.copyOfRange(32, 64))
            val seq = byteArrayOf(2, r.size.toByte()) + r + byteArrayOf(2, s.size.toByte()) + s
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(b64(key))))
                update("$name\n${sha.lowercase()}".toByteArray())
                verify(byteArrayOf(0x30, seq.size.toByte()) + seq)
            }
        }.getOrDefault(false)
    }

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
            // Am letzten Trenner: ein deutscher Punkt darf selbst „·“ enthalten (z. B. „S1 · F2“), der englische nicht
            val cut = text.lastIndexOf(" · ")
            if (cut < 0) text else if (I18n.code == "de") text.substring(0, cut) else text.substring(cut + 3)
        }
}

// Rückmeldung der Installation (eigenes Update oder Update einer anderen App)
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) =
        if (intent.action == AppUpdates.ACTION_STATUS) AppUpdates.onInstallStatus(context, intent) else Updater.onInstallStatus(context, intent)
}
