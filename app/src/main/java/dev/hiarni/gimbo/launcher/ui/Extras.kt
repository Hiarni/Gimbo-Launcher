package dev.hiarni.gimbo.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import android.graphics.Bitmap
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hiarni.gimbo.launcher.Weather
import dev.hiarni.gimbo.launcher.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.random.Random

// Ruhemodus
// Einbrennschutz: Uhr, Wetter und Bildtitel gleiten als Gruppe ständig langsam über den ganzen Bildschirm (je Achse zwei
// überlagerte Sinusbahnen mit krummen Perioden: nie still, keine feste Runde, Start an zufälliger Stelle), die Diashow
// zoomt und schwenkt sanft. Die Zeit läuft gedrosselt (~20 Bilder/s) und wird nur im graphicsLayer gelesen, also ohne
// Neuaufbau der Oberfläche.
private const val AMBIENT_FRAME_MS = 50L
private const val TAU = 6.2831855f

private fun drift(t: Float, p1: Float, p2: Float, a: Float, b: Float): Float =
    0.62f * kotlin.math.sin(t * TAU / p1 + a) + 0.38f * kotlin.math.sin(t * TAU / p2 + b)

@Composable
internal fun AmbientLayer(
    config: dev.hiarni.gimbo.launcher.LauncherConfig,
    weather: Weather?,
    accent: Color,
    alpha: () -> Float,
    rows: List<dev.hiarni.gimbo.launcher.MediaRow> = emptyList(),
) {
    val wander = config.ambientWander
    val time = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    // Screenshot-Test (feste Uhrzeit): kein Zufall und keine laufende Zeit, sonst zoomt jede Aufnahme anders
    val phase = remember { FloatArray(6) { if (Shot.now != null) 0f else Random.nextFloat() * TAU } }
    val window = androidx.compose.ui.platform.LocalWindowInfo.current
    LaunchedEffect(wander) {
        time.longValue = 0L
        if (!wander || Shot.now != null) return@LaunchedEffect
        var last = android.os.SystemClock.uptimeMillis()
        var t = 0L
        while (true) {
            if (!window.isWindowFocused) {
                delay(500)
                last = android.os.SystemClock.uptimeMillis()
                continue
            }
            androidx.compose.runtime.withFrameMillis { }
            val now = android.os.SystemClock.uptimeMillis()
            t += (now - last).coerceAtMost(500L)
            last = now
            time.longValue = t
            delay(AMBIENT_FRAME_MS)
        }
    }
    // Helligkeit, nachts auf Wunsch gedimmt (Stunde jede Minute neu)
    val hour by produceState(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
        while (true) {
            delay(60_000)
            value = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        }
    }
    val night = config.ambientNightDim && (hour >= 22 || hour < 6)
    @Suppress("NAME_SHADOWING")
    val weather = remember(weather, hour) { weather?.takeIf { System.currentTimeMillis() - it.fetchedAt < 6 * 3_600_000L } }
    val brightness = (if (night) minOf(config.ambientBrightness, 35) else config.ambientBrightness) / 100f
    // Diashow aus den Weiterschauen-Titeln (alle 20 s) oder aus eigenen Fotos (einstellbar), Fotos alle 2 h neu gemischt
    val photosOn = config.ambientBackground == dev.hiarni.gimbo.launcher.AmbientBackground.Fotos
    val ambientContext = androidx.compose.ui.platform.LocalContext.current
    val photos by androidx.compose.runtime.produceState(emptyList<dev.hiarni.gimbo.launcher.MediaItem>(), photosOn, config.ambientPhotoSource) {
        if (!photosOn) {
            value = emptyList()
            return@produceState
        }
        while (true) {
            value = dev.hiarni.gimbo.launcher.AmbientPhotos.load(ambientContext, config.ambientPhotoSource)
            delay(if (value.isEmpty()) 5 * 60_000L else 2 * 3_600_000L)
        }
    }
    // Ohne Fotos (keine Fotobibliothek, kein Zugriff) die Weiterschauen-Bilder zeigen statt eines schwarzen Bildschirms
    val mediaSlides = remember(rows, config.ambientBackground, photosOn && photos.isEmpty()) {
        if (config.ambientBackground != dev.hiarni.gimbo.launcher.AmbientBackground.Medien && !(photosOn && photos.isEmpty())) emptyList()
        else rows.filter { it.source != dev.hiarni.gimbo.launcher.Source.Recent }
            .flatMap { it.items }
            .filter { (it.backdropUrl ?: it.thumbUrl) != null }
            .distinctBy { it.backdropUrl ?: it.thumbUrl }
    }
    val slides = if (photosOn && photos.isNotEmpty()) photos else mediaSlides
    val slideMs = if (photosOn) config.ambientPhotoSeconds * 1000L else 20_000L
    var index by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(slides, slideMs) {
        while (slides.isNotEmpty()) {
            delay(slideMs)
            index = (index + 1) % slides.size
        }
    }
    val slide = slides.getOrNull(index % slides.size.coerceAtLeast(1))
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha() }
            .background(Color.Black),
    ) {
        val areaW = constraints.maxWidth.toFloat()
        val areaH = constraints.maxHeight.toFloat()
        var group by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
        val marginPx = with(androidx.compose.ui.platform.LocalDensity.current) { 36.dp.toPx() }
        val reachX = remember { Animatable(-1f) }
        val reachY = remember { Animatable(-1f) }
        LaunchedEffect(group, areaW, areaH) {
            if (group == androidx.compose.ui.unit.IntSize.Zero) return@LaunchedEffect
            val rx = ((areaW - group.width) / 2f - marginPx).coerceAtLeast(0f)
            val ry = ((areaH - group.height) / 2f - marginPx).coerceAtLeast(0f)
            if (reachX.value < 0f) {
                reachX.snapTo(rx)
                reachY.snapTo(ry)
            } else {
                launch { reachX.animateTo(rx, tween(4_000)) }
                reachY.animateTo(ry, tween(4_000))
            }
        }
        when (config.ambientBackground) {
            dev.hiarni.gimbo.launcher.AmbientBackground.Schwarz -> Unit
            dev.hiarni.gimbo.launcher.AmbientBackground.Hintergrund -> Box(Modifier.fillMaxSize().graphicsLayer {
                this.alpha = 0.55f * brightness
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                if (wander) {
                    // Wie bei der Diashow: auch ein eigenes Foto steht sonst stundenlang still (Einbrennen bei OLED)
                    val t = time.value / 1000f
                    val s = 1.1f + 0.04f * kotlin.math.sin(t * TAU / 89f + phase[4])
                    scaleX = s
                    scaleY = s
                    translationX = size.width * 0.025f * kotlin.math.sin(t * TAU / 113f + phase[5])
                    translationY = size.height * 0.02f * kotlin.math.sin(t * TAU / 101f + phase[4])
                }
            }) {
                BackdropLayer(config, null, weather, flashes = false)
            }
            dev.hiarni.gimbo.launcher.AmbientBackground.Medien -> if (slide != null) AmbientSlide(slide, brightness, wander, time, phase)
            // Eigene Fotos heller und schärfer als die Filmbilder (die sind nur Kulisse für Uhr und Logo)
            dev.hiarni.gimbo.launcher.AmbientBackground.Fotos -> if (slide != null) {
                if (photos.isNotEmpty()) AmbientSlide(slide, brightness, wander, time, phase, light = 0.85f, maxWidth = 1600)
                else AmbientSlide(slide, brightness, wander, time, phase)
            }
        }
        androidx.compose.foundation.layout.Column(
            Modifier
                .align(Alignment.Center)
                .onSizeChanged { group = it }
                .graphicsLayer {
                    if (wander && reachX.value >= 0f) {
                        val t = time.longValue / 1000f
                        translationX = reachX.value * drift(t, 197f, 283f, phase[0], phase[1])
                        translationY = reachY.value * drift(t, 139f, 229f, phase[2], phase[3])
                    }
                    this.alpha = 0.9f * brightness + 0.1f
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            androidx.compose.runtime.CompositionLocalProvider(LocalPanels provides config.panelStyle) {
                ClockFace(config.clockStyle, accent, weather)
                if (weather != null && config.ambientWeather) {
                    Spacer(Modifier.height(16.dp))
                    WeatherMini(weather, config.colorIcons)
                }
                if (slide != null && (!photosOn || photos.isEmpty() || (config.ambientPhotoCaption && slide.title.isNotBlank()))) {
                    Spacer(Modifier.height(18.dp))
                    AmbientTitle(slide)
                }
            }
        }
    }
}

// Titel unter Uhr und Wetter: das Logo des Films bzw. der Serie, wenn der Server eins hat, sonst der Name als Text.
// Wechsel weich überblendet wie die Bilder; ändert sich dabei die Höhe, führt die Gruppe ihren Spielraum weich nach.
@Composable
private fun AmbientTitle(item: dev.hiarni.gimbo.launcher.MediaItem) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val logo by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        item.logoUrl?.let(dev.hiarni.gimbo.launcher.MediaImages::peek)?.asImageBitmap(), item.logoUrl,
    ) {
        val url = item.logoUrl
        value = url?.let(dev.hiarni.gimbo.launcher.MediaImages::peek)?.asImageBitmap()
        if (url != null) value = dev.hiarni.gimbo.launcher.MediaImages.image(context, url, maxWidth = 600)?.asImageBitmap()
    }
    androidx.compose.animation.Crossfade(
        targetState = item.title to logo, animationSpec = tween(2_000), label = "ambientTitle",
        modifier = Modifier.widthIn(max = 420.dp),
    ) { (title, img) ->
        Box(Modifier.height(if (img != null) 84.dp else 30.dp), contentAlignment = Alignment.Center) {
            if (img != null) {
                androidx.compose.foundation.Image(
                    img, contentDescription = title,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.height(84.dp).widthIn(max = 420.dp).graphicsLayer { alpha = 0.92f },
                )
            } else {
                BasicText(
                    title,
                    style = TextStyle(fontFamily = Inter, fontSize = 18.sp, color = Color.White.copy(alpha = 0.6f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// Ein Bild der Diashow, weich überblendet; mit Einbrennschutz langsamer Zoom und Schwenk (Ken Burns), so wandern auch
// die Bildkanten und hellen Flächen
@Composable
private fun AmbientSlide(
    item: dev.hiarni.gimbo.launcher.MediaItem,
    brightness: Float,
    wander: Boolean,
    time: androidx.compose.runtime.State<Long>,
    phase: FloatArray,
    light: Float = 0.6f,
    maxWidth: Int = 960,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val first = (item.backdropUrl ?: item.thumbUrl)?.let(dev.hiarni.gimbo.launcher.MediaImages::peek)?.asImageBitmap()
    val image by produceState(first, item) {
        // Neues Dia: sofort das passende (oder gar kein) Bild, nie das des vorigen Titels unter neuem Logo
        value = first
        val url = item.backdropUrl ?: item.thumbUrl ?: return@produceState
        // erst sofort das vorhandene (evtl. kleine Karten-)Bild, dann in voller Breite
        dev.hiarni.gimbo.launcher.MediaImages.image(context, url, maxWidth = maxWidth)?.let { value = it.asImageBitmap() }
    }
    Box(Modifier.fillMaxSize().graphicsLayer {
        this.alpha = light * brightness
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
    }) {
        androidx.compose.animation.Crossfade(
            targetState = image, animationSpec = tween(2_000), label = "ambientSlide",
            modifier = Modifier.fillMaxSize().graphicsLayer {
                if (wander) {
                    val t = time.value / 1000f
                    // Mindestzoom 1,06 deckt den größten Schwenk (2,5 %) ab, es blitzt nie Schwarz am Rand
                    val s = 1.1f + 0.04f * kotlin.math.sin(t * TAU / 89f + phase[4])
                    scaleX = s
                    scaleY = s
                    translationX = size.width * 0.025f * kotlin.math.sin(t * TAU / 113f + phase[5])
                    translationY = size.height * 0.02f * kotlin.math.sin(t * TAU / 101f + phase[4])
                }
            },
        ) { img ->
            if (img != null) {
                androidx.compose.foundation.Image(
                    img, contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.3f), Color.Transparent, Color.Black.copy(alpha = 0.45f))),
            ),
        )
    }
}

// Tageszeit-Hintergrund
// Kleine Bedienelemente
@Composable
internal fun OfflineBadge() {
    Row(
        Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            val c = Palette.TextDim
            val center = Offset(size.width / 2f, size.height * 0.85f)
            for (r in listOf(0.85f, 0.58f, 0.31f)) {
                val rad = size.width * r
                drawArc(
                    color = c,
                    startAngle = 225f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(center.x - rad, center.y - rad),
                    size = Size(rad * 2, rad * 2),
                    style = stroke,
                )
            }
            drawLine(
                c,
                Offset(size.width * 0.12f, size.height * 0.08f),
                Offset(size.width * 0.88f, size.height * 0.92f),
                stroke.width,
                StrokeCap.Round,
            )
        }
        Spacer(Modifier.width(8.dp))
        BasicText(
            tr("Offline", "Offline"),
            style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = Palette.TextDim),
        )
    }
}

@Composable
internal fun AppsButton(enabled: Boolean, onClick: () -> Unit) = RoundIconButton(enabled, onClick) { tint ->
    Canvas(Modifier.size(18.dp)) {
        val r = size.width * 0.1f
        for (i in 0..2) for (j in 0..2) {
            drawCircle(tint, radius = r, center = Offset(size.width * (0.15f + 0.35f * i), size.height * (0.15f + 0.35f * j)))
        }
    }
}

// Runder Knopf oben rechts (Alle Apps, HDMI, Einstellungen): gleiche Hülle und Fokus-Animation, das Symbol bekommt die Farbe
@Composable
internal fun RoundIconButton(enabled: Boolean, onClick: () -> Unit, icon: @Composable (tint: Color) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(180), label = "round")
    Box(
        Modifier
            .size(44.dp)
            .graphicsLayer {
                val s = 1f + 0.1f * p
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(lerp(Color.White.copy(alpha = 0.06f), Color.White, p))
            .onFocusChanged { focused = it.isFocused }
            .tvClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon(lerp(Palette.TextDim, Palette.Base, p))
    }
}

@Composable
internal fun UpdateButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(180), label = "update")
    val purple = Color(0xFF8E4FD6)
    val blue = Color(0xFF3D6FE8)
    Row(
        Modifier
            .drawWithCache {
                // weiches Leuchten in Knopfform: einmal weichgezeichnet (Software-Canvas kann Blur auch auf Fire OS)
                val r = 26.dp.toPx()
                val w = size.width
                val h = size.height
                val bmp = Bitmap.createBitmap((w + 2 * r).toInt().coerceAtLeast(1), (h + 2 * r).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.DITHER_FLAG).apply {
                    shader = android.graphics.LinearGradient(r, 0f, r + w, 0f, purple.toArgb(), blue.toArgb(), android.graphics.Shader.TileMode.CLAMP)
                    maskFilter = android.graphics.BlurMaskFilter(r * 0.5f, android.graphics.BlurMaskFilter.Blur.NORMAL)
                }
                android.graphics.Canvas(bmp).drawRoundRect(android.graphics.RectF(r + 4f, r + 6f, r + w - 4f, r + h), h / 2, h / 2, paint)
                val glow = bmp.asImageBitmap()
                onDrawBehind { drawImage(glow, topLeft = Offset(-r, -r), alpha = 0.55f + 0.35f * p) }
            }
            .graphicsLayer {
                val s = 1f + 0.08f * p
                scaleX = s
                scaleY = s
            }
            .height(52.dp)
            .clip(CircleShape)
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(purple, blue)))
            .border(3.dp, Color.White.copy(alpha = 0.95f * p), CircleShape)
            .onFocusChanged { focused = it.isFocused }
            .tvClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val w = size.width
            val stroke = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.5f, w * 0.12f); lineTo(w * 0.5f, w * 0.68f)
                moveTo(w * 0.24f, w * 0.44f); lineTo(w * 0.5f, w * 0.70f); lineTo(w * 0.76f, w * 0.44f)
                moveTo(w * 0.18f, w * 0.90f); lineTo(w * 0.82f, w * 0.90f)
            }
            drawPath(path, Color.White, style = stroke)
        }
        Spacer(Modifier.width(10.dp))
        BasicText(text, style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Color.White))
    }
}
