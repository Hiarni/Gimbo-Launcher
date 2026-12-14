package dev.hiarni.gimbo.launcher.ui

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import dev.hiarni.gimbo.launcher.Backdrop
import dev.hiarni.gimbo.launcher.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

// Hintergründe als kleine Szene: Himmel als Verlauf, vier weiche Farbflächen, die langsam treiben, dazu auf Wunsch
// Sonne/Mond als Leuchten und Sterne. Gerechnet wird klein (240 × 135) und weich hochskaliert; die Sterne zeichnet
// Compose scharf darüber. Alle Szenen haben gleich viele Flächen, damit sich zwei Szenen stufenlos mischen lassen.

internal class Blob(val color: Color, val alpha: Float, val x: Float, val y: Float, val r: Float)

internal class Glow(val color: Color, val alpha: Float, val x: Float, val y: Float, val r: Float)

internal class Scene(
    val top: Color,
    val bottom: Color,
    val blobs: List<Blob>,
    val glow: Glow = Glow(Color.White, 0f, 0.5f, 0.5f, 0.3f),
    val stars: Float = 0f,
    val vignette: Float = 0.42f,
    // Thema über der Szene (siehe Motifs.kt)
    val motif: Motif = Motif.None,
    val motifColor: Color = Color.White,
    val motifAlpha: Float = 1f,
    // Lage des Motivs Sonne (Anteil der Breite/Höhe)
    val sunX: Float = 0.5f,
    val sunY: Float = 0.3f,
    // Mondphase 0..1 (0 = Neumond, 0,5 = Vollmond) für das Motiv Mond
    val phase: Float = 0.5f,
    // Wolkendecke 0..1 und ihre Farbe; Wetterleuchten (Stärke des Aufhellens, 0 = keins)
    val clouds: Float = 0f,
    val cloudColor: Color = Color.White,
    val flash: Float = 0f,
)

private fun c(v: Long) = Color(v)

internal fun mix(a: Scene, b: Scene, t: Float): Scene {
    if (t <= 0f) return a
    if (t >= 1f) return b
    return Scene(
        top = lerp(a.top, b.top, t),
        bottom = lerp(a.bottom, b.bottom, t),
        blobs = a.blobs.zip(b.blobs) { x, y ->
            Blob(lerp(x.color, y.color, t), lerp(x.alpha, y.alpha, t), lerp(x.x, y.x, t), lerp(x.y, y.y, t), lerp(x.r, y.r, t))
        },
        glow = Glow(
            lerp(a.glow.color, b.glow.color, t), lerp(a.glow.alpha, b.glow.alpha, t),
            lerp(a.glow.x, b.glow.x, t), lerp(a.glow.y, b.glow.y, t), lerp(a.glow.r, b.glow.r, t),
        ),
        stars = lerp(a.stars, b.stars, t),
        vignette = lerp(a.vignette, b.vignette, t),
        // Gleiches Motiv: weich mischen; anderes Motiv: altes aus-, neues einblenden
        motif = if (a.motif == b.motif || t >= 0.5f) b.motif else a.motif,
        motifColor = if (a.motif == b.motif) lerp(a.motifColor, b.motifColor, t) else if (t < 0.5f) a.motifColor else b.motifColor,
        motifAlpha = when {
            a.motif == b.motif -> lerp(a.motifAlpha, b.motifAlpha, t)
            t < 0.5f -> a.motifAlpha * (1f - 2f * t)
            else -> b.motifAlpha * (2f * t - 1f)
        },
        sunX = lerp(a.sunX, b.sunX, t),
        sunY = lerp(a.sunY, b.sunY, t),
        phase = b.phase,
        clouds = lerp(a.clouds, b.clouds, t),
        cloudColor = lerp(a.cloudColor, b.cloudColor, t),
        flash = lerp(a.flash, b.flash, t),
    )
}

// --- Feste Szenen ---

internal object Scenes {
    val Nordlicht = Scene(
        c(0xFF03101C), c(0xFF0A2633),
        listOf(
            Blob(c(0xFF19C49A), 0.42f, 0.28f, 0.30f, 0.55f),
            Blob(c(0xFF13A3B5), 0.40f, 0.62f, 0.22f, 0.50f),
            Blob(c(0xFF2E5BD8), 0.34f, 0.85f, 0.70f, 0.50f),
            Blob(c(0xFF6B3FD0), 0.24f, 0.15f, 0.85f, 0.45f),
        ),
        stars = 0.55f,
    )
    val Abendrot = Scene(
        c(0xFF1A1240), c(0xFF5A1F4A),
        listOf(
            Blob(c(0xFFD2458C), 0.45f, 0.25f, 0.85f, 0.55f),
            Blob(c(0xFFE8673C), 0.38f, 0.70f, 0.95f, 0.50f),
            Blob(c(0xFF6B3FD0), 0.40f, 0.80f, 0.25f, 0.50f),
            Blob(c(0xFF2A2F86), 0.40f, 0.15f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFFF9A6A), 0.22f, 0.60f, 1.05f, 0.60f),
    )
    val Glut = Scene(
        c(0xFF14070A), c(0xFF3A0E12),
        listOf(
            Blob(c(0xFFE8672C), 0.42f, 0.30f, 0.90f, 0.55f),
            Blob(c(0xFFB3122E), 0.45f, 0.75f, 0.75f, 0.55f),
            Blob(c(0xFFF0A040), 0.22f, 0.55f, 1.00f, 0.40f),
            Blob(c(0xFF5A1030), 0.40f, 0.20f, 0.20f, 0.50f),
        ),
        glow = Glow(c(0xFFFF7A3A), 0.18f, 0.45f, 1.05f, 0.55f),
    )
    val Wald = Scene(
        c(0xFF05120E), c(0xFF0C2A22),
        listOf(
            Blob(c(0xFF2E9E63), 0.40f, 0.25f, 0.80f, 0.55f),
            Blob(c(0xFF0E5B6B), 0.45f, 0.75f, 0.30f, 0.55f),
            Blob(c(0xFF7BB661), 0.20f, 0.60f, 0.95f, 0.40f),
            Blob(c(0xFF134A3A), 0.40f, 0.15f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFCDE8A0), 0.10f, 0.30f, 0.00f, 0.50f),
    )
    val Ozean = Scene(
        c(0xFF021526), c(0xFF06324F),
        listOf(
            Blob(c(0xFF0FA3C4), 0.42f, 0.30f, 0.75f, 0.55f),
            Blob(c(0xFF1E5FD8), 0.40f, 0.78f, 0.35f, 0.55f),
            Blob(c(0xFF2BD3C0), 0.22f, 0.65f, 0.95f, 0.40f),
            Blob(c(0xFF0A2A6B), 0.45f, 0.15f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFF9FE6FF), 0.10f, 0.50f, -0.05f, 0.55f),
    )
    val Lavendel = Scene(
        c(0xFF140E2C), c(0xFF2E2050),
        listOf(
            Blob(c(0xFFA47CE0), 0.40f, 0.25f, 0.35f, 0.55f),
            Blob(c(0xFFE07AB8), 0.34f, 0.80f, 0.80f, 0.50f),
            Blob(c(0xFF6B8CE8), 0.30f, 0.75f, 0.20f, 0.45f),
            Blob(c(0xFF4A2A7A), 0.45f, 0.20f, 0.90f, 0.50f),
        ),
    )
    val Mitternacht = Scene(
        c(0xFF03050D), c(0xFF0B1230),
        listOf(
            Blob(c(0xFF1B2A6B), 0.45f, 0.25f, 0.80f, 0.55f),
            Blob(c(0xFF233A8C), 0.30f, 0.80f, 0.25f, 0.50f),
            Blob(c(0xFF3A2464), 0.28f, 0.70f, 0.90f, 0.45f),
            Blob(c(0xFF0E3B4F), 0.30f, 0.10f, 0.15f, 0.45f),
        ),
        glow = Glow(c(0xFFBFD0FF), 0.12f, 0.80f, 0.12f, 0.30f),
        stars = 1f,
    )
    val Wueste = Scene(
        c(0xFF1C0D08), c(0xFF4A2414),
        listOf(
            Blob(c(0xFFE09A4A), 0.40f, 0.30f, 0.90f, 0.55f),
            Blob(c(0xFFC2553A), 0.42f, 0.78f, 0.70f, 0.55f),
            Blob(c(0xFF8A3A5A), 0.30f, 0.75f, 0.15f, 0.45f),
            Blob(c(0xFF5A2A18), 0.45f, 0.15f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFFFC27A), 0.18f, 0.25f, 0.05f, 0.45f),
    )
    val Neon = Scene(
        c(0xFF07041A), c(0xFF120A2E),
        listOf(
            Blob(c(0xFF19D3E0), 0.36f, 0.20f, 0.80f, 0.50f),
            Blob(c(0xFFE040C8), 0.36f, 0.80f, 0.25f, 0.50f),
            Blob(c(0xFF5B3FE8), 0.40f, 0.70f, 0.90f, 0.50f),
            Blob(c(0xFF0F2A6B), 0.40f, 0.15f, 0.15f, 0.45f),
        ),
    )
    // --- Themen ---
    val Retro = Scene(
        c(0xFF0E0422), c(0xFF3E0C4A),
        listOf(
            Blob(c(0xFFE040C8), 0.36f, 0.20f, 0.55f, 0.50f),
            Blob(c(0xFFFF7A4A), 0.30f, 0.80f, 0.55f, 0.48f),
            Blob(c(0xFF5B3FE8), 0.40f, 0.70f, 0.15f, 0.50f),
            Blob(c(0xFF22105A), 0.45f, 0.20f, 0.10f, 0.45f),
        ),
        glow = Glow(c(0xFFFF6AA8), 0.22f, 0.50f, 0.76f, 0.45f),
        stars = 0.5f,
        motif = Motif.Grid, motifColor = c(0xFFE85CD8),
    )
    val Galaxie = Scene(
        c(0xFF020309), c(0xFF07081C),
        listOf(
            Blob(c(0xFFB0379E), 0.38f, 0.30f, 0.45f, 0.42f),
            Blob(c(0xFF3A4BD8), 0.36f, 0.62f, 0.38f, 0.46f),
            Blob(c(0xFF19A9C4), 0.24f, 0.78f, 0.62f, 0.36f),
            Blob(c(0xFF6B2FB0), 0.30f, 0.45f, 0.55f, 0.30f),
        ),
        glow = Glow(c(0xFFFFE3F6), 0.14f, 0.50f, 0.47f, 0.16f),
        stars = 1f,
        vignette = 0.55f,
    )
    val Kino = Scene(
        c(0xFF070203), c(0xFF26070C),
        listOf(
            Blob(c(0xFF8C0F22), 0.48f, 0.20f, 0.80f, 0.55f),
            Blob(c(0xFF6A0A1A), 0.45f, 0.80f, 0.80f, 0.55f),
            Blob(c(0xFFD49A3C), 0.18f, 0.50f, 1.05f, 0.45f),
            Blob(c(0xFF2A0510), 0.45f, 0.50f, 0.10f, 0.50f),
        ),
        glow = Glow(c(0xFFFFD9A0), 0.14f, 0.50f, 1.00f, 0.50f),
        vignette = 0.55f,
        motif = Motif.Rays, motifColor = c(0xFFFFE7BF),
    )
    val Stadion = Scene(
        c(0xFF03070C), c(0xFF0A2A16),
        listOf(
            Blob(c(0xFF1F8A3E), 0.45f, 0.30f, 1.00f, 0.55f),
            Blob(c(0xFF2FA650), 0.36f, 0.75f, 1.02f, 0.55f),
            Blob(c(0xFF123A6B), 0.35f, 0.70f, 0.15f, 0.50f),
            Blob(c(0xFF0B1A2E), 0.45f, 0.20f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFEAF6FF), 0.10f, 0.50f, 0.00f, 0.60f),
        motif = Motif.Rays, motifColor = c(0xFFEAF6FF), motifAlpha = 0.55f,
    )
    val Tiefsee = Scene(
        c(0xFF03263A), c(0xFF010B16),
        listOf(
            Blob(c(0xFF0FA3C4), 0.40f, 0.30f, 0.10f, 0.55f),
            Blob(c(0xFF1E5FD8), 0.34f, 0.78f, 0.30f, 0.50f),
            Blob(c(0xFF0A3E5A), 0.45f, 0.70f, 0.90f, 0.55f),
            Blob(c(0xFF0B6B7A), 0.30f, 0.15f, 0.80f, 0.45f),
        ),
        glow = Glow(c(0xFF9FE6FF), 0.20f, 0.45f, -0.08f, 0.55f),
        motif = Motif.Bubbles, motifColor = c(0xFFBFEFFF),
    )
    val Winter = Scene(
        c(0xFF0A1830), c(0xFF2B4A6E),
        listOf(
            Blob(c(0xFF6FA8DC), 0.36f, 0.25f, 0.85f, 0.55f),
            Blob(c(0xFFBFD8F0), 0.22f, 0.75f, 0.95f, 0.50f),
            Blob(c(0xFF3A5A9A), 0.40f, 0.80f, 0.25f, 0.50f),
            Blob(c(0xFF1A2E5A), 0.40f, 0.15f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFE8F2FF), 0.16f, 0.70f, 0.05f, 0.40f),
        motif = Motif.Snow, motifColor = Color.White,
    )
    val Kirschbluete = Scene(
        c(0xFF22122E), c(0xFF5A2A4A),
        listOf(
            Blob(c(0xFFF08AB8), 0.38f, 0.25f, 0.80f, 0.55f),
            Blob(c(0xFFC46AD0), 0.32f, 0.78f, 0.30f, 0.50f),
            Blob(c(0xFFFFB3C8), 0.22f, 0.70f, 0.95f, 0.45f),
            Blob(c(0xFF3A1E5A), 0.42f, 0.15f, 0.15f, 0.45f),
        ),
        glow = Glow(c(0xFFFFD6E4), 0.16f, 0.30f, 0.05f, 0.45f),
        motif = Motif.Petals, motifColor = c(0xFFFFC2D6),
    )
    val Sommernacht = Scene(
        c(0xFF020A10), c(0xFF0A2218),
        listOf(
            Blob(c(0xFF1E6B3E), 0.40f, 0.25f, 0.95f, 0.55f),
            Blob(c(0xFF0E4A5A), 0.36f, 0.78f, 0.85f, 0.50f),
            Blob(c(0xFF1B2A6B), 0.40f, 0.70f, 0.15f, 0.50f),
            Blob(c(0xFF0A1A2A), 0.40f, 0.20f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFCFE0FF), 0.10f, 0.80f, 0.12f, 0.25f),
        stars = 0.7f,
        motif = Motif.Fireflies, motifColor = c(0xFFE8F57A),
    )
    val Gruselnacht = Scene(
        c(0xFF05030C), c(0xFF1A0A20),
        listOf(
            Blob(c(0xFF4A1A6B), 0.42f, 0.25f, 0.85f, 0.55f),
            Blob(c(0xFF1E4A2E), 0.36f, 0.78f, 0.95f, 0.50f),
            Blob(c(0xFFB3501A), 0.20f, 0.50f, 1.05f, 0.40f),
            Blob(c(0xFF120A2A), 0.42f, 0.20f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFE8F0D0), 0.30f, 0.78f, 0.18f, 0.18f),
        stars = 0.4f,
        motif = Motif.Petals, motifColor = c(0xFFC8621E), motifAlpha = 0.8f,
    )

    // Schlicht: ruhiger Grund mit einem sanften Licht von oben, ohne Bewegung
    val Plain = Scene(
        c(0xFF0F1117), c(0xFF0F1117),
        listOf(
            Blob(c(0xFF1B2A6B), 0.55f, 0.50f, -0.10f, 0.75f),
            Blob(c(0xFF1B2A6B), 0f, 0.50f, 0.50f, 0.40f),
            Blob(c(0xFF1B2A6B), 0f, 0.50f, 0.50f, 0.40f),
            Blob(c(0xFF1B2A6B), 0f, 0.50f, 0.50f, 0.40f),
        ),
        vignette = 0f,
    )
    val Neutral = Scene(
        c(0xFF0B0D16), c(0xFF161A2C),
        listOf(
            Blob(c(0xFF2A3466), 0.40f, 0.30f, 0.20f, 0.55f),
            Blob(c(0xFF1E2A4A), 0.35f, 0.75f, 0.80f, 0.55f),
            Blob(c(0xFF3A3F66), 0.20f, 0.70f, 0.20f, 0.40f),
            Blob(c(0xFF14243A), 0.35f, 0.20f, 0.85f, 0.45f),
        ),
    )

    // Folgt der Kachel: zwei Farben der Kachel auf dunklem Grund
    fun accent(a: Color, b: Color) = Scene(
        c(0xFF080A14), lerp(c(0xFF0E1226), b, 0.25f),
        listOf(
            Blob(a, 0.48f, 0.30f, 0.92f, 0.55f),
            Blob(b, 0.42f, 0.75f, 0.85f, 0.52f),
            Blob(c(0xFF1B2A6B), 0.45f, 0.80f, 0.20f, 0.55f),
            Blob(c(0xFF0E3B4F), 0.40f, 0.15f, 0.25f, 0.45f),
        ),
    )

    fun of(b: Backdrop): Scene? = when (b) {
        Backdrop.Nordlicht -> Nordlicht
        Backdrop.Abendrot -> Abendrot
        Backdrop.Glut -> Glut
        Backdrop.Wald -> Wald
        Backdrop.Ozean -> Ozean
        Backdrop.Lavendel -> Lavendel
        Backdrop.Mitternacht -> Mitternacht
        Backdrop.Wueste -> Wueste
        Backdrop.Neon -> Neon
        Backdrop.Retro -> Retro
        Backdrop.Galaxie -> Galaxie
        Backdrop.Kino -> Kino
        Backdrop.Stadion -> Stadion
        Backdrop.Tiefsee -> Tiefsee
        Backdrop.Winter -> Winter
        Backdrop.Kirschbluete -> Kirschbluete
        Backdrop.Sommernacht -> Sommernacht
        Backdrop.Gruselnacht -> Gruselnacht
        else -> null
    }
}

// --- Tageszeit: Himmel nach dem echten Sonnenstand (Sonnenauf- und -untergang aus dem Wetter) ---

internal object Daytime {
    private val Night = Scene(
        c(0xFF050817), c(0xFF111A3C),
        listOf(
            Blob(c(0xFF22307A), 0.45f, 0.20f, 0.85f, 0.55f),
            Blob(c(0xFF1C3C7A), 0.35f, 0.80f, 0.70f, 0.50f),
            Blob(c(0xFF3A2464), 0.30f, 0.70f, 0.15f, 0.45f),
            Blob(c(0xFF0F3B4F), 0.28f, 0.10f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFB8CCFF), 0.16f, 0.80f, 0.14f, 0.28f),
        stars = 1f,
    )
    private val Dawn = Scene(
        c(0xFF101640), c(0xFF5A3470),
        listOf(
            Blob(c(0xFFC2577A), 0.45f, 0.22f, 0.95f, 0.55f),
            Blob(c(0xFFE58A6B), 0.38f, 0.75f, 1.00f, 0.50f),
            Blob(c(0xFF4B3A8C), 0.40f, 0.75f, 0.35f, 0.50f),
            Blob(c(0xFF23306E), 0.40f, 0.15f, 0.25f, 0.45f),
        ),
        glow = Glow(c(0xFFFFB38A), 0.30f, 0.55f, 1.08f, 0.62f),
        stars = 0.4f,
    )
    private val Sunrise = Scene(
        c(0xFF1C346E), c(0xFFB85A40),
        listOf(
            Blob(c(0xFFF08A3C), 0.46f, 0.30f, 0.98f, 0.55f),
            Blob(c(0xFFF3B04A), 0.30f, 0.62f, 1.02f, 0.45f),
            Blob(c(0xFFD2587A), 0.34f, 0.85f, 0.70f, 0.48f),
            Blob(c(0xFF2A5AA8), 0.40f, 0.20f, 0.20f, 0.50f),
        ),
        glow = Glow(c(0xFFFFD08A), 0.42f, 0.32f, 1.00f, 0.55f),
    )
    private val Morning = Scene(
        c(0xFF174A8E), c(0xFF3474B0),
        listOf(
            Blob(c(0xFF4FA3D9), 0.36f, 0.25f, 0.85f, 0.55f),
            Blob(c(0xFF2A9BB0), 0.30f, 0.80f, 0.80f, 0.50f),
            Blob(c(0xFF1E5FA8), 0.40f, 0.75f, 0.20f, 0.50f),
            Blob(c(0xFF8FC3E8), 0.18f, 0.40f, 0.60f, 0.40f),
        ),
        glow = Glow(c(0xFFFFF0C8), 0.32f, 0.22f, 0.10f, 0.45f),
    )
    private val Noon = Scene(
        c(0xFF12437F), c(0xFF2A70B0),
        listOf(
            Blob(c(0xFF3C8FD6), 0.40f, 0.30f, 0.80f, 0.55f),
            Blob(c(0xFF2BB0C9), 0.30f, 0.78f, 0.85f, 0.50f),
            Blob(c(0xFF123E80), 0.42f, 0.80f, 0.20f, 0.50f),
            Blob(c(0xFFA8D4F2), 0.16f, 0.50f, 0.55f, 0.40f),
        ),
        glow = Glow(c(0xFFFFFFFF), 0.24f, 0.50f, 0.02f, 0.50f),
    )
    private val Afternoon = Scene(
        c(0xFF173F7A), c(0xFF5A6E98),
        listOf(
            Blob(c(0xFFE3A54A), 0.30f, 0.75f, 0.90f, 0.50f),
            Blob(c(0xFF2D63A8), 0.42f, 0.25f, 0.70f, 0.55f),
            Blob(c(0xFFD98A5E), 0.24f, 0.85f, 0.35f, 0.45f),
            Blob(c(0xFF2A9BB0), 0.26f, 0.15f, 0.20f, 0.45f),
        ),
        glow = Glow(c(0xFFFFD9A0), 0.30f, 0.78f, 0.30f, 0.45f),
    )
    private val Sunset = Scene(
        c(0xFF241E5E), c(0xFFC24E36),
        listOf(
            Blob(c(0xFFC2407A), 0.46f, 0.25f, 0.85f, 0.55f),
            Blob(c(0xFFE8673C), 0.46f, 0.72f, 0.98f, 0.52f),
            Blob(c(0xFF6B3FD0), 0.36f, 0.80f, 0.25f, 0.50f),
            Blob(c(0xFFF0A040), 0.28f, 0.50f, 1.05f, 0.40f),
        ),
        glow = Glow(c(0xFFFF9A5A), 0.46f, 0.70f, 1.00f, 0.60f),
    )
    private val Dusk = Scene(
        c(0xFF0E1238), c(0xFF44286A),
        listOf(
            Blob(c(0xFF6B3FD0), 0.42f, 0.25f, 0.85f, 0.55f),
            Blob(c(0xFFA23C8A), 0.36f, 0.75f, 0.95f, 0.50f),
            Blob(c(0xFF2A2F86), 0.45f, 0.80f, 0.25f, 0.50f),
            Blob(c(0xFFC2577A), 0.20f, 0.45f, 1.05f, 0.40f),
        ),
        glow = Glow(c(0xFFE07AA0), 0.22f, 0.62f, 1.05f, 0.55f),
        stars = 0.55f,
    )

    // Stützpunkte relativ zu Sonnenauf- und -untergang (Minuten des Tages)
    private fun keys(rise: Float, set: Float): List<Pair<Float, Scene>> {
        val noon = (rise + set) / 2f
        return listOf(
            0f to Night,
            rise - 80f to Night,
            rise - 35f to Dawn,
            rise + 10f to Sunrise,
            rise + 90f to Morning,
            noon to Noon,
            set - 110f to Afternoon,
            set - 10f to Sunset,
            set + 35f to Dusk,
            set + 85f to Night,
            1440f to Night,
        )
    }

    private fun minutes(iso: String?): Float? {
        val time = iso?.let { if ('T' in it) it.substringAfter('T') else it }?.takeIf { it.length >= 5 } ?: return null
        val h = time.substring(0, 2).toIntOrNull() ?: return null
        val m = time.substring(3, 5).toIntOrNull() ?: return null
        return h * 60f + m
    }

    private fun riseSet(weather: Weather?): Pair<Float, Float> {
        val rise = minutes(weather?.sunrise) ?: 7 * 60f
        val set = minutes(weather?.sunset) ?: 18 * 60f
        // Polartag/-nacht oder kaputte Werte: feste Zeiten
        return if (set - rise < 240f || rise < 120f || set > 1380f) 7 * 60f to 18 * 60f else rise to set
    }

    private fun minuteOf(now: Calendar) = now.get(Calendar.HOUR_OF_DAY) * 60f + now.get(Calendar.MINUTE) + now.get(Calendar.SECOND) / 60f

    // Wie weit die Sonne über den Tag ist (0 = Aufgang, 1 = Untergang), nachts null
    fun sunProgress(weather: Weather?, now: Calendar = Calendar.getInstance()): Float? {
        val (rise, set) = riseSet(weather)
        return ((minuteOf(now) - rise) / (set - rise)).takeIf { it in 0f..1f }
    }

    // Wie weit die Nacht ist (0 = Untergang, 1 = Aufgang), tagsüber null
    fun nightProgress(weather: Weather?, now: Calendar = Calendar.getInstance()): Float? {
        val (rise, set) = riseSet(weather)
        val m = minuteOf(now).let { if (it < rise) it + 1440f else it }
        return ((m - set) / (rise + 1440f - set)).takeIf { it in 0f..1f }
    }

    // Mondphase aus dem Abstand zu einem bekannten Neumond (6. 1. 2000, 18:14 UTC); 0 = Neumond, 0,5 = Vollmond
    fun moonPhase(now: Calendar = Calendar.getInstance()): Float {
        val days = (now.timeInMillis - 947_182_440_000L) / 86_400_000.0
        return ((days / 29.530588853) % 1.0).let { if (it < 0) it + 1 else it }.toFloat()
    }

    fun scene(weather: Weather?, now: Calendar = Calendar.getInstance()): Scene {
        val (rise, set) = riseSet(weather)
        val m = minuteOf(now)
        val k = keys(rise, set)
        val i = k.indexOfLast { it.first <= m }.coerceIn(0, k.size - 2)
        val (m0, s0) = k[i]
        val (m1, s1) = k[i + 1]
        val t = if (m1 > m0) ((m - m0) / (m1 - m0)).coerceIn(0f, 1f) else 0f
        // Weiche Übergänge statt linearer Kanten
        return mix(s0, s1, t * t * (3f - 2f * t))
    }
}

// --- Tageszeit & Wetter: derselbe Himmel, bei Wolken grauer und ohne Sonne/Sterne, bei Regen dunkler ---

internal object SkyWeather {
    fun scene(weather: Weather?, now: Calendar = Calendar.getInstance(), code: Int? = weather?.code): Scene {
        val sky = Daytime.scene(weather, now)
        // Wettercodes nach WMO (Open-Meteo): grau, dunkler, heller (Nebel)
        val (grey, dark, lift) = when (code) {
            2 -> Triple(0.3f, 0.05f, 0f)
            3 -> Triple(0.65f, 0.15f, 0f)
            45, 48 -> Triple(0.75f, 0f, 0.22f)
            in 51..57 -> Triple(0.55f, 0.2f, 0f)
            in 61..67, in 80..82 -> Triple(0.65f, 0.32f, 0f)
            in 71..77, 85, 86 -> Triple(0.55f, 0f, 0.1f)
            in 95..99 -> Triple(0.7f, 0.48f, 0f)
            else -> Triple(0f, 0f, 0f)
        }
        // Motiv und Stärke; klar oder leicht bewölkt am Tag: Sonne auf einem Bogen von links unten über oben nach rechts
        val clear = code != null && code <= 2
        val sun = Daytime.sunProgress(weather, now)?.takeIf { clear }
        val phase = Daytime.moonPhase(now)
        // shortcut: der Mond läuft immer im Nachtbogen, nicht zu seinen echten Auf-/Untergangszeiten; reicht als Stimmung
        val moon = Daytime.nightProgress(weather, now)?.takeIf { clear && (1f - cos(phase * 2f * PI.toFloat())) / 2f > 0.04f }
        val arc = sun ?: moon
        val height = sin(PI.toFloat() * (arc ?: 0f))
        // Wie hell der Himmel gerade ist (Nacht 0, Tag 1): Regen und Schnee nachts schwächer, Nebel nachts dunkel statt hellgrau
        val light = (((lum(sky.top) + lum(sky.bottom)) / 2f - 0.06f) / 0.24f).coerceIn(0f, 1f)
        val (motif, strength) = when {
            sun != null -> Motif.Sun to (if (code == 2) 0.6f else 1f)
            moon != null -> Motif.Moon to (if (code == 2) 0.6f else 1f)
            code in 51..57 -> Motif.Rain to 0.45f
            code in 61..67 || code in 80..82 -> Motif.Rain to 0.7f
            code in 95..99 -> Motif.Rain to 1f
            code in 71..77 || code == 85 || code == 86 -> Motif.Snow to 0.9f
            else -> Motif.None to 0f
        }
        val clouds = when (code) {
            1 -> 0.12f
            2 -> 0.35f
            3 -> 0.85f
            in 51..57, in 71..77, 85, 86 -> 0.65f
            in 61..67, in 80..82 -> 0.85f
            in 95..99 -> 1f
            else -> 0f
        }
        if (grey == 0f && motif == Motif.None && clouds == 0f) return sky
        fun veil(c: Color): Color {
            val l = lum(c)
            val g = lerp(c, Color(l, l, (l * 1.08f).coerceAtMost(1f)), grey)
            val d = Color(g.red * (1f - dark), g.green * (1f - dark), g.blue * (1f - dark))
            val f = (l * 1.5f + 0.1f).coerceAtMost(0.85f)
            return lerp(d, Color(f, f, (f * 1.06f).coerceAtMost(1f)), lift)
        }
        return Scene(
            top = veil(sky.top),
            bottom = veil(sky.bottom),
            blobs = sky.blobs.map { Blob(veil(it.color), it.alpha, it.x, it.y, it.r) },
            // Der Glanz sitzt bei Sonne oder Mond, sonst wo die Tageszeit ihn hat
            glow = Glow(sky.glow.color, sky.glow.alpha * (1f - grey), if (arc != null) sunX(arc) else sky.glow.x, if (arc != null) sunY(height) else sky.glow.y, sky.glow.r),
            // Wolken verdecken die Sterne schneller als den Himmel
            stars = sky.stars * (1f - grey * 1.4f).coerceAtLeast(0f),
            vignette = sky.vignette,
            motif = motif,
            motifColor = when (motif) {
                Motif.Sun -> lerp(Color(0xFFFF9A4A), Color(0xFFFFF1C4), (height * 2.5f).coerceAtMost(1f))
                Motif.Moon -> lerp(Color(0xFFF2D2A0), Color(0xFFE8EEFA), (height * 2.5f).coerceAtMost(1f))
                Motif.Snow -> Color.White
                else -> Color(0xFFC4D2E8)
            },
            motifAlpha = if (motif == Motif.Rain || motif == Motif.Snow) strength * (0.5f + 0.5f * light) else strength,
            sunX = sunX(arc ?: 0.5f),
            sunY = sunY(height),
            phase = phase,
            clouds = clouds,
            // Tags hell, nachts dunkel, bei Regen dunkler; bei Auf-/Untergang vom Glanz angestrahlt (unter Bedeckung kaum)
            cloudColor = ((0.2f + 0.7f * light) * (1f - dark)).let { s ->
                lerp(Color(s, s, (s * 1.04f).coerceAtMost(1f)), sky.glow.color, 0.35f * (1f - grey))
            },
            flash = if (code in 95..99) 0.16f else 0f,
        )
    }

    private fun lum(c: Color) = 0.3f * c.red + 0.59f * c.green + 0.11f * c.blue
    private fun sunX(arc: Float) = 0.1f + 0.8f * arc
    private fun sunY(height: Float) = 0.92f - 0.86f * height   // mittags über der Uhr
}

// --- Rechnen ---

internal class SceneFrame(private val w: Int, private val h: Int, buffers: Int = 1) {
    // Zwei Puffer für den animierten Hintergrund: gerechnet wird in den einen, gezeigt der andere. So läuft das Rechnen
    // (auf schwachen Fernsehern rund 30 ms je Bild) nicht auf dem Haupt-Thread und die Bedienung bleibt flüssig.
    private val bitmaps = List(buffers) { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
    private val images = bitmaps.map { it.asImageBitmap() }
    private val canvases = bitmaps.map { android.graphics.Canvas(it) }
    private var next = 0
    private var canvas = canvases[0]
    val image: ImageBitmap get() = images[0]
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

    // In den nächsten freien Puffer rechnen und ihn zurückgeben (nur aus einem Thread nacheinander aufrufen)
    fun renderNext(scene: Scene, t: Float): ImageBitmap {
        val i = next
        next = (next + 1) % bitmaps.size
        canvas = canvases[i]
        render(scene, t)
        return images[i]
    }

    // Verläufe nur neu bauen, wenn sich ihre Farben ändern: sonst entstünden je Bild rund 40 neue Shader (bei 10 Bildern
    // pro Sekunde Millionen am Tag, die der Speicher-Aufräumer einsammeln muss)
    private var sky: Triple<Int, Int, android.graphics.Shader>? = null
    private var shade: Pair<Float, android.graphics.Shader>? = null
    private val unit = HashMap<Int, android.graphics.RadialGradient>()
    private val matrix = android.graphics.Matrix()

    fun render(scene: Scene, t: Float) {
        val phase = t * 2f * PI.toFloat()
        val top = scene.top.toArgb()
        val bottom = scene.bottom.toArgb()
        paint.shader = sky?.takeIf { it.first == top && it.second == bottom }?.third
            ?: android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, android.graphics.Shader.TileMode.CLAMP)
                .also { sky = Triple(top, bottom, it) }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        scene.blobs.forEachIndexed { i, b ->
            // Jede Fläche treibt auf eigener Bahn, weit genug für sichtbare Bewegung, langsam genug für Ruhe
            val p = phase + i * 1.7f
            val x = b.x + 0.07f * sin(p) * (if (i % 2 == 0) 1f else -1f)
            val y = b.y + 0.05f * cos(p * (if (i < 2) 1f else 2f))
            radial(b.color, b.alpha, x, y, b.r * (1f + 0.06f * sin(p * 2f)))
        }
        if (scene.glow.alpha > 0.01f) radial(scene.glow.color, scene.glow.alpha, scene.glow.x, scene.glow.y, scene.glow.r)
        // Wolken: je mehr Bedeckung, desto mehr Wolken; alle ziehen im 90-s-Takt einmal durch, der Sprung liegt außerhalb des Bildes
        if (scene.clouds > 0.02f) CloudField.forEachIndexed { i, (cx, cy, puffs) ->
            val a = (scene.clouds * CloudField.size - i).coerceIn(0f, 1f) * 0.4f
            if (a < 0.01f) return@forEachIndexed
            val x = ((cx + t) % 1f) * 1.7f - 0.35f
            val y = cy + 0.015f * sin(phase + i)
            // Flachgedrückt wie echte Wolkenbänke statt runder Ballen
            canvas.save()
            canvas.scale(1f, 0.65f, 0f, y * h)
            puffs.forEach { (dx, dy, r) -> radial(scene.cloudColor, a, x + dx, y + dy, r) }
            canvas.restore()
        }
        if (scene.vignette > 0.01f) {
            paint.shader = shade?.takeIf { it.first == scene.vignette }?.second ?: android.graphics.RadialGradient(
                w * 0.5f, h * 0.45f, w * 0.75f,
                intArrayOf(android.graphics.Color.TRANSPARENT, Palette.Base.copy(alpha = scene.vignette).toArgb()),
                floatArrayOf(0.45f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            ).also { shade = scene.vignette to it }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }
    }

    // Ein Einheits-Verlauf je Farbe (Mitte 0/0, Radius 1), per Matrix an Ort und Größe gebracht; die Stärke kommt über
    // die Deckkraft des Pinsels, die Android auf den Verlauf anwendet
    private fun radial(color: Color, alpha: Float, cx: Float, cy: Float, r: Float) {
        val x = cx * w
        val y = cy * h
        val radius = r * w
        if (unit.size > 48) unit.clear()   // Überblendungen erzeugen Zwischenfarben
        val argb = color.copy(alpha = 1f).toArgb()
        val shader = unit.getOrPut(argb) {
            android.graphics.RadialGradient(
                0f, 0f, 1f,
                intArrayOf(argb, color.copy(alpha = 0.35f).toArgb(), android.graphics.Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        matrix.setScale(radius, radius)
        matrix.postTranslate(x, y)
        shader.setLocalMatrix(matrix)
        paint.shader = shader
        paint.alpha = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        canvas.drawCircle(x, y, radius, paint)
        paint.alpha = 255
    }
}

// Feste Wolken (Lage, Höhe, je fünf weiche Ballen), immer gleich, damit nichts springt
private val CloudField: List<Triple<Float, Float, List<Triple<Float, Float, Float>>>> = run {
    val rnd = java.util.Random(11)
    List(8) {
        Triple(rnd.nextFloat(), 0.06f + rnd.nextFloat() * 0.55f, List(5) {
            Triple((rnd.nextFloat() - 0.5f) * 0.28f, (rnd.nextFloat() - 0.5f) * 0.07f, 0.08f + rnd.nextFloat() * 0.07f)
        })
    }
}

// Wetterleuchten: zu festen Zeitpunkten im 90-s-Takt ein kurzes Aufhellen mit schwächerem Nachflackern (s = Sekunden im Takt)
private val FlashAt = floatArrayOf(11f, 37f, 64f)
internal fun flicker(s: Float): Float = FlashAt.maxOf { at ->
    val d = s - at
    when {
        d < 0f || d > 0.9f -> 0f
        d < 0.3f -> exp(-d * 8f)
        else -> 0.6f * exp(-(d - 0.3f) * 10f)
    }
}

// Feste Sternpositionen (immer gleich, damit nichts springt), in drei Helligkeitsstufen gebündelt gezeichnet
private val StarField: List<Triple<Float, Float, Float>> = run {
    val rnd = java.util.Random(7)
    List(90) { Triple(rnd.nextFloat(), rnd.nextFloat() * 0.75f, 0.35f + rnd.nextFloat() * 0.65f) }
}

private class StarPoints {
    private var w = 0f
    private var h = 0f
    var groups: List<Pair<Float, List<Offset>>> = emptyList()
        private set

    fun update(width: Float, height: Float) {
        if (width == w && height == h) return
        w = width
        h = height
        groups = StarField.groupBy { (_, _, a) -> (a * 3f).toInt().coerceIn(1, 2) }
            .map { (level, stars) -> (0.35f + level * 0.3f) to stars.map { (x, y, _) -> Offset(x * width, y * height) } }
    }
}

// Szene als Hintergrund: mischt weich zur nächsten Szene. Neu gezeichnet wird höchstens
// etwa 10-mal pro Sekunde (Schnee und Co. bleiben flüssig), gerechnet in 240 × 135 (weich hochskaliert, sieht man nicht; spart knapp die Hälfte Rechenzeit), auch während eines Übergangs.
@Composable
internal fun SceneBackground(target: Scene, animate: Boolean = true, flashes: Boolean = true) {
    val frame = remember { SceneFrame(240, 135, buffers = 2) }
    val stars = remember { StarPoints() }
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    var blend by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(target) {
        if (target === to) return@LaunchedEffect
        from = mix(from, to, blend)
        to = target
        blend = 0f
        val start = SystemClock.uptimeMillis()
        while (blend < 1f) {
            delay(66)
            val k = ((SystemClock.uptimeMillis() - start) / 1_400f).coerceIn(0f, 1f)
            blend = k * k * (3f - 2f * k)
        }
    }
    var t by remember { mutableFloatStateOf(0f) }
    var lit by remember { mutableFloatStateOf(0f) }
    val window = androidx.compose.ui.platform.LocalWindowInfo.current
    if (animate) {
        LaunchedEffect(Unit) {
            var last = SystemClock.uptimeMillis()
            while (true) {
                // Ohne Fensterfokus (andere App vorne, Gimbo nur gestoppt) schlafen statt viermal pro Sekunde nachzusehen
                if (!window.isWindowFocused) {
                    lit = 0f
                    snapshotFlow { window.isWindowFocused }.first { it }
                    last = SystemClock.uptimeMillis()
                    continue
                }
                androidx.compose.runtime.withFrameMillis { }
                val frameNow = SystemClock.uptimeMillis()
                t = (t + (frameNow - last).coerceAtMost(500L) / 90_000f) % 1f
                // Bewegung läuft beim Bedienen weiter (Stehenbleiben wirkte unruhig), nur das Wetterleuchten wartet
                lit = if (flashes && frameNow - Motion.lastInput >= Motion.CALM_MS) flicker(t * 90f) else 0f
                last = frameNow
                delay(100)
            }
        }
    }
    // Himmel und Flächen abseits des Haupt-Threads rechnen, jeweils das neueste fertige Bild zeigen
    // Das erste Bild sofort (einmalig auf dem Haupt-Thread), damit beim Start nichts Schwarzes aufblitzt
    var shown by remember { mutableStateOf(frame.renderNext(target, 0f)) }
    LaunchedEffect(frame) {
        androidx.compose.runtime.snapshotFlow { Triple(mix(from, to, blend), t, blend) }
            .conflate()
            .collect { (scene, time, _) ->
                shown = withContext(Dispatchers.Default) { frame.renderNext(scene, time) }
                // Erst nach dem Zeichnen in den anderen Puffer rechnen (der vorige wird bis dahin noch gezeigt)
                androidx.compose.runtime.withFrameNanos { }
            }
    }
    Canvas(Modifier.fillMaxSize().graphicsLayer()) {
        val scene = mix(from, to, blend)
        drawImage(shown, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Low)
        if (scene.stars > 0.02f) {
            stars.update(size.width, size.height)
            val dot = (size.minDimension / 540f).coerceAtLeast(1f)
            stars.groups.forEachIndexed { i, (level, points) ->
                // Leichtes Funkeln je Gruppe über dieselbe langsame Zeit wie die Flächen
                val tw = 0.8f + 0.2f * sin(t * 2f * PI.toFloat() * 8f + i * 2.1f)
                drawPoints(
                    points,
                    PointMode.Points,
                    Color.White.copy(alpha = (level * scene.stars * tw * 0.8f).coerceIn(0f, 1f)),
                    strokeWidth = dot * (1.4f + level),
                    cap = StrokeCap.Round,
                )
            }
        }
        drawMotif(scene.motif, scene.motifColor, scene.motifAlpha, t, sun = Offset(scene.sunX, scene.sunY), phase = scene.phase)
        if (lit * scene.flash > 0.005f) drawRect(Color(0xFFDCE6FF).copy(alpha = lit * scene.flash))
    }
}

// Kleines Vorschaubild einer Szene für die Auswahl
@Composable
internal fun SceneSwatch(scene: Scene, modifier: Modifier = Modifier) {
    val image = remember(scene) {
        SceneFrame(96, 54).also { it.render(scene, 0.15f) }.image
    }
    Canvas(modifier) {
        drawImage(image, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Low)
        if (scene.stars > 0.02f) {
            StarField.take(24).forEach { (x, y, a) ->
                drawCircle(Color.White.copy(alpha = a * scene.stars * 0.7f), radius = 0.9f, center = Offset(x * size.width, y * size.height))
            }
        }
        drawMotif(scene.motif, scene.motifColor, scene.motifAlpha, 0.15f, sun = Offset(scene.sunX, scene.sunY), phase = scene.phase)
    }
}
