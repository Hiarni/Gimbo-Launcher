package dev.hiarni.gimbo.setup

import android.content.Context
import dadb.Dadb
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

// Wie setup/gimbo-setup.ps1: Fire TV → Gimbo mit allen Freigaben; Android-TV-Fernseher (Fire TV Stick am HDMI) → Brücke und Kachel.
object Installer {
    const val LAUNCHER = "dev.hiarni.gimbo.launcher"
    const val BRIDGE = "dev.hiarni.gimbo.bridge"
    const val TILE = "dev.hiarni.gimbo.stick"

    // Sicherung jünger als ein Tag? Fire OS 5/6 kennt kein find -mmin; ohne stat (Fire OS 5) zählt die Datei allein
    // shortcut: ohne stat wird auch eine alte Sicherung genommen, erst ändern, wenn das bei Fire OS 5 stört
    private val BACKUP_CHECK = """for f in /sdcard/Download/Gimbo-Launcher-Sicherung*.json; do [ -f "${'$'}f" ] || continue; t=${'$'}(stat -c %Y "${'$'}f" 2>/dev/null) || { echo ok; break; }; [ ${'$'}(( ${'$'}(date +%s) - t )) -lt 86400 ] && echo ok; done"""
    // Nur die GitHub-API liefert die Release-Notizen mit den Signaturen (Limit 60 Abrufe/Stunde je IP, ein Abruf je Durchgang)
    private const val API = "https://api.github.com/repos/Hiarni/Gimbo-Launcher/releases/latest"

    /** Öffentlicher Release-Schlüssel (ECDSA P-256), gleich Updater.RELEASE_KEY. Nie austauschen. */
    const val RELEASE_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEY17IkfehibhVpfmGC4h0kt1b6QXaCzVynZzdr0Ibz7iSvvnkT+8VSGMuR5zUBccxXTsyIMCxtP+lw90BXVDVWg=="
    private val ASSETS = listOf("Gimbo-Launcher.apk", "Gimbo-TV-Home-Bridge.apk", "Gimbo-TV-Stick-Tile.apk")
    private const val REMOTE = "/data/local/tmp/gimbo-setup.apk"

    enum class Kind { Launcher, Bridge }

    class Tv(val ip: String, val adb: Dadb, val name: String, val kind: Kind?, val sdk: Int)

    class Release(val version: String, val assets: Map<String, String>, val notes: String) {
        fun url(prefix: String): String? = assets.entries.firstOrNull { it.key.startsWith(prefix) && it.key.endsWith(".apk") }?.value
    }

    class Check(val label: String, val ok: Boolean)

    // Für Tests: welcher Übertragungsweg gegriffen hat
    @Volatile var log: (String) -> Unit = {}

    fun identify(ip: String, adb: Dadb): Tv {
        fun sh(c: String) = runCatching { adb.shell(c).allOutput.trim() }.getOrDefault("")
        val sdk = sh("getprop ro.build.version.sdk").toIntOrNull() ?: 0
        val amazon = sh("pm list packages com.amazon.tv.launcher").contains("com.amazon.tv.launcher") ||
            sh("getprop ro.product.manufacturer").startsWith("Amazon", ignoreCase = true)
        // Brücke nur für Fernseher mit HDMI-Eingängen (nicht für Streaming-Boxen wie Shield oder Chromecast)
        val kind = when {
            amazon -> Kind.Launcher
            sh("pm list features").contains("android.software.leanback") && sh("dumpsys tv_input").contains("hdmi", ignoreCase = true) -> Kind.Bridge
            else -> null
        }
        val model = sh("getprop ro.product.model")
        val name = sh("settings get global device_name").takeIf { it.isNotBlank() && it != "null" }
            ?: FireTvNames[model] ?: model.ifBlank { ip }
        return Tv(ip, adb, name, kind, sdk)
    }

    // Die Modellkennungen der Fire TVs sagen wenig („AFTMM“), darum die bekanntesten mit Namen
    private val FireTvNames = mapOf(
        "AFTMM" to "Fire TV Stick 4K", "AFTKA" to "Fire TV Stick 4K Max", "AFTKM" to "Fire TV Stick 4K (2023)",
        "AFTKRT" to "Fire TV Stick 4K Max (2023)", "AFTSSS" to "Fire TV Stick", "AFTSS" to "Fire TV Stick Lite",
        "AFTT" to "Fire TV Stick", "AFTMM2" to "Fire TV Stick 4K", "AFTR" to "Fire TV Cube", "AFTGAZL" to "Fire TV Cube",
        "AFTN" to "Fire TV", "AFTS" to "Fire TV", "AFTB" to "Fire TV", "AFTANNA0" to "Fire TV Omni",
    )

    fun latestRelease(): Release {
        val c = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "Gimbo-Setup")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        val root = try {
            c.responseCode.let { if (it != 200) throw httpError(it) }
            JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
        val version = root.optString("tag_name").removePrefix("v")
        check(version.isNotEmpty()) { "keine Version" }
        val list = root.optJSONArray("assets")
        val assets = (0 until (list?.length() ?: 0)).map { list!!.getJSONObject(it) }
            .filter { it.optString("name") in ASSETS }
            .associate { it.getString("name") to it.getString("browser_download_url") }
        return Release(version, assets, root.optString("body"))
    }

    // Abruflimit je Internetadresse (60 je Stunde, bei DS-Lite mit Nachbarn geteilt): eigener Hinweis
    class RateLimited : Exception("GitHub-Limit")

    internal fun httpError(code: Int): Exception = if (code == 403 || code == 429) RateLimited() else IllegalStateException("HTTP $code")

    // Keine gültige Gimbo-Signatur: nicht installieren (eigener Hinweis, nicht „keine Verbindung“)
    class NotSigned : Exception("keine Gimbo-Signatur")

    /**
     * Versteckter Block am Ende der Release-Notizen, je Paket „<Name> <Signatur base64>“ über „<Name>\n<sha256 klein>“.
     * Signatur kommt als r||s (64 Bytes), Java erwartet DER. Gleiche Rechnung wie Updater.isSigned.
     */
    fun signed(notes: String, name: String, sha: String, key: String = RELEASE_KEY, b64: (String) -> ByteArray = { Base64.decode(it, Base64.DEFAULT) }): Boolean {
        val m = Regex("^${Regex.escape(name)} ([A-Za-z0-9+/]+={0,2})\\s*$", RegexOption.MULTILINE).find(notes) ?: return false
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

    // „2.0.10“ > „2.0.9“: Zahl für Zahl vergleichen
    fun isNewer(a: String, b: String): Boolean {
        val x = a.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    // Lange Schritte mit langer Lesezeit (siehe TvAdb.slow)
    private fun <T> slow(tv: Tv, block: () -> T): T = (tv.adb as? TvAdb)?.slow(block) ?: block()

    // SHA-256 des Zertifikats von Gimbos Signierschlüssel
    private const val GIMBO_CERT = "bd97bbeb03d657184e13f5591f5e525f6c0c8f88ab5c6ed058bae315c874f31a"

    @Suppress("DEPRECATION")
    private fun signedByGimbo(context: Context, apk: File): Boolean = runCatching {
        val sigs = context.packageManager.getPackageArchiveInfo(apk.path, android.content.pm.PackageManager.GET_SIGNATURES)?.signatures.orEmpty()
        sigs.size == 1 && java.security.MessageDigest.getInstance("SHA-256").digest(sigs[0].toByteArray())
            .joinToString("") { "%02x".format(it) } == GIMBO_CERT
    }.getOrDefault(false)

    // version: die Signatur nennt nur Datei und Prüfsumme, sonst ließe sich eine alte signierte Datei als neue Version ausgeben
    fun download(context: Context, url: String, notes: String, version: String? = null, progress: (Int) -> Unit): File {
        val file = File(context.cacheDir, url.substringAfterLast('/'))
        val tmp = File(context.cacheDir, file.name + ".part")
        var next = url
        repeat(6) {
            val c = (URL(next).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Gimbo-Setup")
            }
            try {
                when (c.responseCode) {
                    in 300..399 -> next = c.getHeaderField("Location") ?: error("Umleitung ohne Ziel")
                    200 -> {
                        val total = c.contentLength.toLong()
                        c.inputStream.use { input ->
                            tmp.outputStream().use { out ->
                                val buf = ByteArray(64 * 1024)
                                var done = 0L
                                var last = -1
                                while (true) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    done += n
                                    val pct = if (total > 0) (done * 100 / total).toInt() else 0
                                    if (pct != last) { last = pct; progress(pct) }
                                }
                            }
                        }
                        if (total > 0 && tmp.length() != total) { tmp.delete(); error("unvollständig") }
                        // Nur mit Gimbo-Signatur (entsteht nur am PC) und Gimbos APK-Schlüssel: ein Schlüsselwechsel deinstalliert die alte App
                        if (!signed(notes, file.name, sha256(tmp)) || !signedByGimbo(context, tmp)) { tmp.delete(); throw NotSigned() }
                        if (!rightVersion(context.packageManager.getPackageArchiveInfo(tmp.path, 0)?.versionName, version)) { tmp.delete(); throw NotSigned() }
                        file.delete()
                        check(tmp.renameTo(file))
                        return file
                    }
                    else -> error("HTTP ${c.responseCode}")
                }
            } finally {
                c.disconnect()
            }
        }
        error("zu viele Umleitungen")
    }

    // Unlesbare Version zählt als falsch; ohne Vorgabe (Brücke, Stick-Kachel mit eigener Nummer) gibt es nichts zu vergleichen
    internal fun rightVersion(found: String?, wanted: String?): Boolean = wanted == null || found == wanted

    fun installedVersion(tv: Tv, pkg: String): String? =
        Regex("""versionName=(\S+)""").find(runCatching { tv.adb.shell("dumpsys package $pkg | grep -m1 versionName").allOutput }.getOrDefault(""))
            ?.groupValues?.get(1)

    // dadb.push bricht an Fire OS 6 bei großen Dateien ab: darum holt der Fernseher die APK per „toybox nc“ vom Handy,
    // klappt das nicht (kein nc, anderes Teilnetz), doch per push
    enum class Result { Ok, Failed, BackupFirst }

    // Anderer Signierschlüssel: alte Installation nur entfernen und neu installieren; Gimbo selbst nur mit frischer Sicherung
    // (die stellt Gimbo beim ersten Start von selbst wieder her)
    fun install(tv: Tv, apk: File, pkg: String, needsBackup: Boolean = false): Result {
        try {
            if (transferNc(tv, apk)) log("übertragen per nc") else {
                log("nc klappte nicht, übertrage per push")
                runCatching { slow(tv) { tv.adb.push(apk, REMOTE) } }
                // Fire OS 5 hat noch kein toybox (kein wc): Größe unbekannt, dann prüft pm install die Datei selbst
                val size = remoteSize(tv)
                if (size != null && size != apk.length()) return Result.Failed
            }
            fun pm() = slow(tv) { tv.adb.shell("pm install -r \"$REMOTE\" 2>&1").allOutput }
            val out = pm()
            if (out.contains("Success")) return Result.Ok
            if (!out.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE")) return Result.Failed
            if (needsBackup && !backupFound(sh(tv, BACKUP_CHECK))) {
                return Result.BackupFirst
            }
            log("anderer Schlüssel: $pkg entfernen und neu installieren")
            // Ein Befehl: reißt die Verbindung ab, bleibt das Gerät nicht ohne App zurück
            val again = slow(tv) { tv.adb.shell("pm uninstall $pkg >/dev/null 2>&1; pm install -r \"$REMOTE\" 2>&1").allOutput }
            return if (again.contains("Success")) Result.Ok else Result.Failed
        } finally {
            runCatching { tv.adb.shell("rm -f \"$REMOTE\"") }
        }
    }

    // Nur ein klares „ok“ zählt, keine Fehlermeldung: danach wird deinstalliert
    internal fun backupFound(out: String) = out.lines().any { it.trim() == "ok" }

    private fun remoteSize(tv: Tv): Long? =
        runCatching { tv.adb.shell("wc -c < \"$REMOTE\" 2>/dev/null").output.trim().filter(Char::isDigit).toLongOrNull() }.getOrNull()

    private fun transferNc(tv: Tv, apk: File): Boolean = runCatching {
        // Eigene Adresse der ADB-Verbindung: die erreicht der Fernseher sicher (auch in Netzen, die kein /24 sind)
        val net = tv.ip.substringBeforeLast('.')
        val own = (tv.adb as? TvAdb)?.localAddress ?: Adb.ownAddresses().firstOrNull { it.substringBeforeLast('.') == net } ?: return false
        // Nur im eigenen WLAN lauschen und nur dem Fernseher die Datei geben
        ServerSocket(0, 1, java.net.InetAddress.getByName(own)).use { server ->
            server.soTimeout = 30_000
            val sender = Thread {
                runCatching {
                    while (true) {
                        val sock = server.accept()
                        if (sock.inetAddress.hostAddress != tv.ip) { sock.close(); continue }
                        sock.use {
                            it.soTimeout = 60_000
                            apk.inputStream().use { input -> it.getOutputStream().use { out -> input.copyTo(out, 64 * 1024) } }
                        }
                        break
                    }
                }
            }.apply { start() }
            slow(tv) { tv.adb.shell("rm -f \"$REMOTE\"; toybox nc -w 30 $own ${server.localPort} > \"$REMOTE\"") }
            // Ohne toybox (Fire OS 5) kehrt der Befehl sofort zurück: nicht 30 s auf accept warten; eine laufende Übertragung bleibt
            server.close()
            sender.join(60_000)
        }
        remoteSize(tv) == apk.length()
    }.getOrDefault(false)

    fun sh(tv: Tv, cmd: String): String = runCatching { tv.adb.shell(cmd).allOutput }.getOrDefault("")

    // Befehl ausführen; false nur, wenn die Verbindung dabei abriss (ob die Freigabe greift, prüfen die Checks am Ende)
    private fun run(tv: Tv, cmd: String): Boolean = runCatching { tv.adb.shell(cmd) }.isSuccess

    // Freigaben wie im Einrichtungsskript, je nach Fire-OS-Version
    fun grantLauncher(tv: Tv): Boolean {
        val p = LAUNCHER
        return listOfNotNull(
            "pm grant $p android.permission.READ_LOGS",                                        // Home-Taste erkennen
            if (tv.sdk >= 23) "appops set $p SYSTEM_ALERT_WINDOW allow" else null,              // Einblendung nach Home
            "appops set $p GET_USAGE_STATS allow",                                             // „Zuletzt genutzt“
            "pm grant $p android.permission.WRITE_SECURE_SETTINGS",                            // Bildschirmschoner
            if (tv.sdk >= 26) "appops set $p REQUEST_INSTALL_PACKAGES allow"                    // Updates aus der App
            else "settings put secure install_non_market_apps 1",
            if (tv.sdk >= 30) "appops set $p MANAGE_EXTERNAL_STORAGE allow"                     // Sicherung (Fire OS 8)
            else if (tv.sdk >= 23) "pm grant $p android.permission.READ_EXTERNAL_STORAGE" else null,  // dasselbe bis Fire OS 7
        ).map { run(tv, it) }.all { it }
    }

    fun compile(tv: Tv, pkg: String): Boolean =
        tv.sdk < 24 || slow(tv) { run(tv, "cmd package compile -m speed -f $pkg") }

    fun startLauncher(tv: Tv): Boolean =
        run(tv, "am force-stop $LAUNCHER") && run(tv, "am start -n $LAUNCHER/.MainActivity")

    private fun hasLogs(tv: Tv, pkg: String): Boolean {
        val d = sh(tv, "dumpsys package $pkg")
        return d.contains("READ_LOGS: granted=true") ||
            (tv.sdk < 23 && Regex("(?s)grantedPermissions:.*?android\\.permission\\.READ_LOGS").containsMatchIn(d))
    }

    fun verifyLauncher(tv: Tv): List<Check> = buildList {
        add(Check(Str.homeButton, hasLogs(tv, LAUNCHER)))
        fun op(op: String) = sh(tv, "appops get $LAUNCHER $op").contains("allow")
        if (tv.sdk >= 23) add(Check(Str.overlay, op("SYSTEM_ALERT_WINDOW")))
        if (tv.sdk >= 26) add(Check(Str.updates, op("REQUEST_INSTALL_PACKAGES")))
    }

    fun setupBridge(tv: Tv): Boolean {
        if (!run(tv, "pm grant $BRIDGE android.permission.READ_LOGS")) return false
        val svc = "$BRIDGE/$BRIDGE.BridgeService"
        val cur = sh(tv, "settings get secure enabled_accessibility_services").trim()
        val new = when {
            cur.isEmpty() || cur == "null" -> svc
            svc in cur -> cur
            else -> "$cur:$svc"
        }
        return run(tv, "settings put secure enabled_accessibility_services '$new'") &&
            run(tv, "settings put secure accessibility_enabled 1")
    }

    fun verifyBridge(tv: Tv): List<Check> = listOf(
        Check(Str.inputDetection, hasLogs(tv, BRIDGE)),
        Check(Str.accessibility, sh(tv, "settings get secure enabled_accessibility_services").contains("$BRIDGE/")),
    )

    fun openBridge(tv: Tv) = sh(tv, "am start -n $BRIDGE/.SettingsActivity")
}
