package dev.hiarni.gimbo.launcher.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
internal enum class Motif { None, Grid, Rays, Snow, Petals, Fireflies, Bubbles, Rain, Sun, Moon }

private const val TAU = (2 * PI).toFloat()

// Nur auf dem Zeichen-Thread benutzt (wiederverwendet: der Himmel zeichnet rund um die Uhr ~10 Bilder pro Sekunde)
private val RayPath = Path()
private val MoonPath = Path()

// Die ersten n Teilchen ohne neue Liste je Bild (take(n) legte jedes Mal eine an)
private inline fun List<Particle>.forFirst(n: Int, block: (Particle) -> Unit) {
    for (i in 0 until minOf(n, size)) block(this[i])
}

// Feste Teilchen (immer gleich, damit nichts springt): Lage, Größe, Tempo, Phase
private class Particle(val x: Float, val y: Float, val size: Float, val speed: Int, val phase: Float)

private val Particles: List<Particle> = run {
    val rnd = java.util.Random(11)
    List(60) { Particle(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat() * 0.6f, 5 + rnd.nextInt(7), rnd.nextFloat() * TAU) }
}

internal fun DrawScope.drawMotif(motif: Motif, color: Color, alpha: Float, t: Float, sun: Offset = Offset(0.5f, 0.3f), phase: Float = 0.5f) {
    if (motif == Motif.None || alpha <= 0.01f) return
    val w = size.width
    val h = size.height
    val unit = size.minDimension / 540f
    when (motif) {
        Motif.None -> Unit
        Motif.Grid -> {
            val hy = h * 0.76f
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
            // Scheinwerfer von oben, die sanft schwenken; ein Verlauf für alle vier
            val beam = Brush.verticalGradient(listOf(color.copy(alpha = 0.22f * alpha), Color.Transparent), 0f, h * 0.95f)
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
                drawPath(path, beam)
            }
        }
        Motif.Snow -> Particles.forEach { p ->
            val y = (p.y + t * p.speed) % 1f
            val x = (p.x + 0.015f * sin(t * TAU * (p.speed / 2) + p.phase) + 1f) % 1f
            drawCircle(color.copy(alpha = alpha * (0.35f + 0.55f * p.size)), radius = unit * (1.2f + 2.4f * p.size), center = Offset(x * w, y * h))
        }
        // Schräge Striche, deutlich schneller als Schnee (ganzzahliger Faktor, damit beim Zeit-Umlauf nichts springt)
        Motif.Rain -> Particles.forEach { p ->
            val y = (p.y + t * p.speed * 6f) % 1f
            val x = (p.x + y * 0.06f) % 1f
            val len = unit * (9f + 12f * p.size)
            drawLine(
                color.copy(alpha = alpha * (0.18f + 0.32f * p.size)),
                Offset(x * w, y * h), Offset(x * w - len * 0.06f, y * h - len),
                strokeWidth = unit * (0.9f + 0.8f * p.size), cap = StrokeCap.Round,
            )
        }
        // Sonne: weicher Hof, Scheibe, heller Kern; der Hof atmet ganz leicht
        Motif.Sun -> {
            val c = Offset(sun.x * w, sun.y * h)
            val r = unit * 18f
            val breathe = 1f + 0.04f * sin(t * TAU * 6f)
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = 0.3f * alpha), Color.Transparent), c, r * 7f * breathe),
                radius = r * 7f * breathe, center = c,
            )
            // Scheibe mit weichem Rand statt harter Kante
            val disc = color.copy(alpha = 0.8f * alpha)
            drawCircle(Brush.radialGradient(0f to disc, 0.6f to disc, 1f to Color.Transparent, center = c, radius = r * 1.5f), radius = r * 1.5f, center = c)
        }
        // Mond in seiner echten Phase (Nordhalbkugel: zunehmend rechts hell), Rest der Scheibe nur als Schimmer
        Motif.Moon -> {
            val c = Offset(sun.x * w, sun.y * h)
            val r = unit * 14f
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.16f * alpha), Color.Transparent), c, r * 6f), radius = r * 6f, center = c)
            drawCircle(color.copy(alpha = 0.07f * alpha), radius = r, center = c)
            val side = if (phase < 0.5f) 1f else -1f
            val k = cos(phase * TAU)   // 1 = Neumond, 0 = Halbmond, -1 = Vollmond
            val lit = MoonPath.apply { reset() }
            for (i in 0..24) {   // Rand auf der hellen Seite von oben nach unten
                val a = PI.toFloat() * (i / 24f - 0.5f)
                val x = c.x + side * r * cos(a)
                val y = c.y + r * sin(a)
                if (i == 0) lit.moveTo(x, y) else lit.lineTo(x, y)
            }
            for (i in 24 downTo 0) {   // Schattengrenze (halbe Ellipse) zurück nach oben
                val a = PI.toFloat() * (i / 24f - 0.5f)
                lit.lineTo(c.x + side * k * r * cos(a), c.y + r * sin(a))
            }
            lit.close()
            drawPath(lit, color.copy(alpha = 0.9f * alpha))
        }
        Motif.Petals -> Particles.forFirst(38) { p ->
            val y = (p.y + t * (p.speed - 2)) % 1f
            val x = (p.x + t * 2f + 0.03f * sin(t * TAU * p.speed + p.phase)) % 1f
            val c = Offset(x * w, y * h)
            val s = unit * (4f + 5f * p.size)
            rotate(degrees = (t * 360f * p.speed + p.phase * 57f) % 360f, pivot = c) {
                drawOval(color.copy(alpha = alpha * (0.45f + 0.4f * p.size)), topLeft = Offset(c.x - s, c.y - s * 0.55f), size = Size(s * 2f, s * 1.1f))
            }
        }
        Motif.Fireflies -> Particles.forFirst(32) { p ->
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
        Motif.Bubbles -> {
            val ring = Stroke(width = unit * 1.1f)
            Particles.forFirst(34) { p ->
            val y = 1f - (p.y + t * (p.speed - 3)) % 1f
            val x = p.x + 0.012f * sin(t * TAU * (p.speed + p.speed / 2) + p.phase)
            val r = unit * (2.5f + 6f * p.size)
            drawCircle(color.copy(alpha = alpha * 0.45f), radius = r, center = Offset(x * w, y * h), style = ring)
            drawCircle(color.copy(alpha = alpha * 0.35f), radius = r * 0.25f, center = Offset(x * w - r * 0.35f, y * h - r * 0.35f))
            }
        }
    }
}
