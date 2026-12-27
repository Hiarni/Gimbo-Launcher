package dev.hiarni.gimbo.launcher

import kotlinx.coroutines.sync.withLock
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class Source(val title: String) {
    Jellyfin("Jellyfin"),
    // Neu hinzugefügt vom eigenen Jellyfin- oder Emby-Server (welcher, steht in MediaItem.ref)
    Latest("Jellyfin"),
    // Wie Jellyfin, nur mit eigener Anmeldung und Öffnen in Ephyro
    Ephyro("Ephyro"),
    Plex("Plex"),
    Emby("Emby"),
    Kodi("Kodi"),
    Recent("Recent");

    val label: String
        get() = when (this) {
            Recent -> tr("Zuletzt genutzt", "Recently used")
            Latest -> tr("Neu hinzugefügt", "Recently added")
            else -> title
        }

    // Reihen-Überschrift und daneben klein die Quelle
    val heading: String
        get() = when (this) {
            Recent -> tr("Zuletzt genutzt", "Recently used")
            Latest -> tr("Neu hinzugefügt", "Recently added")
            else -> tr("Weiterschauen", "Continue watching")
        }
    val tag: String? get() = if (this == Recent) null else title

    companion object {
        val DefaultOrder = listOf(Jellyfin, Latest, Ephyro, Plex, Emby, Kodi, Recent)

        // Gespeicherte Reihenfolge um später dazugekommene Quellen ergänzen: „Neu hinzugefügt“ unter Jellyfin,
        // Ephyro unter beiden, alle anderen ans Ende
        fun completeOrder(saved: List<Source>): List<Source> {
            val known = saved.distinct()
            val list = (known + DefaultOrder.filter { it !in known && it != Latest && it != Ephyro }).toMutableList()
            if (Latest !in list) list.add((list.indexOf(Jellyfin) + 1).coerceIn(0, list.size), Latest)
            if (Ephyro !in list) list.add((maxOf(list.indexOf(Jellyfin), list.indexOf(Latest)) + 1).coerceIn(0, list.size), Ephyro)
            return list
        }
    }
}

data class MediaItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val progress: Float,
    val thumbUrl: String?,
    val backdropUrl: String?,
    val source: Source = Source.Jellyfin,
    val ref: String = id,
    // Schriftzug des Films/der Serie (durchsichtiges PNG), für den Ruhemodus
    val logoUrl: String? = null,
    // Plakat hochkant (Neu hinzugefügt)
    val posterUrl: String? = null,
) {
    val key: String get() = "${source.name}:$id"

    // Server, von dem der Eintrag kommt: bei „Neu hinzugefügt“ Jellyfin, Ephyro oder Emby (steht in ref)
    val server: Source get() = when {
        source != Source.Latest -> source
        ref == Source.Emby.name -> Source.Emby
        ref == Source.Ephyro.name -> Source.Ephyro
        else -> Source.Jellyfin
    }
}

data class MediaRow(val source: Source, val items: List<MediaItem>)

object MediaImages {
    private val headers = HashMap<String, String>()

    private val cache = object : LruCache<String, Bitmap>(
        minOf(32L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 5).toInt(),
    ) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount

        // Verdrängt oder entfernt: auch die gemerkte Breite vergessen (sonst wächst die Tabelle über Monate)
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {
            if (newValue == null) loadedFor.remove(key)
        }
    }

    fun authorize(prefix: String, header: String?) = synchronized(headers) {
        if (header == null) headers.remove(prefix) else headers[prefix] = header
    }

    // Fehlgeschlagene Adressen (404, Server weg) nicht bei jedem Neuaufbau der Karte erneut anfragen
    private val failed = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private const val RETRY_MS = 10 * 60_000L

    // Steigt, wenn Netz oder Server wieder da sind: leere Karten laden ihr Bild dann erneut
    var generation by mutableIntStateOf(0)
        private set

    // clear = true: auch gemerkte 404-Adressen neu versuchen (nach Netz- oder Serverausfall), sonst nur leere Karten
    fun retryFailed(clear: Boolean = true) {
        val anyMissing = missed.isNotEmpty() || (clear && failed.isNotEmpty())
        if (clear) failed.clear()
        // Sonst nur abgelaufene: Adressen von Titeln, die längst aus den Reihen sind, fragt niemand mehr an
        else (android.os.SystemClock.elapsedRealtime() - RETRY_MS).let { old -> failed.entries.removeAll { it.value < old } }
        // Leeren: sonst hält ein für immer fehlendes Bild (Titel nicht mehr in der Liste, Kodi aus) jede Aktualisierung
        // für einen Neustart aller Bilder offen; was wieder scheitert, trägt sich neu ein
        missed.clear()
        if (anyMissing) android.os.Handler(android.os.Looper.getMainLooper()).post { generation++ }
    }

    // Adressen, deren Bild zuletzt nicht geladen werden konnte (Netz, Server weg, 404)
    private val missed = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    private fun recentlyFailed(url: String): Boolean {
        val at = failed[url] ?: return false
        if (android.os.SystemClock.elapsedRealtime() - at < RETRY_MS) return true
        failed.remove(url)
        return false
    }

    fun forget(url: String) {
        cache.remove(url)
        for (level in 0..3) cache.remove("soft$level:$url")
    }

    fun peek(url: String): Bitmap? = cache.get(url)

    // Die scharfe Fassung liegt nie im Speicher (siehe backdrop), unter der Adresse läge nur ein kleineres Kartenbild
    fun peekBackdrop(url: String, blur: Int): Bitmap? = if (blur <= 0) null else cache.get("soft$blur:$url")

    fun put(url: String, bitmap: Bitmap) {
        cache.put(url, bitmap)
    }

    // Für welche Breite ein Bild geladen wurde: die Diashow (960) bekommt nicht das kleine Kartenbild (520)
    private val loadedFor = java.util.concurrent.ConcurrentHashMap<String, Int>()

    suspend fun image(context: Context, url: String, maxWidth: Int = 960, keep: Boolean = true): Bitmap? = withContext(Dispatchers.IO) {
        val cached = cache.get(url)
        if (cached != null && (loadedFor[url] ?: maxWidth) >= maxWidth) return@withContext cached
        load(context, url, maxWidth = maxWidth)?.also {
            it.prepareToDraw()
            // Fotos im Ruhemodus (über 960 breit) und sehr große Bilder nicht ablegen: sie würden alle Kartenbilder verdrängen
            if (keep && maxWidth <= 960 && it.byteCount <= cache.maxSize() / 4) {
                cache.put(url, it)
                loadedFor[url] = maxWidth
            }
        } ?: cached
    }

    // Foto vom Gerät (Ruhemodus): verkleinert dekodieren und nach der Angabe aus der Medienbibliothek drehen
    private fun loadContent(context: Context, url: String, maxWidth: Int): Bitmap? = runCatching {
        val rot = url.substringAfter(AmbientPhotos.ROTATION, "0").toIntOrNull() ?: 0
        val uri = android.net.Uri.parse(url.substringBefore(AmbientPhotos.ROTATION))
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        // Rahmen in Bildschirm-Proportion (z. B. 1600 × 900); hochkant gedrehte Fotos passen ihn mit vertauschten Seiten an
        val turned = rot % 180 != 0
        val boxW = maxWidth
        val boxH = maxWidth * 9 / 16
        val w = if (turned) bounds.outHeight else bounds.outWidth
        val h = if (turned) bounds.outWidth else bounds.outHeight
        var sample = 1
        while (w / (sample * 2) >= boxW || h / (sample * 2) >= boxH) sample *= 2
        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null
        // Genau einpassen und drehen in einem Schritt (spart Speicher gegenüber einer vollen Zwischenkopie)
        val scale = minOf(1f, minOf(boxW.toFloat() / (if (turned) bmp.height else bmp.width), boxH.toFloat() / (if (turned) bmp.width else bmp.height)))
        if (rot % 360 == 0 && scale >= 1f) bmp else {
            val m = android.graphics.Matrix().apply {
                postScale(scale, scale)
                postRotate(rot.toFloat())
            }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true).also { if (it !== bmp) bmp.recycle() }
        }
    }.getOrNull()

    // Titelbild für den Hintergrund, je nach Einstellung weichgezeichnet (0 = scharf … 3 = stark)
    suspend fun backdrop(context: Context, url: String, blur: Int): Bitmap? {
        val key = "soft$blur:$url"
        cache.get(key)?.let { return it }
        // Scharf in voller Bildschirmbreite, sonst wirkt das Bild auf 1080p aufgezogen weich.
        // shortcut: die scharfe Fassung (8 MB) wird nicht abgelegt, sie würde die Kartenbilder verdrängen; beim
        // erneuten Auswählen lädt sie neu (im Heimnetz schnell), bei Bedarf einen eigenen Platz für 1–2 Bilder anlegen
        if (blur <= 0) return image(context, url, maxWidth = 1920, keep = false)
        // Weichgezeichnet wird nur die weiche Fassung abgelegt
        val sharp = image(context, url, keep = false) ?: return null
        return withContext(Dispatchers.Default) {
            runCatching { TileImages.soften(sharp, width = 960, radius = blur, passes = 2) }.getOrDefault(sharp)
        }.also {
            it.prepareToDraw()
            cache.put(key, it)
        }
    }

    private fun load(context: Context, url: String, maxWidth: Int = 960): Bitmap? {
        if (url.startsWith(RecentApps.SCHEME)) return RecentApps.banner(context, url.removePrefix(RecentApps.SCHEME))
        if (url.startsWith("content://")) return loadContent(context, url, maxWidth)
        if (recentlyFailed(url)) return null
        return runCatching {
            val c = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 10_000
                synchronized(headers) { headers.entries.firstOrNull { url == it.key || url.startsWith(it.key + "/") }?.value }
                    ?.let { setRequestProperty("Authorization", it) }
            }
            try {
                val code = c.responseCode
                if (code != 200) {
                    // Nur „gibt es nicht“ merken; Serverfehler oder Umleitungen bei einem Ausfall nicht
                    if (code == 404 || code == 410) failed[url] = android.os.SystemClock.elapsedRealtime()
                    null
                } else {
                    // Manche Server (z. B. Kodi) liefern das Originalbild: nur so groß dekodieren, wie es gezeigt wird
                    val bytes = c.inputStream.use { it.readBytes() }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var fit = 1
                    while (bounds.outWidth / (fit * 2) >= maxWidth) fit *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = fit }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                }
            } finally {
                c.disconnect()
            }
        }.getOrNull().also { if (it == null) missed.add(url) else missed.remove(url) }
    }
}

object Shelves {
    private const val PREFS = "shelves"
    // Abgerufen wird immer die größte wählbare Anzahl; gezeigt so viele, wie eingestellt (wirkt sofort)
    private const val LIMIT = 30
    val CountRange = 1..30

    var items by mutableStateOf<Map<Source, List<MediaItem>>>(emptyMap())
        private set

    var revision by mutableIntStateOf(0)
        private set

    private var restored = false

    fun restore(context: Context) {
        if (restored) return
        restored = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        items = Source.entries.associateWith { s ->
            if (!connected(context, s)) emptyList() else runCatching { decode(s, p.getString(s.name, null)) }.getOrDefault(emptyList())
        }.filterValues { it.isNotEmpty() }
    }

    fun connected(context: Context, source: Source): Boolean = when (source) {
        Source.Jellyfin -> Jellyfin.account(context) != null
        Source.Latest -> Jellyfin.account(context) != null || Ephyro.account(context) != null || Emby.account(context) != null
        Source.Ephyro -> Ephyro.account(context) != null
        Source.Emby -> Emby.account(context) != null
        Source.Plex -> Plex.account(context) != null
        Source.Kodi -> Kodi.account(context) != null
        Source.Recent -> RecentApps.granted(context)
    }

    // „Neu hinzugefügt“ kommt von Jellyfin, ohne Jellyfin-Konto von Ephyro, sonst von Emby
    fun latestFrom(context: Context): Source = when {
        Jellyfin.account(context) != null -> Source.Jellyfin
        Ephyro.account(context) != null -> Source.Ephyro
        Emby.account(context) != null -> Source.Emby
        else -> Source.Jellyfin
    }

    fun serverName(context: Context, source: Source): String? = when (source) {
        Source.Jellyfin -> Jellyfin.account(context)?.let { it.serverName.ifEmpty { it.server } }
        Source.Latest -> serverName(context, latestFrom(context))
        Source.Ephyro -> Ephyro.account(context)?.let { it.serverName.ifEmpty { it.server } }
        Source.Emby -> Emby.account(context)?.let { it.serverName.ifEmpty { it.server } }
        Source.Plex -> Plex.account(context)?.serverName
        Source.Kodi -> Kodi.account(context)?.let { "${it.host}:${it.port}" }
        Source.Recent -> null
    }

    fun rows(context: Context, config: LauncherConfig, all: Map<Source, List<MediaItem>> = items): List<MediaRow> =
        config.rowOrder.filter { config.rowOn(it) && connected(context, it) }
            .mapNotNull { s ->
                all[s]?.takeIf { it.isNotEmpty() }?.let { list ->
                    val shown = list.take(if (s == Source.Latest) config.latestCount else config.shelfCount)
                    MediaRow(s, if (s == Source.Recent) named(shown, config) else shown)
                }
            }

    // Zuletzt genutzte Apps mit den eigenen Namen aus der App-Übersicht
    private fun named(items: List<MediaItem>, config: LauncherConfig): List<MediaItem> =
        if (config.appNames.isEmpty()) items else items.map { item -> config.appNames[item.id]?.let { item.copy(title = it) } ?: item }

    fun changed() {
        revision++
    }

    fun signOut(context: Context, source: Source) {
        when (source) {
            Source.Jellyfin -> Jellyfin.signOut(context)
            Source.Latest -> Unit
            Source.Ephyro -> Ephyro.signOut(context)
            Source.Emby -> Emby.signOut(context)
            Source.Plex -> Plex.signOut(context)
            Source.Kodi -> Kodi.signOut(context)
            Source.Recent -> Unit
        }
        userSignedOut.add(source)
        set(context, source, emptyList())
        if ((source == Source.Jellyfin || source == Source.Ephyro || source == Source.Emby) && items[Source.Latest]?.firstOrNull()?.server == source) {
            set(context, Source.Latest, emptyList())
        }
        changed()
    }

    private val refreshing = kotlinx.coroutines.sync.Mutex()
    private val down = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Source, Boolean>())

    // Von Hand abgemeldet, während ein Abruf lief: keine Meldung „Anmeldung abgelaufen“
    private val userSignedOut = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Source, Boolean>())

    // Liefert die Quellen, deren Anmeldung beim Abruf abgelaufen ist (vom Server abgelehnt, nicht von Hand abgemeldet).
    // Im Lock: laufen zwei Abrufe nacheinander, meldet nur der erste die Quelle
    suspend fun refresh(context: Context, config: LauncherConfig): List<Source> = refreshing.withLock { refreshNow(context, config) }

    private suspend fun refreshNow(context: Context, config: LauncherConfig): List<Source> = coroutineScope {
        val app = context.applicationContext
        userSignedOut.clear()
        val before = Source.entries.filter { it != Source.Recent && it != Source.Latest && connected(app, it) }
        val wanted = Source.entries.filter { config.rowOn(it) && connected(app, it) }
        wanted.map { s ->
            async {
                val fresh = withTimeoutOrNull(25_000) { runCatching { fetch(app, s) }.getOrNull() }
                if (fresh != null) {
                    set(app, s, fresh)
                    // Server antwortet (wieder): leere Karten neu laden; nach einem Ausfall auch gemerkte Fehladressen
                    if (s != Source.Recent) MediaImages.retryFailed(clear = down.remove(s))
                } else if (s != Source.Recent) {
                    down.add(s)
                }
                if (!connected(app, s)) {
                    set(app, s, emptyList())
                    changed()
                }
            }
        }.awaitAll()
        // Alle Konten, nicht nur die der eingeschalteten Reihen: auch „Neu hinzugefügt“ meldet ein abgelaufenes ab
        before.filter { !connected(app, it) && !userSignedOut.contains(it) }
    }

    private suspend fun fetch(context: Context, source: Source): List<MediaItem>? = when (source) {
        Source.Jellyfin -> Jellyfin.fetchItems(context, LIMIT)
        Source.Latest -> when (latestFrom(context)) {
            Source.Emby -> Emby.fetchLatest(context, LIMIT)
            Source.Ephyro -> Ephyro.fetchLatest(context, LIMIT)
            else -> Jellyfin.fetchLatest(context, LIMIT)
        }
        Source.Ephyro -> Ephyro.fetchItems(context, LIMIT)
        Source.Emby -> Emby.fetchItems(context, LIMIT)
        Source.Plex -> Plex.fetchItems(context, LIMIT)
        Source.Kodi -> Kodi.fetchItems(context, LIMIT)
        Source.Recent -> RecentApps.fetchItems(context, LIMIT)
    }

    @Synchronized
    private fun set(context: Context, source: Source, list: List<MediaItem>) {
        if (items[source] == list) return
        items = items.toMutableMap().apply { if (list.isEmpty()) remove(source) else put(source, list) }
        if (source == Source.Recent) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (list.isEmpty()) remove(source.name) else putString(source.name, encode(list))
        }.apply()
    }

    fun open(context: Context, item: MediaItem): Boolean = when (item.source) {
        Source.Jellyfin -> Jellyfin.open(context, item)
        Source.Latest -> when (item.server) {
            Source.Emby -> Emby.open(context, item)
            Source.Ephyro -> Ephyro.open(context, item)
            else -> Jellyfin.open(context, item)
        }
        Source.Ephyro -> Ephyro.open(context, item)
        Source.Emby -> Emby.open(context, item)
        Source.Plex -> Plex.open(context, item)
        Source.Kodi -> Kodi.open(context, item)
        Source.Recent -> RecentApps.open(context, item)
    }

    private fun encode(list: List<MediaItem>): String = JSONArray().apply {
        list.forEach { i ->
            put(
                JSONObject().put("id", i.id).put("title", i.title).put("subtitle", i.subtitle).put("progress", i.progress.toDouble())
                    .put("thumb", i.thumbUrl ?: "").put("backdrop", i.backdropUrl ?: "").put("ref", i.ref)
                    .put("logo", i.logoUrl ?: "").put("poster", i.posterUrl ?: ""),
            )
        }
    }.toString()

    private fun decode(source: Source, json: String?): List<MediaItem> {
        if (json == null || source == Source.Recent) return emptyList()
        val a = JSONArray(json)
        return (0 until a.length()).map { n ->
            val o = a.getJSONObject(n)
            MediaItem(
                id = o.getString("id"),
                title = o.optString("title"),
                subtitle = o.optString("subtitle"),
                progress = o.optDouble("progress", 0.0).toFloat(),
                thumbUrl = o.optString("thumb").ifEmpty { null },
                backdropUrl = o.optString("backdrop").ifEmpty { null },
                source = source,
                ref = o.optString("ref").ifEmpty { o.getString("id") },
                logoUrl = o.optString("logo").ifEmpty { null },
                posterUrl = o.optString("poster").ifEmpty { null },
            )
        }
    }
}
