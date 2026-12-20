package dev.hiarni.gimbo.bridge

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.Executors

// Einstellungen, Eingänge und Netz. Gegenstück in Gimbo: RemoteHome (gleicher Port, gleiches Format).
object Bridge {
    const val PORT = 47815
    private const val TAG = "GimboBridge"
    private const val PREFS = "bridge"

    data class Config(val inputId: String?, val targetId: String?, val targetName: String?, val targetIp: String?)
    data class Device(val id: String, val name: String, val model: String, val ip: String)
    data class Input(val id: String, val label: String, val device: String?)

    private val sender = Executors.newSingleThreadExecutor()

    fun config(context: Context): Config {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Config(p.getString("input", null), p.getString("target", null), p.getString("target_name", null), p.getString("target_ip", null))
    }

    fun setInput(context: Context, id: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("input", id).apply()

    fun setTarget(context: Context, device: Device) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("target", device.id).putString("target_name", device.name).putString("target_ip", device.ip).apply()

    // Beim Einschalten des Fernsehers gleich zum Stick (Standard: an)
    fun autoSwitch(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("auto_switch", true)

    fun setAutoSwitch(context: Context, on: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("auto_switch", on).apply()

    // Den gewählten Eingang des Sticks zeigen (Fernseher-App mit HDMI-Durchleitung)
    fun openInput(context: Context): Boolean {
        val input = config(context).inputId ?: return false
        val intent = Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrElse {
            Log.w(TAG, "Eingang lässt sich nicht öffnen: ${it.message}")
            false
        }
    }

    // Startseite des Fernsehers (Google TV / Android TV)
    fun homePackage(context: Context): String? = runCatching {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        @Suppress("DEPRECATION")
        context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }.getOrNull()

    fun canReadLogs(context: Context) =
        context.packageManager.checkPermission(Manifest.permission.READ_LOGS, context.packageName) == PackageManager.PERMISSION_GRANTED

    // HDMI-Anschlüsse des Fernsehers; ein per HDMI-CEC erkanntes Gerät hängt als Unter-Eingang daran und bringt seinen Namen mit
    fun inputs(context: Context): List<Input> {
        // Eigene Namen (loadCustomLabel) gibt es erst ab Android 7
        val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return emptyList()
        val all = runCatching { manager.tvInputList }.getOrNull().orEmpty().filter { it.type == TvInputInfo.TYPE_HDMI }
        return all.filter { it.parentId == null }.map { info ->
            val label = info.loadLabel(context)?.toString()?.takeIf { it.isNotBlank() } ?: "HDMI"
            val child = all.firstOrNull { it.parentId == info.id }
            val custom = if (android.os.Build.VERSION.SDK_INT >= 24) child?.loadCustomLabel(context) else null
            val device = child?.let { custom ?: it.loadLabel(context) }?.toString()?.takeIf { it.isNotBlank() && it != label }
            Input(info.id, label, device)
        }.sortedBy { Regex("""\d+""").find(it.label)?.value?.toIntOrNull() ?: 99 }
    }

    // Selbst einrichten, solange nichts gewählt ist: Eingang mit einem per HDMI-CEC gemeldeten Fire TV und, wenn genau
    // ein Gimbo im Netz antwortet, dieser Stick. Läuft im Hintergrund; done meldet, ob sich etwas geändert hat.
    fun autoConfigure(context: Context, pickTarget: Boolean = true, done: ((Boolean) -> Unit)? = null) {
        val app = context.applicationContext
        sender.execute {
            var changed = false
            val cfg = config(app)
            if (cfg.inputId == null) {
                findStickInput(app)?.let { setInput(app, it); changed = true }
            }
            if (pickTarget && cfg.targetId == null) {
                discover().singleOrNull()?.let { setTarget(app, it); changed = true }
            }
            done?.invoke(changed)
        }
    }

    private val STICK_NAMES = listOf("fire tv", "firetv", "amazon")

    // HDMI-Anschluss, an dem per HDMI-CEC ein Fire TV gemeldet ist (alle Unter-Eingänge, z. B. hinter einer Soundbar)
    fun findStickInput(context: Context): String? {
        val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return null
        val all = runCatching { manager.tvInputList }.getOrNull().orEmpty().filter { it.type == TvInputInfo.TYPE_HDMI }
        return all.firstOrNull { info ->
            info.parentId != null && run {
                val custom = if (Build.VERSION.SDK_INT >= 24) runCatching { info.loadCustomLabel(context) }.getOrNull() else null
                (custom ?: info.loadLabel(context))?.toString().orEmpty().lowercase().let { l -> STICK_NAMES.any { l.contains(it) } }
            }
        }?.parentId
    }

    // Läuft gerade der gewählte Anschluss? Auch ein Unter-Eingang (CEC-Gerät) daran zählt.
    fun sameInput(context: Context, current: String, wanted: String): Boolean {
        if (current == wanted) return true
        val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return false
        return runCatching { manager.getTvInputInfo(current)?.parentId == wanted }.getOrDefault(false)
    }

    // Die Fernseher-App, die HDMI-Eingänge zeigt (beim Medion com.mediatek.wwtv.tvcenter/.nav.TurnkeyUiMainActivity)
    private val viewers = HashMap<String, ComponentName?>()

    fun viewer(context: Context, inputId: String): ComponentName? = synchronized(viewers) {
        viewers.getOrPut(inputId) {
            val intent = Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(inputId))
            runCatching {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, 0)?.activityInfo?.let { ComponentName(it.packageName, it.name) }
            }.getOrNull()
        }
    }

    // Eigener Schlüssel dieser Brücke: der Stick nimmt Home nur von der Brücke an, die er zuerst gesehen hat
    // (seine Kennung verrät die Suchantwort jedem im WLAN)
    private fun key(context: Context): String {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getString("key", null) ?: UUID.randomUUID().toString().also { p.edit().putString("key", it).apply() }
    }

    // Home an den gekoppelten Stick: überall nur ein aus dem Schlüssel berechneter Einmal-Wert, damit niemand im WLAN
    // den Schlüssel mitliest. Den Schlüssel selbst bekommt nur eine Stick-Kennung, die ihn noch nie bestätigt hat
    // (erster Kontakt, Gimbo neu installiert: neue Kennung), und nur an die Adresse, unter der sie eben geantwortet hat.
    // Eine schon bestätigte Kennung kann sich jedes Gerät im WLAN geben (die Suchantwort verrät sie): ihr nie wieder
    // den Schlüssel schicken, außer auf Wunsch (pair, Test-Taste: nach „Kopplung vergessen“ in Gimbo).
    fun sendHome(context: Context, waitMs: Long = 600, pair: Boolean = false, done: ((Boolean) -> Unit)? = null) {
        val app = context.applicationContext
        val cfg = config(app)
        val target = cfg.targetId ?: return done?.invoke(false) ?: Unit
        sender.execute {
            val key = key(app)
            // Uhrzeit vorne im Einmal-Wert: der Stick nimmt keine mitgeschnittenen alten Befehle mehr an
            fun home(): JSONObject = "${System.currentTimeMillis() / 1000}.${UUID.randomUUID()}".let { n ->
                JSONObject().put("app", "gimbo").put("t", "home").put("id", target).put("n", n).put("h", sign(key, n))
            }
            fun ok(replies: List<Pair<JSONObject, String>>) =
                replies.firstOrNull { it.first.optString("t") == "ok" && it.first.optString("id") == target }
            var ok = ok(exchange(home(), listOfNotNull(cfg.targetIp), waitMs = waitMs, stopOnFirst = true))
            if (ok == null) {
                val stick = locate(app, cfg)
                if (stick?.id == target && (pair || target != keyed(app))) {
                    ok = ok(exchange(home().put("k", key), listOf(stick.ip), waitMs = waitMs, stopOnFirst = true, broadcast = false))
                }
            }
            if (ok != null) {
                val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("keyed", ok.first.optString("id"))
                if (ok.second != config(app).targetIp) p.putString("target_ip", ok.second)
                p.apply()
            }
            done?.invoke(ok != null)
        }
    }

    // Kennung, die den Schlüssel schon hat (bestätigt mit „ok“)
    private fun keyed(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("keyed", null)

    // Den gewählten Stick im Netz suchen. Gimbo neu installiert oder zurückgesetzt: neue Kennung, gleicher Gerätename.
    // Ist die alte Kennung nicht mehr da, aber genau ein Gerät mit dem gewählten Namen, das übernehmen (der nächste
    // Home-Druck koppelt es dann).
    private fun locate(context: Context, cfg: Config): Device? {
        val found = discover(waitMs = 800)
        found.firstOrNull { it.id == cfg.targetId }?.let { return it }
        val name = cfg.targetName ?: return null
        return found.singleOrNull { it.name == name }?.also { setTarget(context, it) }
    }

    // Gleiche Rechnung wie RemoteHome.sign in Gimbo
    private fun sign(key: String, nonce: String): String =
        javax.crypto.Mac.getInstance("HmacSHA256").run {
            init(javax.crypto.spec.SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            doFinal(nonce.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        }

    // Gimbo-Geräte im Netz suchen
    fun discover(waitMs: Long = 1_500): List<Device> {
        val body = JSONObject().put("app", "gimbo").put("t", "discover")
        return exchange(body, emptyList(), waitMs = waitMs, stopOnFirst = false)
            .filter { it.first.optString("t") == "here" && it.first.optString("id").isNotEmpty() }
            .map { (o, ip) -> Device(o.optString("id"), o.optString("name").ifBlank { o.optString("model") }, o.optString("model"), ip) }
            .distinctBy { it.id }
    }

    // An die direkten Adressen und (broadcast) an alle im Netz senden, Antworten sammeln
    private fun exchange(
        body: JSONObject, direct: List<String>, waitMs: Long, stopOnFirst: Boolean, broadcast: Boolean = true,
    ): List<Pair<JSONObject, String>> {
        val bytes = body.toString().toByteArray(Charsets.UTF_8)
        val result = ArrayList<Pair<JSONObject, String>>()
        runCatching {
            DatagramSocket().use { s ->
                s.broadcast = true
                val own = direct.mapNotNull { runCatching { InetAddress.getByName(it) }.getOrNull() }.distinct()
                val wide = if (broadcast) broadcasts().distinct() - own.toSet() else emptyList()
                (own + wide).forEach { addr -> runCatching { s.send(DatagramPacket(bytes, bytes.size, addr, PORT)) } }
                val end = SystemClock.uptimeMillis() + waitMs
                val buf = ByteArray(2048)
                while (true) {
                    val left = end - SystemClock.uptimeMillis()
                    if (left <= 0) break
                    s.soTimeout = left.toInt().coerceAtLeast(1)
                    val p = DatagramPacket(buf, buf.size)
                    try {
                        s.receive(p)
                    } catch (_: SocketTimeoutException) {
                        break
                    }
                    val o = runCatching { JSONObject(String(p.data, 0, p.length, Charsets.UTF_8)) }.getOrNull() ?: continue
                    if (o.optString("app") != "gimbo") continue
                    result += o to (p.address.hostAddress ?: continue)
                    if (stopOnFirst) break
                }
            }
        }.onFailure { Log.w(TAG, "Netz: ${it.message}") }
        return result
    }

    private fun broadcasts(): List<InetAddress> {
        val list = ArrayList<InetAddress>()
        runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { it.isUp && !it.isLoopback }
                .forEach { nic -> nic.interfaceAddresses.mapNotNullTo(list) { it.broadcast } }
        }
        runCatching { list += InetAddress.getByName("255.255.255.255") }
        return list
    }
}
