package dev.hiarni.gimbo.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection

// Updates für andere seitlich geladene Apps aus deren GitHub-Releases (wie das eigene Update, aber für fremde Pakete).
// Kodi fehlt bewusst: die offiziellen APKs gibt es nur als HTML-Verzeichnis auf mirrors.kodi.tv, nicht maschinenlesbar.
data class AppUpdate(
    val pkg: String,
    val label: String,
    val installedVersion: String,
    val latestVersion: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val repo: String,
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data class Downloading(val progress: Float) : AppUpdateState
    data object Installing : AppUpdateState
    data object Done : AppUpdateState
    data class Failed(val message: String) : AppUpdateState
}

object AppUpdates {
    const val ACTION_STATUS = "dev.hiarni.gimbo.launcher.APP_UPDATE_STATUS"
    private const val EXTRA_PKG = "pkg"
    private const val API = "https://api.github.com/repos/"
    private const val PREFS = "app_updates"
    private const val KEY_LIST = "list"
    private const val KEY_CHECKED = "checked_at"
    private const val KEY_FAILED = "failed_at"
    private const val KEY_BACKOFF = "backoff_until"
    private const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L
    private const val RETRY_MS = 20 * 60 * 1000L
    private const val LIMIT_MS = 60 * 60 * 1000L
    private const val LIMIT_MAX_MS = 6 * 60 * 60 * 1000L
    private const val DIR = "app-updates"

    // Für die Oberfläche: verfügbare Updates, laufende Suche, letzter Fehler und der Stand je Paket
    var updates by mutableStateOf<List<AppUpdate>>(emptyList())
        private set
    var checking by mutableStateOf(false)
        private set
    var lastError by mutableStateOf<String?>(null)
        private set
    var states by mutableStateOf<Map<String, AppUpdateState>>(emptyMap())
        private set

    fun stateOf(pkg: String): AppUpdateState = states[pkg] ?: AppUpdateState.Idle

    val busy: Boolean
        get() = checking || states.values.any { it is AppUpdateState.Downloading || it is AppUpdateState.Installing }

    // --- Bekannte Apps ---

    private class Asset(val name: String, val url: String, val size: Long)

    private class Known(
        val pkg: String,
        val label: String,
        val repo: String,
        // true: neuestes passendes Release aus der Liste statt „latest“ (Beta-Versionen sind auf GitHub Vorabversionen)
        val fromList: Boolean,
        val pick: (List<Asset>) -> Asset?,
        val version: (String) -> String = { it.trim().removePrefix("v").removePrefix("V") },
    )

    // Nur Pakete, deren APK auf GitHub liegt; ältere SmartTube-Pakete (com.liskovsoft…, com.teamsmart…) haben andere Namen
    private val known = listOf(
        Known("org.smarttube.stable", "SmartTube", "yuliskov/SmartTube", false, { smartTubeAsset(it, "stable") }) {
            // Stabile Tags heißen „32.80s“, die Version in der App „32.80“
            it.trim().trimEnd('s', 'S')
        },
        Known("org.smarttube.beta", "SmartTube Beta", "yuliskov/SmartTube", true, { smartTubeAsset(it, "beta") }),
        Known("org.jellyfin.androidtv", "Jellyfin", "jellyfin/jellyfin-androidtv", false, { list ->
            // Neben der Release-APK liegen eine Debug-APK (anderes Paket) und ein AAB
            list.firstOrNull { it.name.endsWith("-release.apk") }
        }),
    )

    // SmartTube_stable_32.80_arm64-v8a.apk: passend zur ABI des Geräts, sonst die Universal-Datei (wie der SmartTube-Updater)
    private fun smartTubeAsset(assets: List<Asset>, flavour: String): Asset? {
        val byAbi = assets.filter { it.name.startsWith("SmartTube_${flavour}_") && it.name.endsWith(".apk") }
            .associateBy { it.name.removeSuffix(".apk").split('_', limit = 4).getOrNull(3).orEmpty() }
        return Build.SUPPORTED_ABIS.firstNotNullOfOrNull { byAbi[it] } ?: byAbi["universal"]
    }

    // --- Versionen ---

    private val PRE = Regex("(?i)(?:^|[^a-z])(alpha|beta|rc|dev|pre|preview|snapshot)")
    private val NUMBERS = Regex("^(\\d+(?:\\.\\d+)*)(.*)$")

    private class Version(val nums: List<Long>, val pre: List<Long>?)

    private fun parse(v: String): Version? {
        val m = NUMBERS.find(v.trim().removePrefix("v").removePrefix("V")) ?: return null
        val nums = m.groupValues[1].split('.').map { it.toLongOrNull() ?: return null }
        val rest = m.groupValues[2]
        // Endungen wie „s“ (SmartTube stabil) oder „+build“ zählen nicht, nur echte Vorabversionen
        val pre = if (PRE.containsMatchIn(rest)) Regex("\\d+").findAll(rest).mapNotNull { it.value.toLongOrNull() }.toList() else null
        return Version(nums, pre)
    }

    private fun compare(a: List<Long>, b: List<Long>): Int {
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0L }
            val y = b.getOrElse(i) { 0L }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    // „32.86s“ > „32.80“, „v0.20.2“ > „0.20.1“, „1.0“ = „1.0.0“; eine Vorabversion liegt vor der fertigen gleichen Nummer.
    // Unlesbare Versionen gelten nie als neuer, damit kein Update im Kreis angeboten wird.
    fun isNewer(installed: String, latest: String): Boolean {
        val a = parse(installed) ?: return false
        val b = parse(latest) ?: return false
        val c = compare(b.nums, a.nums)
        if (c != 0) return c > 0
        return when {
            b.pre == null -> a.pre != null
            a.pre == null -> false
            else -> compare(b.pre, a.pre) > 0
        }
    }

    // --- Suche ---

    fun lastChecked(context: Context): Long = prefs(context).getLong(KEY_CHECKED, 0L)

    // Einmal am Tag; nach einem Fehlschlag 20 Minuten Pause, nach einem GitHub-Limit bis zu dessen Ende
    fun dueForCheck(context: Context): Boolean {
        if (busy) return false
        val p = prefs(context)
        val now = System.currentTimeMillis()
        if (now < p.getLong(KEY_BACKOFF, 0L)) return false
        if (now - p.getLong(KEY_FAILED, 0L) in 0 until RETRY_MS) return false
        val age = now - p.getLong(KEY_CHECKED, 0L)
        // Zurückgestellte Uhr: nicht tagelang warten
        return age > CHECK_INTERVAL_MS || age < 0
    }

    // Gespeichertes Ergebnis ohne Netz laden; fällt weg, was inzwischen aktuell oder deinstalliert ist
    fun restore(context: Context) {
        updates = current(context, cached(context))
    }

    // Läuft zu Ende, auch wenn die Oberfläche vorher geschlossen wird
    suspend fun check(context: Context): List<AppUpdate> = withContext(NonCancellable) { checkNow(context.applicationContext) }

    private class RateLimited(val until: Long) : Exception("GitHub-Limit")
    private class NoRelease : Exception("Kein Release")

    private suspend fun checkNow(context: Context): List<AppUpdate> {
        if (checking) return updates
        val p = prefs(context)
        val now = System.currentTimeMillis()
        if (now < p.getLong(KEY_BACKOFF, 0L)) {
            restore(context)
            lastError = tr("GitHub-Limit erreicht, später erneut versuchen", "GitHub limit reached, try again later")
            return updates
        }
        checking = true
        try {
            val installed = known.mapNotNull { k -> installedVersion(context, k.pkg)?.let { k to it } }
            val previous = cached(context).associateBy { it.pkg }
            var failed = false
            var limitedUntil = 0L
            val found = withContext(Dispatchers.IO) {
                val bodies = HashMap<String, String>()
                val list = ArrayList<AppUpdate>()
                for ((k, version) in installed) {
                    // Nach einem Limit nicht weiter anfragen, sonst verlängert GitHub die Sperre; altes Ergebnis behalten
                    if (limitedUntil > 0) {
                        previous[k.pkg]?.let(list::add)
                        continue
                    }
                    // Anders signiert installiert (z. B. aus dem Amazon Appstore): das GitHub-Update ließe sich nie einspielen
                    if (p.getString(FOREIGN + k.pkg, null) == version) continue
                    try {
                        val (latest, asset) = latest(k, bodies) ?: continue
                        if (isNewer(version, latest)) {
                            list += AppUpdate(k.pkg, k.label, version, latest, asset.url, asset.size, k.repo)
                        }
                    } catch (e: RateLimited) {
                        limitedUntil = e.until
                        previous[k.pkg]?.let(list::add)
                    } catch (e: NoRelease) {
                        // Repo ohne Release, umbenannt oder gelöscht: kein Update, aber auch kein Verbindungsfehler
                        // (sonst „Keine Verbindung zu GitHub“ und alle 20 Minuten jede App erneut abgefragt)
                    } catch (e: Exception) {
                        failed = true
                        previous[k.pkg]?.let(list::add)
                    }
                }
                list
            }
            val result = current(context, found)
            val edit = p.edit().putString(KEY_LIST, serialize(result))
            when {
                limitedUntil > 0 -> {
                    edit.putLong(KEY_BACKOFF, limitedUntil)
                    lastError = tr("GitHub-Limit erreicht, später erneut versuchen", "GitHub limit reached, try again later")
                }
                failed -> {
                    edit.putLong(KEY_FAILED, System.currentTimeMillis())
                    lastError = tr("Keine Verbindung zu GitHub", "Can't reach GitHub")
                }
                else -> {
                    edit.putLong(KEY_CHECKED, System.currentTimeMillis()).remove(KEY_FAILED).remove(KEY_BACKOFF)
                    lastError = null
                }
            }
            edit.apply()
            updates = result
            // Alte Fehlermeldungen und „Fertig“ verwerfen, laufende Installationen behalten
            clearFinished()
            withContext(Dispatchers.IO) { cleanup(context, result.map { it.pkg }.toSet()) }
            return result
        } finally {
            checking = false
        }
    }

    // Neueste Version und passende Datei; gleiche Anfragen (beide SmartTube-Pakete) nur einmal stellen
    private fun latest(k: Known, bodies: MutableMap<String, String>): Pair<String, Asset>? {
        val url = API + k.repo + if (k.fromList) "/releases?per_page=20" else "/releases/latest"
        val body = bodies.getOrPut(url) { fetch(url) }
        val releases = if (k.fromList) JSONArray(body).let { a -> (0 until a.length()).map { a.getJSONObject(it) } } else listOf(JSONObject(body))
        for (r in releases) {
            if (r.optBoolean("draft")) continue
            val asset = k.pick(assets(r)) ?: continue
            val version = k.version(r.optString("tag_name"))
            if (version.isNotEmpty()) return version to asset
        }
        return null
    }

    private fun assets(release: JSONObject): List<Asset> {
        val a = release.optJSONArray("assets") ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }.mapNotNull {
            val url = it.optString("browser_download_url")
            if (url.isEmpty()) null else Asset(it.optString("name"), url, it.optLong("size", -1L))
        }
    }

    private fun fetch(url: String): String {
        val c = ApkInstall.open(url)
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = c.responseCode
            if (code == 403 || code == 429) throw RateLimited(limitEnd(c))
            if (code == 404) throw NoRelease()
            kotlin.check(code == 200) { "HTTP $code" }
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    // GitHub nennt das Ende der Sperre in Retry-After (Sekunden) oder X-RateLimit-Reset (Unix-Zeit); begrenzt, falls die Uhr falsch geht
    private fun limitEnd(c: HttpURLConnection): Long {
        val now = System.currentTimeMillis()
        val until = c.getHeaderField("Retry-After")?.trim()?.toLongOrNull()?.let { now + it * 1000 }
            ?: c.getHeaderField("X-RateLimit-Reset")?.trim()?.toLongOrNull()?.let { it * 1000 }
            ?: (now + LIMIT_MS)
        return until.coerceIn(now + 60_000L, now + LIMIT_MAX_MS)
    }

    // --- Installation ---

    private val installingSince = HashMap<String, Long>()

    // Lädt die APK und übergibt sie dem Paket-Installer; true, wenn die Installation (mit Bestätigung des Systems) gestartet ist.
    // Das Ende meldet states (Done oder Failed). onProgress kann vom Hintergrund-Thread kommen.
    suspend fun install(context: Context, update: AppUpdate, onProgress: (Float) -> Unit = {}): Boolean =
        withContext(NonCancellable) { installNow(context.applicationContext, update, onProgress) }

    private suspend fun installNow(context: Context, update: AppUpdate, onProgress: (Float) -> Unit): Boolean {
        val pkg = update.pkg
        val s = stateOf(pkg)
        if (s is AppUpdateState.Downloading || s is AppUpdateState.Installing) return false
        setState(pkg, AppUpdateState.Downloading(0f))
        onProgress(0f)
        val file = withContext(Dispatchers.IO) {
            runCatching {
                download(context, update) {
                    setState(pkg, AppUpdateState.Downloading(it))
                    onProgress(it)
                }
            }.getOrNull()
        }
        if (file == null) {
            setState(pkg, AppUpdateState.Failed(tr("Download fehlgeschlagen", "Download failed")))
            return false
        }
        val problem = withContext(Dispatchers.IO) { verify(context, file, pkg) }
        if (problem != null) {
            file.delete()
            setState(pkg, AppUpdateState.Failed(problem))
            return false
        }
        setState(pkg, AppUpdateState.Installing)
        synchronized(installingSince) { installingSince[pkg] = SystemClock.elapsedRealtime() }
        val status = Intent(context, UpdateReceiver::class.java).setAction(ACTION_STATUS).putExtra(EXTRA_PKG, pkg)
        val ok = withContext(Dispatchers.IO) { runCatching { ApkInstall.commit(context, file, pkg, status) }.isSuccess.also { file.delete() } }
        if (!ok) {
            setState(pkg, AppUpdateState.Failed(tr("Installation fehlgeschlagen", "Installation failed")))
            return false
        }
        return true
    }

    // Wurde die Installer-Abfrage ohne Antwort verlassen (z. B. mit Home), kommt keine Rückmeldung: wieder anbieten
    fun releaseStale() {
        val now = SystemClock.elapsedRealtime()
        states.filterValues { it is AppUpdateState.Installing }.keys.forEach { pkg ->
            val since = synchronized(installingSince) { installingSince[pkg] ?: 0L }
            if (now - since > 60_000L) setState(pkg, AppUpdateState.Idle)
        }
    }

    fun onInstallStatus(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_PKG) ?: return
        ApkInstall.onStatus(
            context, intent,
            onSuccess = { finished(context.applicationContext, pkg) },
            onFail = { setState(pkg, AppUpdateState.Failed(it)) },
        )
    }

    private fun finished(context: Context, pkg: String) {
        setState(pkg, AppUpdateState.Done)
        updates = updates.filter { it.pkg != pkg }
        prefs(context).edit().putString(KEY_LIST, serialize(cached(context).filter { it.pkg != pkg })).apply()
        dir(context).listFiles()?.filter { it.name.startsWith("$pkg-") }?.forEach { it.delete() }
    }

    private fun download(context: Context, update: AppUpdate, onProgress: (Float) -> Unit): File {
        val dir = dir(context).apply { mkdirs() }
        dir.listFiles()?.filter { it.name.startsWith("${update.pkg}-") }?.forEach { it.delete() }
        val file = File(dir, "${update.pkg}-${update.latestVersion.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk")
        ApkInstall.download(update.downloadUrl, update.sizeBytes, file, onProgress)
        return file
    }

    // Nur installieren, was wirklich ein Update der vorhandenen App ist: gleiches Paket, gleiche Signatur, höhere Versionsnummer
    private fun verify(context: Context, file: File, pkg: String): String? {
        val invalid = tr("Die Datei ist kein gültiges Update", "The file isn't a valid update")
        return runCatching {
            val pm = context.packageManager
            val archive = pm.getPackageArchiveInfo(file.path, signatureFlags()) ?: return invalid
            if (archive.packageName != pkg) return invalid
            val installed = pm.getPackageInfo(pkg, signatureFlags())
            if (!sameSigner(installed, archive)) {
                // Bis zu einer anderen installierten Version nicht mehr anbieten (sonst täglich ein vergeblicher Download)
                prefs(context).edit().putString(FOREIGN + pkg, installed.versionName).apply()
                return tr("Die Datei ist anders signiert als die installierte App", "The file is signed differently than the installed app")
            }
            if (PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(installed)) return invalid
            null
        }.getOrDefault(invalid)
    }

    // Beide anfordern: vor Android 11 füllt getPackageArchiveInfo signingInfo nicht zuverlässig (Fire OS 7), dann zählt signatures
    @Suppress("DEPRECATION")
    private fun signatureFlags(): Int =
        if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES else PackageManager.GET_SIGNATURES

    private fun sameSigner(installed: PackageInfo, archive: PackageInfo): Boolean {
        val a = if (Build.VERSION.SDK_INT >= 28) installed.signingInfo else null
        val b = if (Build.VERSION.SDK_INT >= 28) archive.signingInfo else null
        if (Build.VERSION.SDK_INT >= 28 && a != null && b != null) {
            val mine = a.apkContentsSigners?.toSet().orEmpty()
            val theirs = b.apkContentsSigners?.toSet().orEmpty()
            if (mine.isEmpty() || theirs.isEmpty()) return false
            if (mine == theirs) return true
            // Schlüsselwechsel (APK-Signatur v3): die neue Datei führt den bisherigen Schlüssel in ihrer Geschichte
            return !a.hasMultipleSigners() && !b.hasMultipleSigners() && b.signingCertificateHistory?.contains(mine.first()) == true
        }
        @Suppress("DEPRECATION")
        val mine = installed.signatures?.toSet().orEmpty()
        @Suppress("DEPRECATION")
        val theirs = archive.signatures?.toSet().orEmpty()
        return mine.isNotEmpty() && mine == theirs
    }

    // --- Hilfen ---

    // Mehrere Threads (Fortschritt aus dem Download, Rückmeldung des Installers) schreiben den Stand
    @Synchronized
    private fun setState(pkg: String, state: AppUpdateState) {
        states = if (state == AppUpdateState.Idle) states - pkg else states + (pkg to state)
    }

    @Synchronized
    private fun clearFinished() {
        states = states.filterValues { it is AppUpdateState.Downloading || it is AppUpdateState.Installing }
    }

    private fun installedVersion(context: Context, pkg: String): String? =
        runCatching { context.packageManager.getPackageInfo(pkg, 0).versionName }.getOrNull()?.takeIf { it.isNotBlank() }

    // Mit der jetzt installierten Version abgleichen: inzwischen aktualisierte oder entfernte Apps fallen weg
    private fun current(context: Context, list: List<AppUpdate>): List<AppUpdate> = list.mapNotNull { u ->
        val version = installedVersion(context, u.pkg) ?: return@mapNotNull null
        if (prefs(context).getString(FOREIGN + u.pkg, null) == version) return@mapNotNull null
        if (isNewer(version, u.latestVersion)) u.copy(installedVersion = version) else null
    }

    // Geladene APKs von Apps ohne offenes Update wegräumen (Platz im Cache)
    private fun cleanup(context: Context, keep: Set<String>) {
        dir(context).listFiles()?.filter { f -> keep.none { f.name.startsWith("$it-") } }?.forEach { it.delete() }
    }

    private fun dir(context: Context) = File(context.cacheDir, DIR)

    private fun cached(context: Context): List<AppUpdate> = runCatching {
        val a = JSONArray(prefs(context).getString(KEY_LIST, null) ?: return emptyList())
        (0 until a.length()).map { a.getJSONObject(it) }.map {
            AppUpdate(
                it.getString("pkg"), it.getString("label"), it.getString("installed"), it.getString("latest"),
                it.getString("url"), it.optLong("size", -1L), it.getString("repo"),
            )
        }
    }.getOrDefault(emptyList())

    private fun serialize(list: List<AppUpdate>): String = JSONArray().apply {
        list.forEach {
            put(
                JSONObject().put("pkg", it.pkg).put("label", it.label).put("installed", it.installedVersion)
                    .put("latest", it.latestVersion).put("url", it.downloadUrl).put("size", it.sizeBytes).put("repo", it.repo),
            )
        }
    }.toString()

    private const val FOREIGN = "foreign_signer_"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
