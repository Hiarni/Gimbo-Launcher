package dev.hiarni.gimbo.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.android.resources.ScreenRatio
import com.android.resources.ScreenSize
import com.android.resources.UiMode
import dev.hiarni.gimbo.launcher.ui.LauncherScreen
import dev.hiarni.gimbo.launcher.ui.Shot
import org.junit.After
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import java.util.Calendar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Screenshots für README und CI (Vergleich mit docs/, siehe ShotHandler und app/build.gradle.kts).
// Fernseher 1920×1080, feste Uhrzeit, Beispiel-Apps und -Medien; Seiten und Fokus über die Debug-Haken in ui/Shot.
class Shots {
    private val handler = ShotHandler()

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.NEXUS_5.copy(
            screenWidth = 1920,
            screenHeight = 1080,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            ratio = ScreenRatio.LONG,
            size = ScreenSize.XLARGE,
            uiMode = UiMode.TELEVISION,
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        useDeviceResolution = true,
        snapshotHandler = handler,
    )

    @After fun check() = handler.check()

    // Galerien und Vorschauen haben kein Vergleichsbild in docs/, beim Prüfen überspringen
    private fun extra() = assumeFalse(handler.verify)

    private var en = false
    private fun l(de: String, en: String) = if (this.en) en else de

    private val tiles get() = listOf(
        Tile("t1", "app.mediathek", l("Mediathek", "Library"), TileStyle.Icon, 0xFF3D6FE8, showLabel = true),
        Tile("t2", "app.videos", "Videos", TileStyle.Icon, 0xFFE5443A, showLabel = true),
        Tile("t3", "app.musik", l("Musik", "Music"), TileStyle.Icon, 0xFF2E9E63, showLabel = true),
    )

    private val appKinds = listOf(
        Triple("Browser", "Browser", 0xFF3D6FE8), Triple("Dateien", "Files", 0xFF596079), Triple("Fotos", "Photos", 0xFFE0A21B),
        Triple("Kalender", "Calendar", 0xFFE8672C), Triple("Mediathek", "Library", 0xFF3D6FE8), Triple("Musik", "Music", 0xFF2E9E63),
        Triple("Nachrichten", "News", 0xFFE5443A), Triple("Podcasts", "Podcasts", 0xFF8E4FD6), Triple("Radio", "Radio", 0xFFD2458C),
        Triple("Sport", "Sports", 0xFF13A3B5), Triple("Videos", "Videos", 0xFFE5443A), Triple("Wetter", "Weather", 0xFF13A3B5),
    )
    private val apps get() = appKinds.map { (de, enName, c) -> Triple(l(de, enName), de, c) }.sortedBy { it.first.lowercase() }

    private val place get() = WeatherPlace(l("Musterstadt", "Riverside"), 0.0, 0.0)

    private val base get() = LauncherConfig(
        language = if (en) AppLanguage.English else AppLanguage.Deutsch,
        tiles = tiles,
        tileScale = 0.9f,
        weatherPlace = place,
        backdrop = Backdrop.Follow,
    )

    private fun weather() = Weather(
        temperature = 12,
        code = 2,
        isDay = true,
        fetchedAt = System.currentTimeMillis(),
        apparent = 10,
        humidity = 64,
        wind = 9,
        allDays = listOf(
            DayForecast(l("Heute", "Today"), 2, 14, 6, 10, sunrise = "06:12", sunset = "18:04"),
            DayForecast(l("So", "Sun"), 0, 16, 5, 0),
            DayForecast(l("Mo", "Mon"), 1, 15, 7, 5),
            DayForecast(l("Di", "Tue"), 61, 11, 6, 70),
            DayForecast(l("Mi", "Wed"), 3, 12, 5, 20),
            DayForecast(l("Do", "Thu"), 0, 15, 4, 0),
            DayForecast(l("Fr", "Fri"), 1, 17, 6, 5),
        ),
        allHours = (0 until 13).map { i ->
            val temps = listOf(12, 13, 13, 14, 14, 13, 12, 11, 10, 9, 8, 8, 7)
            HourForecast("%02d".format(10 + i), if (i < 6) 2 else if (i < 9) 3 else 0, temps[i], if (i in 6..8) 30 else 5, 0f, i < 8)
        },
    )

    private val items get() = listOf(
        MediaItem("i1", l("Die stille Bucht", "The Quiet Bay"), l("S2 · F5 · noch 23 Min", "S2 · E5 · 23 min left"), 0.62f, "art:bay", "art:bay", Source.Jellyfin, logoUrl = "logo:bay"),
        MediaItem("i2", l("Kaltfront", "Cold Front"), l("Film · noch 1 Std 12 Min", "Movie · 1 hr 12 min left"), 0.35f, "art:peaks", "art:peaks", Source.Jellyfin),
        MediaItem("i3", l("Hafenstadt", "Harbor Town"), l("S1 · F3 · noch 9 Min", "S1 · E3 · 9 min left"), 0.82f, "art:city", "art:city", Source.Jellyfin),
        MediaItem("i4", l("Nordlicht", "Northern Lights"), l("Doku · noch 48 Min", "Documentary · 48 min left"), 0.14f, "art:aurora", "art:aurora", Source.Jellyfin),
        MediaItem("i5", l("Das letzte Signal", "The Last Signal"), l("Film · noch 54 Min", "Movie · 54 min left"), 0.5f, "art:tower", "art:tower", Source.Jellyfin),
    )
    private val plexItems get() = listOf(
        MediaItem("p1", l("Gipfelwege", "Summit Trails"), l("S1 · F2 · noch 31 Min", "S1 · E2 · 31 min left"), 0.4f, "art:peaks2", "art:peaks2", Source.Plex),
        MediaItem("p2", l("Leuchtturm", "Lighthouse"), l("Film · noch 22 Min", "Movie · 22 min left"), 0.78f, "art:tower2", "art:tower2", Source.Plex),
        MediaItem("p3", l("Polarnacht", "Polar Night"), l("Doku · noch 1 Std 5 Min", "Documentary · 1 hr 5 min left"), 0.22f, "art:aurora2", "art:aurora2", Source.Plex),
        MediaItem("p4", l("Küstenlinie", "Coastline"), l("S3 · F1 · Nächste Folge", "S3 · E1 · Next episode"), 0f, "art:bay2", "art:bay2", Source.Plex),
        MediaItem("p5", l("Stadtlichter", "City Lights"), l("Film · noch 47 Min", "Movie · 47 min left"), 0.55f, "art:city2", "art:city2", Source.Plex),
    )
    private val recentKinds = listOf(
        Triple(l("Filme", "Movies"), 0xFFE5443A, l("Gerade eben", "Just now")),
        Triple(l("Serien", "Series"), 0xFF3D6FE8, l("Vor 2 Std.", "2 h ago")),
        Triple("Sport", 0xFF13A3B5, l("Gestern", "Yesterday")),
        Triple(l("Musik", "Music"), 0xFF2E9E63, l("Vor 3 Tagen", "3 days ago")),
        Triple("Podcasts", 0xFF8E4FD6, l("Vor 4 Tagen", "4 days ago")),
    )
    private val recentItems get() = recentKinds.map { (name, _, ago) ->
        MediaItem("app.$name", name, ago, 0f, "app:app.$name", null, Source.Recent)
    }
    // Neu hinzugefügt (Plakate aus denselben Testbildern)
    private val latestItems get() = listOf(
        MediaItem("n1", l("Gipfelwege", "Summit Trails"), l("Film · 2025", "Movie · 2025"), 0f, "art:peaks2", "art:peaks2", Source.Latest, posterUrl = "poster:peaks2"),
        MediaItem("n2", l("Polarnacht", "Polar Night"), l("3 neue Folgen", "3 new episodes"), 0f, "art:aurora2", "art:aurora2", Source.Latest, posterUrl = "poster:aurora2"),
        MediaItem("n3", l("Stadtlichter", "City Lights"), l("Film · 2024", "Movie · 2024"), 0f, "art:city2", "art:city2", Source.Latest, posterUrl = "poster:city2"),
        MediaItem("n4", l("Küstenlinie", "Coastline"), l("S1 · F2 · Neu", "S1 · E2 · New"), 0f, "art:bay2", "art:bay2", Source.Latest, posterUrl = "poster:bay2"),
        MediaItem("n5", l("Leuchtturm", "Lighthouse"), l("Film · 2025", "Movie · 2025"), 0f, "art:tower2", "art:tower2", Source.Latest, posterUrl = "poster:tower2"),
        MediaItem("n6", l("Nordlicht", "Northern Lights"), l("Doku · 2025", "Documentary · 2025"), 0f, "art:aurora", "art:aurora", Source.Latest, posterUrl = "poster:aurora"),
    )
    private val rowsList get() = listOf(
        MediaRow(Source.Jellyfin, items), MediaRow(Source.Latest, latestItems), MediaRow(Source.Plex, plexItems), MediaRow(Source.Recent, recentItems),
    )

    private fun prepare() {
        Shot.now = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 14, 10, 30, 0) }.timeInMillis
        Shot.allInstalled = true
        Shot.apps = apps.map { (label, key, _) -> InstalledApp("app.${key.lowercase()}", label) }
        Shot.sheets = emptyList()
        Shot.shelfFocus = false
        Shot.focusTile = null
        Shot.focusItem = null
        Shot.inputs = null
        Shot.appMenu = null
        Shot.ambient = false
        HdmiInputs.cached = emptyList()
        AppUpdates.all = emptyList()
        ImageCache.retryMissing()
        val glyph = mapOf("app.mediathek" to "Mediathek", "app.videos" to "Videos", "app.musik" to "Musik")
        tiles.forEach { ImageCache.put(InstalledApps.iconKey(it.packageName), icon(glyph.getValue(it.packageName), it.color)) }
        apps.forEach { (_, key, color) -> ImageCache.put(InstalledApps.iconKey("app.${key.lowercase()}"), icon(key, color)) }
        (items + plexItems).forEach { item ->
            val kind = item.thumbUrl!!.removePrefix("art:").trimEnd('2')
            MediaImages.put(item.thumbUrl, art(kind, 480, 270).let { if (item.thumbUrl.endsWith("2")) mirror(it) else it })
            MediaImages.put("soft1:${item.thumbUrl}", art(kind, 960, 540))
        }
        latestItems.forEach { item ->
            val kind = item.thumbUrl!!.removePrefix("art:").trimEnd('2')
            MediaImages.put(item.posterUrl!!, art(kind, 320, 480, item.title, item.subtitle.substringBefore(" ·").uppercase()))
        }
        MediaImages.put("logo:bay", titleLogo(l("DIE STILLE BUCHT", "THE QUIET BAY")))
        val glyphs = listOf("Videos", "Mediathek", "Sport", "Musik", "Podcasts")
        recentKinds.forEachIndexed { i, (name, color, _) -> MediaImages.put("app:app.$name", appBanner(glyphs[i], color)) }
    }

    private fun shoot(
        name: String,
        config: LauncherConfig? = null,
        focus: String? = "t1",
        shelf: Boolean = false,
        sheets: List<String> = emptyList(),
        rowsShown: Boolean = false,
        readme: Boolean = true,
        prepareMore: () -> Unit = {},
        weather: Weather = weather(),
    ) {
        I18n.apply(if (en) AppLanguage.English else AppLanguage.Deutsch)
        prepare()
        prepareMore()
        val config = config ?: base
        Shot.sheets = sheets
        Shot.focusTile = focus
        if (shelf) {
            Shot.shelfFocus = true
            Shot.focusItem = "Jellyfin:i1"
            Shot.focusTile = null
        }
        handler.readme = readme
        paparazzi.snapshot(if (en) "en-$name" else name) {
            LauncherScreen(
                config = config,
                weather = weather,
                initialTileId = focus ?: "t1",
                showHomeSetup = false,
                onConfigChange = {},
                onLaunch = {},
                onOpenFireTvSettings = {},
                animateIntro = false,
                rows = if (shelf || rowsShown) rowsList else emptyList(),
            )
        }
    }

    private fun both(block: () -> Unit) { en = false; block(); en = true; block(); en = false }
    private fun extraBoth(block: () -> Unit) { extra(); both(block) }

    @Test fun start() = both { shoot("start", config = base.copy(backdrop = Backdrop.Wetter, clockStyle = ClockStyle.Kontrast, weatherStyle = WeatherStyle.FuenfTage)) }
    // Titelbild der README: ein Tag mit „Tageszeit & Wetter“ (heldenbild.py macht daraus die Animation im Fernseher)
    @Test fun heldenbild() = extraBoth {
        listOf(Triple("morgen", 8 to 40, 0), Triple("mittag", 12 to 40, 2), Triple("abend", 17 to 52, 0), Triple("nacht", 21 to 30, 0)).forEach { (name, hm, code) ->
            shoot("held-$name", config = base.copy(backdrop = Backdrop.Wetter, clockStyle = ClockStyle.Kontrast, weatherStyle = WeatherStyle.FuenfTage),
                readme = false, weather = weather().copy(code = code, isDay = name != "nacht"), prepareMore = {
                    Shot.now = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 28, hm.first, hm.second, 0) }.timeInMillis
                })
        }
    }
    @Test fun stile() = both { shoot("stile", config = base.copy(backdrop = Backdrop.Ozean), sheets = listOf("settings", "clock")) }
    @Test fun alleApps() = both { shoot("alle-apps", config = base.copy(backdrop = Backdrop.Lavendel), sheets = listOf("apps")) }
    @Test fun hintergruende() = both { shoot("hintergruende", config = base.copy(backdrop = Backdrop.Abendrot), sheets = listOf("settings", "backdrops")) }
    // Galerie der Hintergründe für die README (nur Deutsch, ohne Beschriftung; die setzt galerie.py)
    @Test fun galerie() {
        extra()
        listOf(Backdrop.Nordlicht, Backdrop.Ozean, Backdrop.Lavendel, Backdrop.Abendrot, Backdrop.Glut, Backdrop.Wueste,
            Backdrop.Wald, Backdrop.Mitternacht, Backdrop.Neon, Backdrop.Retro, Backdrop.Galaxie, Backdrop.Kino, Backdrop.Stadion,
            Backdrop.Tiefsee, Backdrop.Winter, Backdrop.Kirschbluete, Backdrop.Sommernacht, Backdrop.Gruselnacht).forEach { b ->
            shoot("galerie-${b.name.lowercase()}", config = base.copy(backdrop = b, clockStyle = ClockStyle.Kontrast, weatherStyle = WeatherStyle.FuenfTage), readme = false)
        }
    }
    // README: Ruhemodus (Diashow) und Einrichtungsseite
    @Test fun ruhemodus() = both {
        shoot("ruhemodus", config = base.copy(ambientBackground = AmbientBackground.Medien, clockStyle = ClockStyle.Kontrast), rowsShown = true, prepareMore = { Shot.ambient = true })
    }
    @Test fun ruhemodusSeite() = both {
        shoot("ruhemodus-seite", config = base.copy(ambientBackground = AmbientBackground.Medien, backdrop = Backdrop.Winter), sheets = listOf("settings", "ambient"))
    }
    @Test fun einrichtung() {
        Setup.shotNotReady = true
        try {
            both { shoot("einrichtung", config = base.copy(backdrop = Backdrop.Tiefsee), sheets = listOf("settings", "setup")) }
        } finally {
            Setup.shotNotReady = false
        }
    }
    // Galerien für die README: alle Uhr- und Wetter-Stile (Kopfbereich schneidet galerie.py aus) und die Kachel-Arten
    @Test fun galerieUhren() {
        extra()
        ClockStyle.entries.forEach { c ->
            shoot("uhr-${c.name.lowercase()}", config = base.copy(clockStyle = c, weatherEnabled = false, backdrop = Backdrop.Mitternacht), readme = false)
        }
    }
    @Test fun galerieWetter() {
        extra()
        WeatherStyle.entries.forEach { w ->
            shoot("wetter-${w.name.lowercase()}", config = base.copy(clockStyle = ClockStyle.Zeile, weatherStyle = w, backdrop = Backdrop.Ozean), readme = false)
        }
    }
    @Test fun galerieKacheln() = extraBoth {
        shoot("kacheln", config = base.copy(
            backdrop = Backdrop.Abendrot,
            tiles = listOf(
                Tile("k1", "app.mediathek", l("Mediathek", "Library"), TileStyle.Gimbo, 0xFF3D6FE8, showLabel = true),
                Tile("k2", "app.videos", "Videos", TileStyle.Icon, 0xFFE5443A, showLabel = true),
                Tile("k3", "app.musik", l("Musik", "Music"), TileStyle.Glas, 0xFF2E9E63, showLabel = true),
            ),
        ), focus = "k1", readme = false)
    }
    @Test fun bearbeiten() = both { shoot("bearbeiten", config = base.copy(backdrop = Backdrop.Wald), sheets = listOf("menu:t3", "edit:t3"), focus = "t3") }
    @Test fun appUpdates() = both {
        shoot("app-updates", config = base.copy(backdrop = Backdrop.Ozean), prepareMore = {
            AppUpdates.all = listOf(AppUpdate("app.videos", "Videos", "1.4", "1.5", "", 0, ""), AppUpdate("app.musik", l("Musik", "Music"), "2.0", "2.1", "", 0, ""))
        })
    }
    @Test fun einstellungen() = both { shoot("einstellungen", config = base.copy(backdrop = Backdrop.Mitternacht), sheets = listOf("settings")) }
    @Test fun weiterschauen() = both { shoot("weiterschauen", shelf = true) }
    @Test fun startReihen() = both { shoot("start-reihen", config = base.copy(backdrop = Backdrop.Nordlicht), rowsShown = true) }
    @Test fun ecken() = both { shoot("ecken", config = base.copy(backdrop = Backdrop.Abendrot, roundTiles = false, roundCovers = false), rowsShown = true) }
    @Test fun gitHub() = both { shoot("github", config = base.copy(backdrop = Backdrop.Mitternacht), sheets = listOf("settings", "github")) }
    @Test fun eingaenge() = both {
        shoot("eingaenge", config = base.copy(backdrop = Backdrop.Glut), sheets = listOf("inputs"), prepareMore = {
            Shot.inputs = listOf(
                HdmiInput("hw1", 1, "HDMI 1", "PlayStation 5", android.media.tv.TvInputManager.INPUT_STATE_CONNECTED),
                HdmiInput("hw2", 2, "HDMI 2", null, android.media.tv.TvInputManager.INPUT_STATE_CONNECTED_STANDBY),
                HdmiInput("hw3", 3, "HDMI 3", if (en) "Blu-ray player" else "Blu-ray-Player", android.media.tv.TvInputManager.INPUT_STATE_DISCONNECTED),
            )
        })
    }

    // Vorschauen für neue Funktionen (ohne Vergleichsbild): ./gradlew :app:recordPaparazziDebug --tests '*Shots.vorschau*'
    // Tageszeit & Wetter: Raster Uhrzeit × Wetter, dazu die Startseite bei Regen
    @Test fun vorschauWetter() {
        extra()
        val times = listOf("06:25" to (6 to 25), "08:30" to (8 to 30), "13:00" to (13 to 0), "17:55" to (17 to 55), "22:00" to (22 to 0))
        val codes = listOf("klar" to 0, "bewölkt" to 3, "Regen" to 63, "Gewitter" to 95, "Schnee" to 73, "Nebel" to 45)
        handler.readme = false
        paparazzi.snapshot("vorschau-wetter-raster") {
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Color.Black)) {
                times.forEach { (label, hm) ->
                    androidx.compose.foundation.layout.Row {
                        codes.forEach { (name, code) ->
                            val now = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hm.first); set(Calendar.MINUTE, hm.second) }
                            androidx.compose.foundation.layout.Box(Modifier.size(160.dp, 90.dp)) {
                                dev.hiarni.gimbo.launcher.ui.SceneBackground(dev.hiarni.gimbo.launcher.ui.SkyWeather.scene(weather(), now, code), animate = false)
                                androidx.compose.foundation.text.BasicText(
                                    "$label · $name",
                                    style = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 9.sp),
                                    modifier = Modifier.padding(4.dp),
                                )
                            }
                        }
                    }
                }
                // Mondphasen, klare Nacht um 22 Uhr
                androidx.compose.foundation.layout.Row {
                    listOf(9, 13, 17, 20, 24, 31).forEach { day ->
                        val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, day, 22, 0) }
                        androidx.compose.foundation.layout.Box(Modifier.size(160.dp, 90.dp)) {
                            dev.hiarni.gimbo.launcher.ui.SceneBackground(dev.hiarni.gimbo.launcher.ui.SkyWeather.scene(weather(), now, 0), animate = false)
                            androidx.compose.foundation.text.BasicText(
                                "Mond $day. 12.",
                                style = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 9.sp),
                                modifier = Modifier.padding(4.dp),
                            )
                        }
                    }
                }
            }
        }
        val rain = weather().copy(code = 63, isDay = true)
        both { shoot("vorschau-wetter-regen", config = base.copy(backdrop = Backdrop.Wetter), weather = rain, readme = false) }
        shoot("vorschau-wetter-sonne", config = base.copy(backdrop = Backdrop.Wetter), weather = weather().copy(code = 0), readme = false)
    }

    @Test fun vorschauEcken() = extraBoth {
        for (tiles in listOf(true, false)) for (covers in listOf(true, false)) {
            val n = "kacheln-${if (tiles) "rund" else "eckig"}-cover-${if (covers) "rund" else "eckig"}"
            shoot("vorschau-ecken-$n", config = base.copy(backdrop = Backdrop.Nordlicht, roundTiles = tiles, roundCovers = covers), rowsShown = true, readme = false)
        }
    }
    @Test fun vorschauUmbenennen() = extraBoth {
        shoot("vorschau-umbenennen", sheets = listOf("apps"), readme = false, prepareMore = {
            Shot.apps = Shot.apps!!.map { if (it.packageName == "app.musik") it.copy(label = l("Meine Musik", "My music")) else it }
            Shot.appMenu = "app.musik"
        })
    }
    @Test fun vorschauRuhemodusHintergrund() = extraBoth {
        shoot("vorschau-ruhemodus-hintergrund", config = base.copy(ambientBackground = AmbientBackground.Hintergrund, backdrop = Backdrop.Nordlicht), readme = false, prepareMore = { Shot.ambient = true })
    }
    @Test fun vorschauAnschluss() = extraBoth {
        shoot("vorschau-anschluss", config = base.copy(hdmiShowPort = false), sheets = listOf("inputsettings"), readme = false, prepareMore = {
            Shot.inputs = listOf(
                HdmiInput("hw1", 1, "HDMI 1", "PlayStation 5", android.media.tv.TvInputManager.INPUT_STATE_CONNECTED, showPort = false),
                HdmiInput("hw2", 2, "HDMI 2", l("Wohnzimmer-Receiver", "Living room receiver"), android.media.tv.TvInputManager.INPUT_STATE_CONNECTED_STANDBY, deviceName = null, showPort = false),
                HdmiInput("hw3", 3, "HDMI 3", null, android.media.tv.TvInputManager.INPUT_STATE_DISCONNECTED, showPort = false),
            )
        })
    }
    private fun mirror(b: Bitmap): Bitmap {
        val m = android.graphics.Matrix().apply { preScale(-1f, 1f) }
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
    }

    private fun appBanner(name: String, color: Long): Bitmap {
        val w = 480
        val h = 270
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val top = color.toInt()
        val bottom = (0xFF shl 24) or (((top shr 16) and 0xFF) * 45 / 100 shl 16) or (((top shr 8) and 0xFF) * 45 / 100 shl 8) or ((top and 0xFF) * 45 / 100)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), top, bottom, Shader.TileMode.CLAMP) })
        val ic = icon(name, color)
        c.drawBitmap(ic, null, RectF(w / 2f - 70f, h / 2f - 70f, w / 2f + 70f, h / 2f + 70f), Paint(Paint.FILTER_BITMAP_FLAG))
        return bmp
    }

    private fun icon(label: String, color: Long): Bitmap {
        val s = 192
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val col = color.toInt()
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, s.toFloat(), s.toFloat(), lighten(col, 0.25f), col, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(RectF(0f, 0f, s.toFloat(), s.toFloat()), 44f, 44f, bg)
        val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFFFFFFFF.toInt(); style = Paint.Style.FILL }
        val stroke = Paint(fg).apply { style = Paint.Style.STROKE; strokeWidth = 12f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        val m = s / 2f
        when (label) {
            "Videos" -> c.drawPath(Path().apply { moveTo(m - 26, m - 36); lineTo(m + 40, m); lineTo(m - 26, m + 36); close() }, fg)
            "Musik" -> {
                c.drawCircle(m - 22, m + 30, 18f, fg)
                c.drawCircle(m + 34, m + 18, 18f, fg)
                c.drawLine(m - 6, m + 30, m - 6, m - 40, stroke)
                c.drawLine(m + 50, m + 18, m + 50, m - 52, stroke)
                c.drawLine(m - 6, m - 40, m + 50, m - 52, stroke)
            }
            "Fotos" -> {
                c.drawRoundRect(RectF(m - 54, m - 40, m + 54, m + 40), 14f, 14f, stroke)
                c.drawPath(Path().apply { moveTo(m - 44, m + 30); lineTo(m - 10, m - 6); lineTo(m + 12, m + 14); lineTo(m + 26, m + 2); lineTo(m + 44, m + 30); close() }, fg)
                c.drawCircle(m + 26, m - 18, 9f, fg)
            }
            "Mediathek" -> {
                c.drawRoundRect(RectF(m - 54, m - 36, m + 54, m + 36), 12f, 12f, stroke)
                c.drawLine(m - 30, m + 52, m + 30, m + 52, stroke)
                c.drawPath(Path().apply { moveTo(m - 12, m - 18); lineTo(m + 20, m); lineTo(m - 12, m + 18); close() }, fg)
            }
            "Browser" -> {
                c.drawCircle(m, m, 50f, stroke)
                c.drawOval(RectF(m - 22, m - 50, m + 22, m + 50), stroke)
                c.drawLine(m - 50, m, m + 50, m, stroke)
            }
            "Dateien" -> c.drawPath(Path().apply { moveTo(m - 54, m - 36); lineTo(m - 14, m - 36); lineTo(m - 2, m - 22); lineTo(m + 54, m - 22); lineTo(m + 54, m + 40); lineTo(m - 54, m + 40); close() }, fg)
            "Kalender" -> {
                c.drawRoundRect(RectF(m - 48, m - 40, m + 48, m + 48), 12f, 12f, stroke)
                c.drawLine(m - 48, m - 12, m + 48, m - 12, stroke)
                c.drawLine(m - 22, m - 56, m - 22, m - 30, stroke)
                c.drawLine(m + 22, m - 56, m + 22, m - 30, stroke)
            }
            "Nachrichten" -> {
                c.drawRoundRect(RectF(m - 50, m - 46, m + 50, m + 46), 10f, 10f, stroke)
                listOf(-20f, 2f, 24f).forEach { y -> c.drawLine(m - 28, m + y, m + 28, m + y, stroke) }
            }
            "Podcasts" -> {
                c.drawCircle(m, m - 14, 14f, fg)
                c.drawArc(RectF(m - 46, m - 60, m + 46, m + 32), 150f, 240f, false, stroke)
                c.drawLine(m, m + 8, m, m + 50, stroke)
            }
            "Radio" -> {
                c.drawRoundRect(RectF(m - 56, m - 22, m + 56, m + 48), 12f, 12f, stroke)
                c.drawCircle(m + 22, m + 13, 16f, fg)
                c.drawLine(m - 40, m - 22, m + 30, m - 54, stroke)
            }
            "Sport" -> {
                c.drawCircle(m, m, 50f, stroke)
                c.drawPath(Path().apply { moveTo(m, m - 22); lineTo(m + 21, m - 7); lineTo(m + 13, m + 18); lineTo(m - 13, m + 18); lineTo(m - 21, m - 7); close() }, fg)
            }
            else -> {
                c.drawCircle(m - 10, m + 6, 30f, fg)
                c.drawCircle(m + 22, m - 6, 24f, fg)
                c.drawRoundRect(RectF(m - 48, m + 6, m + 52, m + 36), 15f, 15f, fg)
            }
        }
        return bmp
    }

    private fun lighten(c: Int, f: Float): Int {
        val r = (c shr 16 and 0xFF); val g = (c shr 8 and 0xFF); val b = (c and 0xFF)
        fun l(x: Int) = (x + (255 - x) * f).toInt()
        return (0xFF shl 24) or (l(r) shl 16) or (l(g) shl 8) or l(b)
    }

    // Beispiel-Logo (Schriftzug auf Transparenz) für den Ruhemodus
    private fun titleLogo(text: String): Bitmap {
        val w = 640
        val h = 170
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF4EFE6.toInt()
            textSize = 74f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
            letterSpacing = 0.12f
            textAlign = Paint.Align.CENTER
            setShadowLayer(10f, 0f, 3f, 0x99000000.toInt())
        }
        while (p.measureText(text) > w - 30) p.textSize -= 2f
        c.drawText(text, w / 2f, 96f, p)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7FD3E0.toInt(); strokeWidth = 3f }
        c.drawLine(w * 0.3f, 124f, w * 0.7f, 124f, line)
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7FD3E0.toInt()
            textSize = 22f
            letterSpacing = 0.5f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(l("SERIE", "SERIES"), w / 2f, 156f, sub)
        return bmp
    }

    // Beispielbilder für Medien: eigene, gemalt wirkende Landschaften (Dunstschichten, Lichthof, Korn). Mit title als Plakat.
    private fun art(kind: String, w: Int, h: Int, title: String? = null, sub: String? = null): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rnd = java.util.Random(kind.hashCode().toLong())
        fun x(f: Float) = w * f
        fun y(f: Float) = h * f
        val m = minOf(w, h).toFloat()
        // Himmel oben, Mitte, Horizont
        val (sky, horizon) = when (kind) {
            "bay" -> intArrayOf(0xFF283A78.toInt(), 0xFFB86A8C.toInt(), 0xFFFFB27A.toInt()) to 0.66f
            "peaks" -> intArrayOf(0xFF3F6FAE.toInt(), 0xFF9DB8D8.toInt(), 0xFFE6EEF6.toInt()) to 0.5f
            "city" -> intArrayOf(0xFF100C28.toInt(), 0xFF3A1E52.toInt(), 0xFFB8566A.toInt()) to 0.8f
            "aurora" -> intArrayOf(0xFF040A18.toInt(), 0xFF0A1C30.toInt(), 0xFF12384A.toInt()) to 0.75f
            else -> intArrayOf(0xFF1C0A26.toInt(), 0xFF6A1E3C.toInt(), 0xFFE0704A.toInt()) to 0.72f
        }
        c.drawRect(0f, 0f, x(1f), y(1f), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, y(horizon), sky, floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        })
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun glow(cx: Float, cy: Float, r: Float, color: Int, disc: Int?) {
            p.shader = android.graphics.RadialGradient(cx, cy, r * 4f, intArrayOf(color, color and 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r * 4f, p)
            p.shader = null
            if (disc != null) { p.color = disc; c.drawCircle(cx, cy, r, p) }
        }
        fun stars(n: Int, maxY: Float) = repeat(n) {
            p.color = (((90 + rnd.nextInt(150)) shl 24) or 0xFFFFFF)
            c.drawCircle(x(rnd.nextFloat()), y(rnd.nextFloat() * maxY), m * (0.002f + rnd.nextFloat() * 0.003f), p)
        }
        // Hügelkette aus überlagerten Sinuswellen, unten zu
        fun ridge(base: Float, amp: Float, rough: Float, color: Int) {
            val ph = FloatArray(5) { rnd.nextFloat() * 6f }
            val path = Path().apply {
                moveTo(0f, y(1f))
                var i = 0
                while (i <= w) {
                    var v = base
                    for (k in 1..5) v += amp / k * kotlin.math.sin(i / w.toFloat() * Math.PI.toFloat() * k * rough + ph[k - 1])
                    lineTo(i.toFloat(), y(v))
                    i += 4
                }
                lineTo(x(1f), y(1f)); close()
            }
            p.color = color
            c.drawPath(path, p)
        }
        when (kind) {
            "bay" -> {
                glow(x(0.62f), y(0.56f), m * 0.1f, 0x99FFD9A8.toInt(), 0xFFFFEBC8.toInt())
                ridge(0.6f, 0.05f, 2f, 0xFF9A607E.toInt())
                ridge(0.66f, 0.04f, 3f, 0xFF5E3E6E.toInt())
                p.shader = LinearGradient(0f, y(0.7f), 0f, y(1f), 0xFF3A3466.toInt(), 0xFF17163A.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(0f, y(0.7f), x(1f), y(1f), p); p.shader = null
                for (i in 0 until 26) {
                    val yy = y(0.72f) + i * h * 0.011f
                    val ww = x(0.11f) * (1f - i / 30f) * (0.6f + rnd.nextFloat() * 0.6f)
                    p.color = (((150 * (1f - i / 26f)).toInt() shl 24) or 0xFFC890)
                    c.drawRect(x(0.62f) - ww, yy, x(0.62f) + ww, yy + h * 0.004f, p)
                }
                p.color = 0xFF1C1736.toInt()
                c.drawPath(Path().apply { moveTo(0f, y(0.74f)); lineTo(x(0.12f), y(0.68f)); lineTo(x(0.26f), y(0.7f)); lineTo(x(0.3f), y(0.76f)); lineTo(0f, y(0.78f)); close() }, p)
            }
            "peaks" -> {
                glow(x(0.78f), y(0.18f), m * 0.06f, 0x66FFF6E0, 0xCCFFFAEE.toInt())
                listOf(0.38f to 0xFFB4C6DC, 0.5f to 0xFF8CA4C4, 0.62f to 0xFF5E7AA2, 0.76f to 0xFF34496E, 0.88f to 0xFF1C2844).forEachIndexed { i, (base, col) ->
                    ridge(base, if (i < 3) 0.12f else 0.07f, 1.6f + i * 0.7f, col.toInt())
                }
            }
            "city" -> {
                stars(50, 0.5f)
                glow(x(0.24f), y(0.2f), m * 0.07f, 0x55D8E0FF, 0xFFEEF0FF.toInt())
                p.shader = android.graphics.RadialGradient(x(0.6f), y(0.82f), x(0.6f), intArrayOf(0x88FF9A6A.toInt(), 0x00FF9A6A), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, y(0.4f), x(1f), y(1f), p); p.shader = null
                var bx = -x(0.02f)
                while (bx < w) {
                    val bw = x(0.05f + rnd.nextFloat() * 0.06f)
                    val top = y(0.42f + rnd.nextFloat() * 0.34f)
                    p.color = 0xFF150E24.toInt(); c.drawRect(bx, top, bx + bw, y(1f), p)
                    var wy = top + y(0.02f)
                    while (wy < y(0.95f)) {
                        var wx = bx + x(0.008f)
                        while (wx < bx + bw - x(0.012f)) {
                            if (rnd.nextFloat() < 0.32f) { p.color = (((140 + rnd.nextInt(100)) shl 24) or 0xFFD28C); c.drawRect(wx, wy, wx + x(0.008f), wy + y(0.012f), p) }
                            wx += x(0.016f)
                        }
                        wy += y(0.028f)
                    }
                    bx += bw + x(0.004f)
                }
            }
            "aurora" -> {
                stars(90, 0.7f)
                listOf(Triple(0.28f, 0xAA3CE6A0.toInt(), 0.22f), Triple(0.36f, 0x8830C8D0.toInt(), 0.16f), Triple(0.22f, 0x66A070F0, 0.12f)).forEach { (base, col, thick) ->
                    val ph = rnd.nextFloat() * 6f
                    val top = Path(); val pts = ArrayList<Pair<Float, Float>>()
                    var i = 0
                    while (i <= w) { pts += i.toFloat() to y(base + 0.08f * kotlin.math.sin(i / w.toFloat() * 5f + ph)); i += 6 }
                    top.moveTo(pts[0].first, pts[0].second); pts.forEach { (px, py) -> top.lineTo(px, py) }
                    pts.asReversed().forEach { (px, py) -> top.lineTo(px, py + y(thick)) }
                    top.close()
                    p.shader = LinearGradient(0f, y(base - 0.08f), 0f, y(base + thick + 0.08f), intArrayOf(col and 0x00FFFFFF, col, col and 0x00FFFFFF), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
                    c.drawPath(top, p); p.shader = null
                }
                ridge(0.74f, 0.06f, 2.5f, 0xFF0A1A26.toInt())
                ridge(0.84f, 0.04f, 4f, 0xFF050D16.toInt())
            }
            else -> {
                glow(x(0.3f), y(0.62f), m * 0.08f, 0x77FFB070, 0xFFFFD2A0.toInt())
                p.shader = LinearGradient(0f, y(0.72f), 0f, y(1f), 0xFF4A2038.toInt(), 0xFF140816.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(0f, y(0.72f), x(1f), y(1f), p); p.shader = null
                p.color = 0xFF12060E.toInt()
                c.drawPath(Path().apply { moveTo(x(0.55f), y(1f)); lineTo(x(0.6f), y(0.7f)); lineTo(x(0.78f), y(0.64f)); lineTo(x(1f), y(0.66f)); lineTo(x(1f), y(1f)); close() }, p)
                // Leuchtturm mit Lichtkegel
                val tx = x(0.72f)
                c.drawPath(Path().apply { moveTo(tx - x(0.03f), y(0.65f)); lineTo(tx - x(0.018f), y(0.3f)); lineTo(tx + x(0.018f), y(0.3f)); lineTo(tx + x(0.03f), y(0.65f)); close() }, p)
                p.shader = LinearGradient(tx, 0f, x(0.05f), 0f, 0x99FFE6B4.toInt(), 0x00FFE6B4, Shader.TileMode.CLAMP)
                c.drawPath(Path().apply { moveTo(tx, y(0.3f)); lineTo(x(0.02f), y(0.16f)); lineTo(x(0.02f), y(0.36f)); close() }, p); p.shader = null
                glow(tx, y(0.3f), m * 0.02f, 0xCCFFE6B4.toInt(), 0xFFFFF4DC.toInt())
            }
        }
        // Filmkorn
        repeat(w * h / 30) {
            p.color = if (rnd.nextBoolean()) 0x0CFFFFFF else 0x10000000
            val gx = x(rnd.nextFloat()); val gy = y(rnd.nextFloat())
            c.drawRect(gx, gy, gx + 1.5f, gy + 1.5f, p)
        }
        if (title != null) {
            p.shader = LinearGradient(0f, y(0.5f), 0f, y(1f), 0x00000000, 0xDD000000.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, y(0.5f), x(1f), y(1f), p); p.shader = null
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF8F2E6.toInt(); textSize = w * 0.14f; textAlign = Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
                setShadowLayer(6f, 0f, 2f, 0x88000000.toInt())
            }
            while (tp.measureText(title) > w * 0.9f) tp.textSize -= 1f
            c.drawText(title, x(0.5f), y(0.86f), tp)
            if (sub != null) c.drawText(sub, x(0.5f), y(0.93f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCE8DED2.toInt(); textSize = w * 0.045f; letterSpacing = 0.2f; textAlign = Paint.Align.CENTER
            })
        }
        return bmp
    }
}
