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

// Updates für andere seitlich geladene Apps aus deren GitHub-Releases.
// Kodi fehlt bewusst: die offiziellen APKs gibt es nur als HTML-Verzeichnis auf mirrors.kodi.tv, nicht maschinenlesbar.
data class AppUpdate(
    val pkg: String,
    val label: String,
    val installedVersion: String,
    val latestVersion: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val repo: String,
    // Aus einem App-Store oder anders signiert: Wechsel (alte Version entfernen, dann installieren), da Android anders signierte Apps nicht überschreibt
    val switch: Boolean = false,
) {
    val change: String get() = "${AppUpdates.shortVersion(installedVersion)} → $latestVersion"
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data class Downloading(val progress: Float) : AppUpdateState
    data object Removing : AppUpdateState
    data object Installing : AppUpdateState
    data object Done : AppUpdateState
    data class Failed(val message: String) : AppUpdateState
}

object AppUpdates {
    const val ACTION_STATUS = "dev.hiarni.gimbo.launcher.APP_UPDATE_STATUS"
    private const val EXTRA_PKG = "pkg"
    private const val EXTRA_PHASE = "phase"
    private const val PHASE_REMOVE = "remove"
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

    // Nur echte Updates zählen für Abzeichen und Anzahl; ein Wechsel steht nur in den App-Updates
    internal var all by mutableStateOf<List<AppUpdate>>(emptyList())   // internal: die Screenshots setzen es
    val updates: List<AppUpdate> get() = all.filter { !it.switch }
    val switches: List<AppUpdate> get() = all.filter { it.switch }
    var checking by mutableStateOf(false)
        private set
    var lastError by mutableStateOf<String?>(null)
        private set
    var states by mutableStateOf<Map<String, AppUpdateState>>(emptyMap())
        private set

    fun stateOf(pkg: String): AppUpdateState = states[pkg] ?: AppUpdateState.Idle

    val busy: Boolean
        get() = checking || states.values.any { it.running }

    private val AppUpdateState.running: Boolean
        get() = this is AppUpdateState.Downloading || this == AppUpdateState.Removing || this == AppUpdateState.Installing

    internal class Asset(val name: String, val url: String, val size: Long)

    internal class Known(
        val pkg: String,
        val label: String,
        val repo: String,
        // true: neuestes passendes Release aus der Liste statt „latest“ (Beta-Versionen sind auf GitHub Vorabversionen)
        val fromList: Boolean,
        val pick: (List<Asset>) -> Asset?,
        val version: (String) -> String = { it.trim().removePrefix("v").removePrefix("V") },
    )

    // Nur Pakete, deren APK auf GitHub liegt; ältere SmartTube-Pakete (com.liskovsoft…, com.teamsmart…) haben andere Namen
    internal val known = listOf(
        Known("org.smarttube.stable", "SmartTube", "yuliskov/SmartTube", false, { smartTubeAsset(it, "stable") }) {
            // Stabile Tags heißen „32.80s“, die Version in der App „32.80“
            it.trim().trimEnd('s', 'S')
        },
        Known("org.smarttube.beta", "SmartTube Beta", "yuliskov/SmartTube", true, { smartTubeAsset(it, "beta") }),
        Known("org.jellyfin.androidtv", "Jellyfin", "jellyfin/jellyfin-androidtv", false, { list ->
            // Neben der Release-APK liegen eine Debug-APK (anderes Paket) und ein AAB
            list.firstOrNull { it.name.endsWith("-release.apk") }
        }),
        // Ephyro (Hiarni/Ephyro): gleicher Gimbo-Schlüssel, daneben liegt dieselbe APK mit Version im Namen
        Known("dev.hiarni.ephyro", "Ephyro", "Hiarni/Ephyro", false, { list -> list.firstOrNull { it.name == "Ephyro.apk" } }),
        // Wholphin nennt sich in der App „1.1.2-0-gc530f5c5“, der Tag heißt „v1.1.2“; isNewer übergeht den Anhang
        Known("com.github.damontecres.wholphin", "Wholphin", "damontecres/Wholphin", false, { wholphinAsset(it) }),
        // Neben der normalen APK liegt eine für gerootete Geräte (anderes Paket)
        Known("com.limelight", "Moonlight", "moonlight-stream/moonlight-android", false, { list ->
            list.firstOrNull { it.name == "app-nonRoot-release.apk" }
        }),
    )

    // Für den Hinweis in den App-Updates, die Beta zählt nicht als eigene App
    val supported: String get() = known.map { it.label.removeSuffix(" Beta") }.distinct().joinToString(", ")

    // SmartTube_stable_32.80_arm64-v8a.apk: passend zur ABI des Geräts, sonst die Universal-Datei
    private fun smartTubeAsset(assets: List<Asset>, flavour: String): Asset? {
        val byAbi = assets.filter { it.name.startsWith("SmartTube_${flavour}_") && it.name.endsWith(".apk") }
            .associateBy { it.name.removeSuffix(".apk").split('_', limit = 4).getOrNull(3).orEmpty() }
        return Build.SUPPORTED_ABIS.firstNotNullOfOrNull { byAbi[it] } ?: byAbi["universal"]
    }

    // Wholphin-armeabi-v7a.apk; daneben liegen dieselben Dateien mit langem Namen
    internal fun wholphinAsset(assets: List<Asset>, abis: List<String> = Build.SUPPORTED_ABIS.toList()): Asset? =
        abis.firstNotNullOfOrNull { abi -> assets.firstOrNull { it.name == "Wholphin-$abi.apk" } }

    // „1.1.2-0-gc530f5c5“ (git describe) für die Anzeige kürzen
    fun shortVersion(v: String): String = v.replace(Regex("-\\d+-g[0-9a-f]+$"), "")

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

    fun lastChecked(context: Context): Long = prefs(context).getLong(KEY_CHECKED, 0L)

    // Ein Fehler der letzten Suche geht vor: „Alles aktuell“ stammt dann nur von früher
    internal fun checkText(error: String?, last: Long, open: Int): String? =
        error ?: if (open == 0 && last > 0) tr("Alles aktuell", "All up to date") else null

    // Einmal am Tag; nach einem Fehlschlag 20 Minuten Pause, nach einem GitHub-Limit bis zu dessen Ende
    fun dueForCheck(context: Context): Boolean {
        if (busy) return false
        val p = prefs(context)
        val now = System.currentTimeMillis()
        if (limited(p.getLong(KEY_BACKOFF, 0L), now)) return false
        if (now - p.getLong(KEY_FAILED, 0L) in 0 until RETRY_MS) return false
        val age = now - p.getLong(KEY_CHECKED, 0L)
        // Zurückgestellte Uhr: nicht tagelang warten
        return age > CHECK_INTERVAL_MS || age < 0
    }

    // Gespeichertes Ergebnis ohne Netz laden; fällt weg, was inzwischen aktuell oder deinstalliert ist
    fun restore(context: Context) {
        all = current(context, cached(context))
    }

    // Läuft zu Ende, auch wenn die Oberfläche vorher geschlossen wird
    suspend fun check(context: Context): List<AppUpdate> = withContext(NonCancellable) { checkNow(context.applicationContext) }

    private class RateLimited(val until: Long) : Exception("GitHub-Limit")
    private class NoRelease : Exception("Kein Release")

    private suspend fun checkNow(context: Context): List<AppUpdate> {
        if (checking) return all
        val p = prefs(context)
        val now = System.currentTimeMillis()
        if (limited(p.getLong(KEY_BACKOFF, 0L), now)) {
            restore(context)
            lastError = tr("GitHub-Limit erreicht, später erneut versuchen", "GitHub limit reached, try again later")
            return all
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
                    try {
                        val (latest, asset) = latest(k, bodies) ?: continue
                        if (isNewer(version, latest)) {
                            // Aus dem Amazon Appstore oder anders signiert: nur als Wechsel anbieten (überschreiben lehnt Android ab)
                            list += AppUpdate(k.pkg, k.label, version, latest, asset.url, asset.size, k.repo, isForeign(context, k.pkg, version))
                        }
                    } catch (e: RateLimited) {
                        limitedUntil = e.until
                        previous[k.pkg]?.let(list::add)
                    } catch (e: NoRelease) {
                        // Repo ohne Release, umbenannt oder gelöscht: kein Verbindungsfehler, sonst würde alle 20 Minuten jede App erneut abgefragt
                    } catch (e: Exception) {
                        failed = true
                        previous[k.pkg]?.let(list::add)
                    }
                }
                // Mitten im Wechsel (alte Version entfernt, neue noch nicht installiert): weiter anbieten
                previous.values.filter { u -> u.switch && list.none { it.pkg == u.pkg } }.let(list::addAll)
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
            all = result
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

    // Läuft eine GitHub-Sperre noch? Liegt ihr Ende weiter weg als möglich, wurde die Uhr zurückgestellt: dann nicht mehr warten
    internal fun limited(until: Long, now: Long = System.currentTimeMillis()) = now < until && until - now <= LIMIT_MAX_MS

    // GitHub nennt das Ende der Sperre in Retry-After (Sekunden) oder X-RateLimit-Reset (Unix-Zeit); begrenzt, falls die Uhr falsch geht
    internal fun limitEnd(c: HttpURLConnection): Long {
        val now = System.currentTimeMillis()
        val until = c.getHeaderField("Retry-After")?.trim()?.toLongOrNull()?.let { now + it * 1000 }
            ?: c.getHeaderField("X-RateLimit-Reset")?.trim()?.toLongOrNull()?.let { it * 1000 }
            ?: (now + LIMIT_MS)
        return until.coerceIn(now + 60_000L, now + LIMIT_MAX_MS)
    }

    private val installingSince = HashMap<String, Long>()

    // true, wenn die Installation gestartet ist; das Ende meldet states. onProgress kann vom Hintergrund-Thread kommen.
    suspend fun install(context: Context, update: AppUpdate, onProgress: (Float) -> Unit = {}): Boolean =
        withContext(NonCancellable) { installNow(context.applicationContext, update, onProgress) }

    private suspend fun installNow(context: Context, update: AppUpdate, onProgress: (Float) -> Unit): Boolean {
        val pkg = update.pkg
        val s = stateOf(pkg)
        if (s.running) return false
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
        val checked = withContext(Dispatchers.IO) { verify(context, file, pkg, update.switch) }
        if (checked.problem != null) {
            file.delete()
            // Erst beim Prüfen als anders signiert erkannt: ab jetzt als Wechsel anbieten
            all = current(context, all)
            setState(pkg, AppUpdateState.Failed(checked.problem))
            return false
        }
        if (checked.removeFirst) return removeThenInstall(context, pkg, file)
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

    // Wechsel: Datei vorab prüfen (Paket, Version, Android-Version), damit die App nach dem Entfernen sicher wiederkommt
    private val pendingSwitch = HashMap<String, File>()

    private suspend fun removeThenInstall(context: Context, pkg: String, file: File): Boolean {
        setState(pkg, AppUpdateState.Removing)
        synchronized(installingSince) { installingSince[pkg] = SystemClock.elapsedRealtime() }
        synchronized(pendingSwitch) { pendingSwitch[pkg] = file }
        val status = Intent(context, UpdateReceiver::class.java).setAction(ACTION_STATUS).putExtra(EXTRA_PKG, pkg).putExtra(EXTRA_PHASE, PHASE_REMOVE)
        val ok = withContext(Dispatchers.IO) { runCatching { ApkInstall.uninstall(context, pkg, status) }.isSuccess }
        if (!ok) {
            synchronized(pendingSwitch) { pendingSwitch.remove(pkg) }?.delete()
            setState(pkg, AppUpdateState.Failed(tr("Entfernen hier nicht möglich", "Removing isn't possible here")))
        }
        return ok
    }

    // Abfrage ohne Antwort verlassen (z. B. mit Home): keine Rückmeldung, wieder anbieten.
    // Fire OS 6 meldet „Abbrechen“ beim Entfernen nicht: ist Gimbo wieder vorne und die App noch da, wurde abgebrochen.
    fun releaseStale(context: Context) {
        val now = SystemClock.elapsedRealtime()
        states.filterValues { it == AppUpdateState.Installing || it == AppUpdateState.Removing }.forEach { (pkg, state) ->
            val since = synchronized(installingSince) { installingSince[pkg] ?: 0L }
            val removeCancelled = state == AppUpdateState.Removing && now - since > 1_500L && installedVersion(context, pkg) != null
            if (removeCancelled || now - since > 60_000L) {
                if (state == AppUpdateState.Removing) synchronized(pendingSwitch) { pendingSwitch.remove(pkg) }?.delete()
                setState(pkg, if (removeCancelled) AppUpdateState.Failed(cancelledText()) else AppUpdateState.Idle)
            }
        }
    }

    private fun cancelledText() = tr("Abgebrochen, die bisherige Version bleibt", "Cancelled, the current version stays")

    fun onInstallStatus(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_PKG) ?: return
        val app = context.applicationContext
        if (intent.getStringExtra(EXTRA_PHASE) == PHASE_REMOVE) {
            ApkInstall.onStatus(
                context, intent,
                onSuccess = { removed(app, pkg) },
                onFail = {
                    synchronized(pendingSwitch) { pendingSwitch.remove(pkg) }?.delete()
                    setState(pkg, AppUpdateState.Failed(it))
                },
                aborted = cancelledText(),
                failed = tr("Entfernen fehlgeschlagen, die bisherige Version bleibt", "Removing failed, the current version stays"),
            )
            return
        }
        ApkInstall.onStatus(
            context, intent,
            onSuccess = { finished(app, pkg) },
            onFail = { setState(pkg, AppUpdateState.Failed(it)) },
        )
    }

    // Alte Version ist weg: im Hintergrund installieren; bis die neue da ist, bleibt der Wechsel in der Liste (Abbruch: erneut wechseln)
    private fun removed(context: Context, pkg: String) {
        prefs(context).edit().putBoolean(REMOVED + pkg, true).apply()
        // Kam die Meldung „App entfernt“ schon vorher an, fehlt der Eintrag in der Liste
        restore(context)
        // Wurde Gimbo während der Rückfrage beendet, fehlt der Merker; die geprüfte Datei liegt dann noch im Cache
        val file = synchronized(pendingSwitch) { pendingSwitch.remove(pkg) }
            ?: dir(context).listFiles()?.firstOrNull { it.name.startsWith("$pkg-") && it.name.endsWith(".apk") }
        if (file == null || !file.exists()) {
            setState(pkg, AppUpdateState.Failed(tr("Entfernt, aber die Datei fehlt: bitte neu installieren", "Removed, but the file is missing: please reinstall")))
            return
        }
        setState(pkg, AppUpdateState.Installing)
        synchronized(installingSince) { installingSince[pkg] = SystemClock.elapsedRealtime() }
        Thread {
            val status = Intent(context, UpdateReceiver::class.java).setAction(ACTION_STATUS).putExtra(EXTRA_PKG, pkg)
            val ok = runCatching { ApkInstall.commit(context, file, pkg, status) }.isSuccess
            file.delete()
            if (!ok) setState(pkg, AppUpdateState.Failed(tr("Entfernt, aber nicht installiert: bitte noch einmal", "Removed, but not installed: please try again")))
        }.start()
    }

    private fun finished(context: Context, pkg: String) {
        setState(pkg, AppUpdateState.Done)
        all = all.filter { it.pkg != pkg }
        prefs(context).edit().putString(KEY_LIST, serialize(cached(context).filter { it.pkg != pkg })).remove(FOREIGN + pkg).remove(REMOVED + pkg).apply()
        dir(context).listFiles()?.filter { it.name.startsWith("$pkg-") }?.forEach { it.delete() }
    }

    private fun download(context: Context, update: AppUpdate, onProgress: (Float) -> Unit): File {
        val dir = dir(context).apply { mkdirs() }
        dir.listFiles()?.filter { it.name.startsWith("${update.pkg}-") }?.forEach { it.delete() }
        val file = File(dir, "${update.pkg}-${update.latestVersion.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk")
        ApkInstall.download(update.downloadUrl, update.sizeBytes, file, onProgress)
        return file
    }

    private class Checked(val problem: String?, val removeFirst: Boolean = false)

    // Nur echte Updates: gleiches Paket, gleiche Signatur, höhere Version. Beim Wechsel darf die Signatur abweichen,
    // die Datei muss aber dieselbe App sein und auf dem Gerät laufen, sonst wäre die App nach dem Entfernen weg.
    private fun verify(context: Context, file: File, pkg: String, switch: Boolean): Checked {
        val invalid = Checked(tr("Die Datei ist kein gültiges Update", "The file isn't a valid update"))
        return runCatching {
            val pm = context.packageManager
            val archive = pm.getPackageArchiveInfo(file.path, signatureFlags()) ?: return invalid
            if (archive.packageName != pkg) return invalid
            if (Build.VERSION.SDK_INT >= 24 && (archive.applicationInfo?.minSdkVersion ?: 0) > Build.VERSION.SDK_INT) {
                return Checked(tr("Diese Version läuft auf dem Gerät nicht", "This version doesn't run on this device"))
            }
            // Beim Wechsel schon entfernt (Installation abgebrochen): einfach installieren
            val installed = runCatching { pm.getPackageInfo(pkg, signatureFlags()) }.getOrNull()
                ?: return if (switch) Checked(null) else invalid
            if (!sameSigner(installed, archive)) {
                // Merken: ab jetzt nur noch als Wechsel anbieten, bis eine andere Version installiert ist
                prefs(context).edit().putString(FOREIGN + pkg, installed.versionName).apply()
                if (switch) return Checked(null, removeFirst = true)
                return Checked(tr("Anders signiert, nur ein Wechsel ist möglich (siehe unten)", "Signed differently, only switching is possible (see below)"))
            }
            if (PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(installed)) return invalid
            Checked(null)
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

    // Mehrere Threads (Fortschritt aus dem Download, Rückmeldung des Installers) schreiben den Stand
    @Synchronized
    private fun setState(pkg: String, state: AppUpdateState) {
        states = if (state == AppUpdateState.Idle) states - pkg else states + (pkg to state)
    }

    @Synchronized
    private fun clearFinished() {
        states = states.filterValues { it.running }
    }

    private fun installedVersion(context: Context, pkg: String): String? =
        runCatching { context.packageManager.getPackageInfo(pkg, 0).versionName }.getOrNull()?.takeIf { it.isNotBlank() }

    // Mit der jetzt installierten Version abgleichen: inzwischen aktualisierte oder entfernte Apps fallen weg
    private fun current(context: Context, list: List<AppUpdate>): List<AppUpdate> = list.mapNotNull { u ->
        val p = prefs(context)
        val version = installedVersion(context, u.pkg)
        if (version != null && p.contains(REMOVED + u.pkg)) p.edit().remove(REMOVED + u.pkg).apply()
        stillOpen(u, version, removed = p.getBoolean(REMOVED + u.pkg, false), foreign = version != null && isForeign(context, u.pkg, version))
    }

    // Für den Wechsel entfernt und noch nicht neu installiert: bleibt stehen, sonst wäre die App einfach weg
    internal fun stillOpen(u: AppUpdate, installed: String?, removed: Boolean, foreign: Boolean): AppUpdate? = when {
        installed == null -> if (removed) u.copy(switch = true) else null
        isNewer(installed, u.latestVersion) -> u.copy(installedVersion = installed, switch = foreign)
        else -> null
    }

    // App-Stores signieren mit eigenem Schlüssel (Amazon Appstore: „CN=Jellyfin“ statt des Schlüssels der GitHub-Releases)
    private val STORES = mapOf("com.amazon.venezia" to "Amazon Appstore", "com.android.vending" to "Google Play")

    private fun installer(context: Context, pkg: String): String? = runCatching {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName
        else @Suppress("DEPRECATION") pm.getInstallerPackageName(pkg)
    }.getOrNull()

    // Name des Stores, aus dem die App stammt (für den Hinweis beim Wechsel), sonst null
    fun storeName(context: Context, pkg: String): String? = STORES[installer(context, pkg)]

    private fun isForeign(context: Context, pkg: String, version: String): Boolean =
        storeName(context, pkg) != null || prefs(context).getString(FOREIGN + pkg, null) == version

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
                it.getString("url"), it.optLong("size", -1L), it.getString("repo"), it.optBoolean("switch"),
            )
        }
    }.getOrDefault(emptyList())

    private fun serialize(list: List<AppUpdate>): String = JSONArray().apply {
        list.forEach {
            put(
                JSONObject().put("pkg", it.pkg).put("label", it.label).put("installed", it.installedVersion)
                    .put("latest", it.latestVersion).put("url", it.downloadUrl).put("size", it.sizeBytes).put("repo", it.repo)
                    .put("switch", it.switch),
            )
        }
    }.toString()

    private const val FOREIGN = "foreign_signer_"
    private const val REMOVED = "switch_removed_"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
