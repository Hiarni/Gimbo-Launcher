package dev.hiarni.gimbo.launcher

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.util.UUID

// Home-Taste von einem Fernseher im eigenen Netz: Die „Gimbo Home-Brücke“ auf einem Android-TV-Fernseher fängt dort
// Home ab, solange der Stick-Eingang läuft, und schickt sie hierher. Ohne gekoppelte Brücke kommt nie eine Nachricht
// mit der eigenen Kennung an, dann passiert nichts. Auf Suchanfragen antwortet Gimbo mit Kennung und Gerätename.
object RemoteHome {
    const val PORT = 47815
    private const val TAG = "GimboRemoteHome"
    private const val KEY_ID = "remote_home_id"
    private const val KEY_BRIDGE = "remote_home_bridge"

    @Volatile private var thread: Thread? = null
    @Volatile private var socket: DatagramSocket? = null
    private var lock: WifiManager.MulticastLock? = null
    private val recent = ArrayDeque<String>()

    fun id(context: Context): String {
        val prefs = context.getSharedPreferences("gimbo", Context.MODE_PRIVATE)
        prefs.getString(KEY_ID, null)?.let { return it }
        return UUID.randomUUID().toString().also { prefs.edit().putString(KEY_ID, it).apply() }
    }

    private fun name(context: Context): String =
        runCatching { Settings.Global.getString(context.contentResolver, "device_name") }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: Build.MODEL

    @Synchronized
    fun start(context: Context, onHome: () -> Unit) {
        if (thread != null) return
        val app = context.applicationContext
        // Manche WLAN-Treiber filtern Broadcasts im Stromsparmodus; die Suche der Brücke kommt per Broadcast
        lock = runCatching {
            (app.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.createMulticastLock(TAG)?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()
        thread = Thread({ loop(app, onHome) }, "gimbo-remote-home").apply { isDaemon = true; start() }
    }

    @Synchronized
    fun stop() {
        thread = null
        socket?.close()
        socket = null
        runCatching { lock?.release() }
        lock = null
    }

    private fun loop(app: Context, onHome: () -> Unit) {
        val me = Thread.currentThread()
        while (thread === me) {
            try {
                DatagramSocket(null).use { s ->
                    s.reuseAddress = true
                    s.broadcast = true
                    s.bind(InetSocketAddress(PORT))
                    // Nach stop() und schnellem start() darf der alte Thread den neuen Socket nicht überschreiben
                    synchronized(this) {
                        if (thread !== me) return
                        socket = s
                    }
                    val buf = ByteArray(2048)
                    while (thread === me) {
                        val p = DatagramPacket(buf, buf.size)
                        s.receive(p)
                        // Nur aus dem eigenen Netz
                        if (!p.address.isSiteLocalAddress && !p.address.isLinkLocalAddress) continue
                        handle(app, s, p, onHome)
                    }
                }
            } catch (e: Exception) {
                if (thread === me) {
                    Log.w(TAG, "Empfang unterbrochen: ${e.message}")
                    SystemClock.sleep(2_000)
                }
            }
        }
    }

    private fun handle(app: Context, s: DatagramSocket, p: DatagramPacket, onHome: () -> Unit) {
        val msg = runCatching { JSONObject(String(p.data, 0, p.length, Charsets.UTF_8)) }.getOrNull() ?: return
        if (msg.optString("app") != "gimbo") return
        val id = id(app)
        when (msg.optString("t")) {
            "discover" -> reply(s, p, JSONObject().put("t", "here").put("id", id).put("name", name(app)).put("model", Build.MODEL))
            "home" -> {
                if (msg.optString("id") != id || !trusted(app, msg.optString("k"))) return
                reply(s, p, JSONObject().put("t", "ok").put("id", id))
                // Die Brücke schickt direkt und per Broadcast: dieselbe Nachricht nur einmal ausführen
                val nonce = msg.optString("n")
                if (nonce.isNotEmpty()) {
                    synchronized(recent) {
                        if (nonce in recent) return
                        recent.addLast(nonce)
                        if (recent.size > 32) recent.removeFirst()
                    }
                }
                onHome()
            }
        }
    }

    // Die Kennung verrät die Suchantwort jedem im WLAN: Home nur von der zuerst gekoppelten Brücke (deren eigener
    // Schlüssel). Brücken bis 1.8 schicken keinen Schlüssel: nur, solange noch keine neuere gekoppelt ist.
    @Synchronized
    private fun trusted(context: Context, key: String): Boolean {
        val prefs = context.getSharedPreferences("gimbo", Context.MODE_PRIVATE)
        val pinned = prefs.getString(KEY_BRIDGE, null) ?: run {
            if (key.isNotEmpty()) prefs.edit().putString(KEY_BRIDGE, key).apply()
            return true
        }
        return key == pinned
    }

    fun paired(context: Context): Boolean = context.getSharedPreferences("gimbo", Context.MODE_PRIVATE).contains(KEY_BRIDGE)

    // Neu installierte Brücke (neuer Schlüssel): die alte Kopplung vergessen, die nächste Brücke koppelt sich selbst
    fun forget(context: Context) = context.getSharedPreferences("gimbo", Context.MODE_PRIVATE).edit().remove(KEY_BRIDGE).apply()

    private fun reply(s: DatagramSocket, to: DatagramPacket, body: JSONObject) {
        val data = body.put("app", "gimbo").toString().toByteArray(Charsets.UTF_8)
        runCatching { s.send(DatagramPacket(data, data.size, to.address, to.port)) }
    }
}
