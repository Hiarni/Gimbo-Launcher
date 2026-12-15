package dev.hiarni.gimbo.launcher

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// Gemeinsame Teile für das eigene Update (Updater) und Updates anderer Apps (AppUpdates): laden, Sitzung schreiben, Rückmeldung
object ApkInstall {
    fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Gimbo-Launcher")
        }

    // Lädt nach file; meldet den Fortschritt nur bei jedem neuen Prozent (sonst würde die Oberfläche bei jedem Block neu zeichnen)
    fun download(url: String, size: Long, file: File, onProgress: (Float) -> Unit) {
        val c = open(url)
        try {
            check(c.responseCode == 200) { "HTTP ${c.responseCode}" }
            val total = if (size > 0) size else c.contentLength.toLong()
            var done = 0L
            var shown = -1
            c.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val pct = if (total > 0) (done * 100 / total).toInt() else 0
                        if (pct != shown) {
                            shown = pct
                            onProgress(pct / 100f)
                        }
                    }
                }
            }
            check(size <= 0 || file.length() == size) { "size" }
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            c.disconnect()
        }
    }

    // Schreibt die APK in eine Installer-Sitzung; beforeCommit läuft direkt vor dem Abschicken. Bei Fehlern wird die Sitzung verworfen.
    fun commit(context: Context, file: File, pkg: String, status: Intent, beforeCommit: () -> Unit = {}) {
        val installer = context.packageManager.packageInstaller
        installer.mySessions.filter { it.appPackageName == pkg }.forEach { runCatching { installer.abandonSession(it.sessionId) } }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            .apply { setAppPackageName(pkg) }
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                beforeCommit()
                // Mutable, damit das System den Status und die Bestätigungs-Abfrage eintragen kann
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                val pending = PendingIntent.getBroadcast(context, id, status, flags)
                session.commit(pending.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    // Entfernt eine App über den Paket-Installer; ohne Systemrechte fragt das System nach (Rückmeldung wie beim Installieren)
    fun uninstall(context: Context, pkg: String, status: Intent) {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val pending = PendingIntent.getBroadcast(context, ("remove:$pkg").hashCode(), status, flags)
        context.packageManager.packageInstaller.uninstall(pkg, pending.intentSender)
    }

    // Auswertung der Rückmeldung; die Bestätigung des Systems wird hier geöffnet
    fun onStatus(
        context: Context,
        intent: Intent,
        onSuccess: () -> Unit = {},
        onFail: (String) -> Unit,
        aborted: String = tr("Installation abgebrochen", "Installation cancelled"),
        failed: String = tr("Installation fehlgeschlagen", "Installation failed"),
    ) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return onFail(failed)
                runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .onFailure { onFail(failed) }
            }
            PackageInstaller.STATUS_SUCCESS -> onSuccess()
            PackageInstaller.STATUS_FAILURE_ABORTED -> onFail(aborted)
            else -> onFail(failed)
        }
    }
}
