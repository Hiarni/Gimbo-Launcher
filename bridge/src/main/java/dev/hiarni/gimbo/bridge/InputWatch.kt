package dev.hiarni.gimbo.bridge

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log

// Welcher Eingang läuft gerade? Der Fernseher schreibt es ins Systemprotokoll, z. B.
// "TvSurfaceView: tune inputId : com.mediatek.tvinput/.hdmi.HDMIInputService/HDMI200004" oder beim Umschalten
// "START … dat=content://android.media.tv/passthrough/<Eingang>". Braucht READ_LOGS (per ADB).
object InputWatch {
    private const val TAG = "GimboBridge"
    private val TUNE = Regex("""tune inputId\s*:\s*(\S+)""")
    private val PASSTHROUGH = Regex("""content://android\.media\.tv/passthrough/([^\s}]+)""")
    private val CHANNEL = Regex("""dat=content://android\.media\.tv/(channel|program)""")
    private val TAGS = listOf("TvSurfaceView:D", "ActivityTaskManager:I", "ActivityManager:I", "*:S")

    // null: unbekannt (noch nichts gesehen oder kein Protokoll-Recht)
    @Volatile var current: String? = null
        private set

    @Volatile private var thread: Thread? = null
    @Volatile private var process: Process? = null

    @Synchronized
    fun start(context: Context) {
        if (thread != null || !Bridge.canReadLogs(context)) return
        thread = Thread(::loop, "gimbo-bridge-input").apply { isDaemon = true; start() }
    }

    @Synchronized
    fun stop() {
        thread = null
        process?.destroy()
        process = null
    }

    private fun parse(line: String) {
        TUNE.find(line)?.let { current = it.groupValues[1]; return }
        if (!line.contains("START")) return
        PASSTHROUGH.find(line)?.let { current = Uri.decode(it.groupValues[1]); return }
        if (CHANNEL.containsMatchIn(line)) current = "channel"
    }

    private fun loop() {
        val me = Thread.currentThread()
        // Stand vor dem Start aus dem Puffer
        runCatching {
            val p = ProcessBuilder(listOf("logcat", "-d", "-v", "brief") + TAGS).redirectErrorStream(true).start()
            try {
                p.inputStream.bufferedReader().useLines { lines -> lines.forEach(::parse) }
            } finally {
                p.destroy()
            }
        }
        while (thread === me) {
            try {
                val p = ProcessBuilder(listOf("logcat", "-v", "brief", "-T", "1") + TAGS).redirectErrorStream(true).start()
                process = p
                try {
                    if (thread === me) {
                        p.inputStream.bufferedReader().useLines { lines ->
                            for (line in lines) {
                                if (thread !== me) break
                                parse(line)
                            }
                        }
                    }
                } finally {
                    p.destroy()
                }
            } catch (e: Exception) {
                Log.w(TAG, "logcat beendet: ${e.message}")
            }
            if (thread === me) SystemClock.sleep(1_000)
        }
    }
}
