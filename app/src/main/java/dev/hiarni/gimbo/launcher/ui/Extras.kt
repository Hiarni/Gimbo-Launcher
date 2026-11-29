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
@Composable
internal fun AmbientLayer(
    config: dev.hiarni.gimbo.launcher.LauncherConfig,
    weather: Weather?,
    accent: Color,
    alpha: Float,
    rows: List<dev.hiarni.gimbo.launcher.MediaRow> = emptyList(),
) {
    val x = remember { Animatable(0f) }
    val y = remember { Animatable(0f) }
    LaunchedEffect(config.ambientWander) {
        if (!config.ambientWander) {
            x.snapTo(0f)
            y.snapTo(0f)
            return@LaunchedEffect
        }
        val rnd = Random(System.currentTimeMillis())
        while (true) {
            delay(60_000)
            launch { x.animateTo(rnd.nextInt(-320, 320).toFloat(), tween(8_000, easing = FastOutSlowInEasing)) }
            y.animateTo(rnd.nextInt(-170, 170).toFloat(), tween(8_000, easing = FastOutSlowInEasing))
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
    val brightness = (if (night) minOf(config.ambientBrightness, 35) else config.ambientBrightness) / 100f
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        when (config.ambientBackground) {
            dev.hiarni.gimbo.launcher.AmbientBackground.Schwarz -> Unit
            dev.hiarni.gimbo.launcher.AmbientBackground.Hintergrund -> Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = 0.55f * brightness }) {
                BackdropLayer(config, null, weather)
            }
            dev.hiarni.gimbo.launcher.AmbientBackground.Medien -> AmbientSlides(rows, brightness)
        }
        Box(
            Modifier.graphicsLayer {
                translationX = x.value.dp.toPx()
                translationY = y.value.dp.toPx()
                this.alpha = 0.9f * brightness + 0.1f
            },
        ) {
            androidx.compose.runtime.CompositionLocalProvider(LocalPanels provides config.panelStyle) {
            androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ClockFace(config.clockStyle, accent, weather)
                if (weather != null && config.ambientWeather) {
                    Spacer(Modifier.height(16.dp))
                    WeatherMini(weather, config.colorIcons)
                }
            }
            }
        }
    }
}

// Diashow aus den Weiterschauen-Titeln: alle 20 s ein neues Bild, weich überblendet, Titel klein unten links
@Composable
private fun AmbientSlides(rows: List<dev.hiarni.gimbo.launcher.MediaRow>, brightness: Float) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val items = remember(rows) {
        rows.filter { it.source != dev.hiarni.gimbo.launcher.Source.Recent }
            .flatMap { it.items }
            .filter { (it.backdropUrl ?: it.thumbUrl) != null }
            .distinctBy { it.backdropUrl ?: it.thumbUrl }
    }
    if (items.isEmpty()) return
    var index by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(items) {
        while (true) {
            delay(20_000)
            index = (index + 1) % items.size
        }
    }
    val item = items[index % items.size]
    val first = (item.backdropUrl ?: item.thumbUrl)?.let(dev.hiarni.gimbo.launcher.MediaImages::peek)?.asImageBitmap()
    val image by produceState(first, item) {
        val url = item.backdropUrl ?: item.thumbUrl ?: return@produceState
        value = (dev.hiarni.gimbo.launcher.MediaImages.peek(url) ?: dev.hiarni.gimbo.launcher.MediaImages.image(context, url))?.asImageBitmap()
    }
    androidx.compose.animation.Crossfade(targetState = image, animationSpec = tween(2_000), label = "ambientSlide") { img ->
        if (img != null) {
            Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = 0.6f * brightness }) {
                androidx.compose.foundation.Image(
                    img, contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier.fillMaxSize().background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.75f))),
                    ),
                )
            }
        }
    }
    androidx.compose.foundation.text.BasicText(
        item.title,
        style = androidx.compose.ui.text.TextStyle(color = Color.White.copy(alpha = 0.55f * brightness + 0.15f), fontSize = 22.sp),
        modifier = Modifier.fillMaxSize().padding(start = 56.dp, top = 0.dp, end = 56.dp, bottom = 40.dp).wrapContentSize(Alignment.BottomStart),
    )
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
internal fun AppsButton(enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(180), label = "apps")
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
        val tint = lerp(Palette.TextDim, Palette.Base, p)
        Canvas(Modifier.size(18.dp)) {
            val r = size.width * 0.1f
            for (i in 0..2) for (j in 0..2) {
                drawCircle(tint, radius = r, center = Offset(size.width * (0.15f + 0.35f * i), size.height * (0.15f + 0.35f * j)))
            }
        }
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
