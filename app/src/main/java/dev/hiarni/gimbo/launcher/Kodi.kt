package dev.hiarni.gimbo.launcher

import android.content.Context
import android.util.Base64
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class KodiAccount(val host: String, val port: Int, val user: String, val password: String) {
    val base: String get() = "http://$host:$port"
    val auth: String? get() = if (user.isEmpty() && password.isEmpty()) null
    else "Basic " + Base64.encodeToString("$user:$password".toByteArray(), Base64.NO_WRAP)
}

object Kodi {
    private const val PREFS = "kodi"
    private val packages = listOf("org.xbmc.kodi", "org.xbmc.kodi.beta")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var pendingOpen: Job? = null

    // Etwas anderes wurde gestartet: einen noch wartenden Titel nicht mehr hinterherschicken
    fun cancelPending() {
        pendingOpen?.cancel()
    }

    fun account(context: Context): KodiAccount? =
        if (!context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("connected", false)) null
        else draft(context).also { MediaImages.authorize(it.base, it.auth) }

    fun draft(context: Context): KodiAccount {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return KodiAccount(
            p.getString("host", "127.0.0.1") ?: "127.0.0.1",
            p.getInt("port", 8080),
            p.getString("user", "kodi") ?: "",
            p.getString("password", "") ?: "",
        )
    }

    fun signOut(context: Context) {
        MediaImages.authorize(draft(context).base, null)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("connected", false).apply()
    }

    // „http://192.168.1.5:8080/“ oder „192.168.1.5:8080“ → Host und ggf. Port getrennt; IPv6 in Klammern
    fun parseHost(input: String): Pair<String, Int?> {
        var h = input.trim().substringAfter("://").substringBefore('/').trim()
        if (h.isEmpty()) return "127.0.0.1" to null
        if (h.startsWith("[")) {
            val end = h.indexOf(']')
            if (end > 0) return h.substring(0, end + 1) to h.substring(end + 1).removePrefix(":").toIntOrNull()?.takeIf { it in 1..65535 }
        }
        if (h.count { it == ':' } > 1) return "[$h]" to null
        // Tippfehler wie „80800“: wie ohne Port (Feld oder 8080) statt „Kodi antwortet nicht“
        val port = h.substringAfter(':', "").toIntOrNull()?.takeIf { it in 1..65535 }
        h = h.substringBefore(':')
        return h to port
    }

    fun installed(context: Context): String? = packages.firstOrNull { InstalledApps.isInstalled(context.packageManager, it) }

    suspend fun check(account: KodiAccount): Int = withContext(Dispatchers.IO) {
        val (code, body) = rpc(account, "JSONRPC.Ping", JSONObject())
        when {
            code == 200 && body?.optString("result") == "pong" -> 200
            code == 200 -> -2
            else -> code
        }
    }

    fun save(context: Context, account: KodiAccount) {
        MediaImages.authorize(draft(context).base, null)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("host", account.host)
            .putInt("port", account.port)
            .putString("user", account.user)
            .putString("password", account.password)
            .putBoolean("connected", true)
            .apply()
        MediaImages.authorize(account.base, account.auth)
    }

    suspend fun fetchItems(context: Context, limit: Int = 10): List<MediaItem>? = withContext(Dispatchers.IO) {
        val account = account(context) ?: return@withContext null
        val filter = JSONObject().put("field", "inprogress").put("operator", "true").put("value", "")
        val sort = JSONObject().put("method", "lastplayed").put("order", "descending")
        val limits = JSONObject().put("start", 0).put("end", limit)
        val movies = rpc(
            account, "VideoLibrary.GetMovies",
            JSONObject().put("filter", filter).put("sort", sort).put("limits", limits)
                .put("properties", JSONArray(listOf("title", "resume", "art", "lastplayed", "runtime"))),
        )
        // Passwort geändert: abmelden, sonst bliebe die alte Reihe ohne Hinweis stehen
        if (movies.first == 401) {
            if (account(context) == account) signOut(context)   // inzwischen neu angemeldet: das neue Konto behalten
            return@withContext emptyList()
        }
        if (movies.first != 200 || movies.second?.has("result") != true) return@withContext null
        val episodes = rpc(
            account, "VideoLibrary.GetEpisodes",
            JSONObject().put("filter", filter).put("sort", sort).put("limits", limits)
                .put("properties", JSONArray(listOf("title", "showtitle", "season", "episode", "resume", "art", "lastplayed"))),
        )
        // Kamen die Folgen nicht (z. B. Zeitüberschreitung), nicht nur mit Filmen speichern: alte Reihe behalten
        if (episodes.first != 200 || episodes.second?.has("result") != true) return@withContext null
        val items = ArrayList<Pair<String, MediaItem>>()
        movies.second?.optJSONObject("result")?.optJSONArray("movies")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                runCatching { toItem(account, o, "movie") }.getOrNull()?.let { items += o.optString("lastplayed") to it }
            }
        }
        episodes.second?.optJSONObject("result")?.optJSONArray("episodes")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                runCatching { toItem(account, o, "episode") }.getOrNull()?.let { items += o.optString("lastplayed") to it }
            }
        }
        items.sortedByDescending { it.first }.map { it.second }.take(limit)
    }

    private fun toItem(account: KodiAccount, o: JSONObject, type: String): MediaItem {
        val resume = o.optJSONObject("resume")
        val position = resume?.optDouble("position", 0.0) ?: 0.0
        val total = resume?.optDouble("total", 0.0) ?: 0.0
        val progress = if (total > 0) (position / total).toFloat().coerceIn(0f, 1f) else 0f
        val rest = remainingText(position > 0, if (total > 0) ((total - position) / 60).toInt() else 0)
        val art = o.optJSONObject("art")
        fun img(vararg keys: String) = keys.firstNotNullOfOrNull { k -> art?.optString(k)?.takeIf { it.isNotBlank() } }
            ?.let { "${account.base}/image/${URLEncoder.encode(it, "UTF-8")}" }
        return if (type == "episode") {
            val season = o.optInt("season")
            val episode = o.optInt("episode")
            MediaItem(
                id = "e" + o.getInt("episodeid"),
                title = o.optString("showtitle").ifEmpty { o.optString("title") },
                subtitle = buildList {
                    if (season > 0 && episode > 0) add(trf("S{0} · F{1}", "S{0} · E{1}", season, episode))
                    rest?.let { add(it) }
                }.joinToString(" · ").ifEmpty { tr("Weiterschauen", "Continue watching") },
                progress = progress,
                thumbUrl = img("thumb", "tvshow.fanart", "tvshow.landscape"),
                backdropUrl = img("tvshow.fanart", "fanart"),
                source = Source.Kodi,
                logoUrl = img("tvshow.clearlogo", "clearlogo"),
                ref = "episodeid:" + o.getInt("episodeid"),
            )
        } else {
            MediaItem(
                id = "m" + o.getInt("movieid"),
                title = o.optString("title"),
                subtitle = listOfNotNull(tr("Film", "Movie"), rest).joinToString(" · "),
                progress = progress,
                thumbUrl = img("fanart", "landscape", "thumb", "poster"),
                backdropUrl = img("fanart"),
                source = Source.Kodi,
                logoUrl = img("clearlogo"),
                ref = "movieid:" + o.getInt("movieid"),
            )
        }
    }

    fun open(context: Context, item: MediaItem): Boolean {
        val account = account(context) ?: return false
        if (isOtherDevice(account.host, ownAddresses())) return playRemote(context.applicationContext, account, item)
        val pkg = installed(context) ?: return false
        val intent = AppResolver.launchIntent(context.packageManager, pkg) ?: return false
        if (!AppLauncher.tryStart(context, intent)) return false
        val (field, id) = item.ref.split(':').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: return true) }
        pendingOpen = scope.launch {
            val deadline = System.currentTimeMillis() + 30_000
            while (System.currentTimeMillis() < deadline) {
                if (check(account) == 200) {
                    delay(1_500)
                    play(account, field, id)
                    return@launch
                }
                delay(1_000)
            }
        }
        return true
    }

    // Kodi auf einem anderen Gerät: dort abspielen, hier keine App starten
    private fun playRemote(context: Context, account: KodiAccount, item: MediaItem): Boolean {
        val (field, id) = item.ref.split(':').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: return false) }
        cancelPending()
        pendingOpen = scope.launch {
            val ok = play(account, field, id)
            withContext(Dispatchers.Main) {
                val text = if (ok) trf("Läuft auf {0}", "Playing on {0}", account.host)
                else trf("{0} ist gerade nicht erreichbar.", "{0} can't be reached right now.", "Kodi")
                Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            }
        }
        return true
    }

    private fun play(account: KodiAccount, field: String, id: Int): Boolean = rpc(
        account, "Player.Open",
        JSONObject().put("item", JSONObject().put(field, id)).put("options", JSONObject().put("resume", true)),
    ).let { it.first == 200 && it.second?.has("result") == true }

    private fun ownAddresses(): Set<String> = runCatching {
        java.net.NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }.mapNotNull { it.hostAddress }.toSet()   // auch 127.0.0.1
    }.getOrDefault(emptySet())

    private val IPV4 = Regex("""\d{1,3}(\.\d{1,3}){3}""")

    // Nur bei einer IP-Adresse sicher zu sagen; Namen gelten wie bisher als dieses Gerät, ebenso alles, solange das Netz noch fehlt
    internal fun isOtherDevice(host: String, own: Set<String>): Boolean {
        val lan = own.filter { IPV4.matches(it) && !it.startsWith("127.") }
        return IPV4.matches(host) && !host.startsWith("127.") && lan.isNotEmpty() && host !in lan
    }

    private fun rpc(account: KodiAccount, method: String, params: JSONObject): Pair<Int, JSONObject?> = runCatching {
        val c = (URL("${account.base}/jsonrpc").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 3_000
            readTimeout = 8_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            account.auth?.let { setRequestProperty("Authorization", it) }
        }
        try {
            val payload = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method).put("params", params)
            c.outputStream.use { it.write(payload.toString().toByteArray()) }
            val code = c.responseCode
            code to (if (code == 200) JSONObject(c.inputStream.bufferedReader().use { it.readText() }) else null)
        } finally {
            c.disconnect()
        }
    }.getOrDefault(-1 to null)
}
