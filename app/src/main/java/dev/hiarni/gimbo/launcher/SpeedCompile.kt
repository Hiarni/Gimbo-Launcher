package dev.hiarni.gimbo.launcher

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

// Lässt das System Gimbo einmal je Installation vollständig vorübersetzen („speed“), wie per ADB. Android wirft den
// übersetzten Code mit jedem Update weg. Android 7 bis 11 (Fire OS 6 bis 8) nehmen den Befehl von der App selbst an;
// ältere übersetzen schon beim Installieren, neuere erlauben ihn nur per ADB.
object SpeedCompile {
    private const val TAG = "GimboSpeedCompile"
    private const val KEY_DONE = "speed_compiled_for"
    private const val SETTLE_MS = 10_000L

    private val running = AtomicBoolean(false)
    private val main = Handler(Looper.getMainLooper())

    // Fertig übersetzt, aber dieser Prozess läuft noch mit dem alten Code
    @Volatile private var restartDue = false

    fun runIfDue(context: Context) {
        val app = context.applicationContext
        val debug = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!speedCompileSupported(Build.VERSION.SDK_INT, debug)) return
        val installed = installedAt(app)
        if (prefs(app).getLong(KEY_DONE, 0L) == installed || !running.compareAndSet(false, true)) return
        Thread({
            try {
                val output = runCatching { execute(speedCompileCommand(app.packageName)) }.getOrElse { it.toString() }
                val ok = speedCompileSucceeded(output)
                Log.i(TAG, if (ok) "Vorübersetzt" else "Abgelehnt: ${output.trim().take(300)}")
                // Auch nach einer Ablehnung erst bei der nächsten Installation wieder
                prefs(app).edit().putLong(KEY_DONE, installed).commit()
                if (ok) {
                    restartDue = true
                    restartWhenUnseen(app)
                }
            } finally {
                running.set(false)
            }
        }, "gimbo-speed-compile").apply { isDaemon = true; start() }
    }

    // Der Home-Dienst hält den Prozess am Leben, der neue Code gilt aber erst nach einem Neustart. Der passiert nur,
    // während eine andere App läuft; sonst wartet er, bis der Launcher das nächste Mal verlassen wird.
    fun restartWhenUnseen(context: Context) {
        if (!restartDue) return
        val app = context.applicationContext
        main.removeCallbacksAndMessages(null)
        main.postDelayed({ if (restartDue && unseen(app)) HomeWatchService.restart(app, "Vorübersetzt") }, SETTLE_MS)
    }

    private fun unseen(app: Context): Boolean {
        if (MainActivity.visible || HomeOverlay.isShowing || GimboDream.active || Updater.busy || AppUpdates.busy) return false
        if (!(app.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive) return false
        return HomeWatchService.otherAppInFront(app)
    }

    // Der Befehl endet auch bei einem Fehler mit 0, nur die Antwort zählt
    private fun execute(command: List<String>): String {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        return try {
            process.outputStream.close()
            process.inputStream.bufferedReader().use { it.readText() }.also { process.waitFor() }
        } finally {
            process.destroy()
        }
    }

    // Nicht die Version: auch dieselbe muss nach erneutem Installieren wieder übersetzt werden
    private fun installedAt(app: Context) = app.packageManager.getPackageInfo(app.packageName, 0).lastUpdateTime

    private fun prefs(app: Context) = app.getSharedPreferences("gimbo", Context.MODE_PRIVATE)
}

internal fun speedCompileSupported(sdk: Int, debug: Boolean): Boolean = !debug && sdk in 24..30

internal fun speedCompileCommand(pkg: String): List<String> =
    listOf("/system/bin/cmd", "package", "compile", "-m", "speed", "-f", pkg)

internal fun speedCompileSucceeded(output: String): Boolean = output.lineSequence().any { it.trim() == "Success" }
