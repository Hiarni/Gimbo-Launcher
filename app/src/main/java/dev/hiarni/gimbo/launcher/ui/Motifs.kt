package dev.hiarni.gimbo.launcher.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Motive über einer Szene: geben Hintergründen ein Thema (Retro-Gitter, Scheinwerfer, Schnee, Blüten, Glühwürmchen,
// Luftblasen). Gezeichnet mit derselben langsamen Zeit t (0…1 in 90 s) wie die Farbflächen; ganzzahlige Geschwindigkeiten,
// damit sich jede Runde nahtlos wiederholt. Je Bild nur wenige Dutzend einfache Formen.
internal enum class Motif { None, Grid, Rays, Snow, Petals, Fireflies, Bubbles }

private const val TAU = (2 * PI).toFloat()

// Nur auf dem Zeichen-Thread benutzt
private val RayPath = Path()

// Feste Teilchen (immer gleich, damit nichts springt): Lage, Größe, Tempo, Phase
private class Particle(val x: Float, val y: Float, val size: Float, val speed: Int, val phase: Float)

private val Particles: List<Particle> = run {
    val rnd = java.util.Random(11)
    List(60) { Particle(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat() * 0.6f, 5 + rnd.nextInt(7), rnd.nextFloat() * TAU) }
}

internal fun DrawScope.drawMotif(motif: Motif, color: Color, alpha: Float, t: Float, horizon: Float = 0.76f) {
    if (motif == Motif.None || alpha <= 0.01f) return
    val w = size.width
    val h = size.height
    val unit = size.minDimension / 540f
    when (motif) {
        Motif.None -> Unit
        Motif.Grid -> {
            val hy = h * horizon
            // Sonne mit Streifen hinter dem Horizont
            val r = w * 0.085f
            val sun = Offset(w * 0.5f, hy - r * 0.25f)
            clipRect(0f, 0f, w, hy) {
                drawCircle(
                    Brush.verticalGradient(listOf(Color(0xFFFFD36B), Color(0xFFFF5A8A)), sun.y - r, sun.y + r),
                    radius = r, center = sun, alpha = 0.6f * alpha,
                )
                for (k in 0 until 5) {
                    val gy = sun.y + r * (0.12f + k * 0.19f)
                    drawRect(Color(0xFF14082A).copy(alpha = 0.85f * alpha), Offset(sun.x - r, gy), Size(r * 2f, r * (0.03f + k * 0.025f)))
                }
            }
            // Bodengitter, das langsam auf einen zukommt
            val shift = (t * 24f) % 1f
            for (k in 0..11) {
                val f = ((k + shift) / 12f)
                val y = hy + (h - hy) * f * f
                drawLine(color.copy(alpha = alpha * (0.15f + 0.6f * f)), Offset(0f, y), Offset(w, y), strokeWidth = unit * (0.8f + f * 1.6f))
            }
            for (i in -10..10) {
                drawLine(
                    color.copy(alpha = alpha * 0.55f),
                    Offset(w * 0.5f + i * w * 0.018f, hy), Offset(w * 0.5f + i * w * 0.16f, h),
                    strokeWidth = unit * 1.2f,
                )
            }
            drawLine(color.copy(alpha = alpha * 0.9f), Offset(0f, hy), Offset(w, hy), strokeWidth = unit * 2f)
        }
        Motif.Rays -> {
            // Scheinwerfer von oben, die sanft schwenken
            for (i in 0 until 4) {
                val x0 = w * (0.12f + i * 0.25f)
                val sway = sin(t * TAU * 3f + i * 1.9f) * w * 0.08f
                val spread = w * 0.11f
                val path = RayPath.apply {
                    reset()
                    moveTo(x0 - w * 0.012f, -h * 0.02f)
                    lineTo(x0 + w * 0.012f, -h * 0.02f)
                    lineTo(x0 + sway + spread, h)
                    lineTo(x0 + sway - spread, h)
                    close()
                }
                drawPath(path, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f * alpha), Color.Transparent), 0f, h * 0.95f))
            }
        }
        Motif.Snow -> Particles.forEach { p ->
            val y = (p.y + t * p.speed) % 1f
            val x = (p.x + 0.015f * sin(t * TAU * (p.speed / 2) + p.phase) + 1f) % 1f
            drawCircle(color.copy(alpha = alpha * (0.35f + 0.55f * p.size)), radius = unit * (1.2f + 2.4f * p.size), center = Offset(x * w, y * h))
        }
        Motif.Petals -> Particles.take(38).forEach { p ->
            val y = (p.y + t * (p.speed - 2)) % 1f
            val x = (p.x + t * 2f + 0.03f * sin(t * TAU * p.speed + p.phase)) % 1f
            val c = Offset(x * w, y * h)
            val s = unit * (4f + 5f * p.size)
            rotate(degrees = (t * 360f * p.speed + p.phase * 57f) % 360f, pivot = c) {
                drawOval(color.copy(alpha = alpha * (0.45f + 0.4f * p.size)), topLeft = Offset(c.x - s, c.y - s * 0.55f), size = Size(s * 2f, s * 1.1f))
            }
        }
        Motif.Fireflies -> Particles.take(32).forEach { p ->
            val x = p.x + 0.04f * sin(t * TAU * (1 + p.speed % 3) + p.phase)
            val y = 0.35f + p.y * 0.62f + 0.03f * cos(t * TAU * (1 + p.speed % 2) + p.phase)
            val pulse = 0.5f + 0.5f * sin(t * TAU * (p.speed + 2) + p.phase * 3f)
            val c = Offset(x * w, y * h)
            val r = unit * (7f + 6f * p.size)
            // Leuchten als zwei weiche Kreise statt eines Verlaufs je Teilchen (weniger Arbeit pro Bild)
            drawCircle(color.copy(alpha = alpha * 0.12f * pulse), radius = r, center = c)
            drawCircle(color.copy(alpha = alpha * 0.22f * pulse), radius = r * 0.45f, center = c)
            drawCircle(color.copy(alpha = alpha * (0.4f + 0.6f * pulse)), radius = unit * 1.4f, center = c)
        }
        Motif.Bubbles -> Particles.take(34).forEach { p ->
            val y = 1f - (p.y + t * (p.speed - 3)) % 1f
            val x = p.x + 0.012f * sin(t * TAU * (p.speed + p.speed / 2) + p.phase)
            val r = unit * (2.5f + 6f * p.size)
            drawCircle(color.copy(alpha = alpha * 0.45f), radius = r, center = Offset(x * w, y * h), style = Stroke(width = unit * 1.1f))
            drawCircle(color.copy(alpha = alpha * 0.35f), radius = r * 0.25f, center = Offset(x * w - r * 0.35f, y * h - r * 0.35f))
        }
    }
}
