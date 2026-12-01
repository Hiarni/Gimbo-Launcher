package dev.hiarni.gimbo.launcher

import app.cash.paparazzi.Snapshot
import app.cash.paparazzi.SnapshotHandler
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.max

// Nimmt die Bilder der Screenshot-Tests entgegen. Vergleichsbilder sind die README-Bilder in docs/ (Deutsch) und
// docs/en/ (Name „en-…“), so liegt jedes Bild nur einmal im Repo.
//   verify (verifyPaparazziDebug): Abweichungen sammeln, check() lässt den Test scheitern
//   record (recordPaparazziDebug): geänderte README-Bilder nach docs/ schreiben, kleine Abweichungen (Rauschen) nicht
//   sonst (testDebugUnitTest): nur aufnehmen
// Alle Aufnahmen landen zusätzlich in app/build/shots (für Galerie-Skripte und CI), Differenzbilder in app/build/shots/diff.
class ShotHandler : SnapshotHandler {
    private val record = System.getProperty("paparazzi.test.record").toBoolean()
    val verify = System.getProperty("paparazzi.test.verify").toBoolean()
    private val force = System.getProperty("gimbo.shots.force").toBoolean()
    private val docs = File(System.getProperty("gimbo.shots.docs") ?: "../docs")
    private val out = File(System.getProperty("gimbo.shots.out") ?: "build/shots")
    private val tolerance = System.getProperty("gimbo.shots.tolerance")?.toIntOrNull() ?: ShotDiff.TOLERANCE

    // Gehört die nächste Aufnahme in die README (mit Vergleichsbild)?
    var readme = false
    private val failures = mutableListOf<String>()

    override fun newFrameHandler(snapshot: Snapshot, frameCount: Int, fps: Int) = object : SnapshotHandler.FrameHandler {
        private val readme = this@ShotHandler.readme
        override fun handle(image: BufferedImage) = take(snapshot.name!!, readme, image)
        override fun close() = Unit
    }

    override fun close() = Unit

    private fun take(name: String, readme: Boolean, image: BufferedImage) {
        out.mkdirs()
        ImageIO.write(image, "PNG", File(out, "Shots_$name.png"))
        if (!readme) return
        val ref = if (name.startsWith("en-")) File(docs, "en/${name.removePrefix("en-")}.png") else File(docs, "$name.png")
        val expected = ref.takeIf { it.exists() }?.let { ImageIO.read(it) }
        val diff = expected?.let { ShotDiff.compare(it, image) }
        val changed = diff == null || diff.pixels > tolerance
        if (diff != null && diff.pixels > 0) {
            File(out, "diff").mkdirs()
            ImageIO.write(diff.image, "PNG", File(out, "diff/$name.png"))
        }
        val what = when {
            expected == null -> "fehlt"
            diff == null -> "andere Größe ${image.width}×${image.height} statt ${expected.width}×${expected.height}"
            else -> "${diff.pixels} Pixel deutlich anders (erlaubt $tolerance)"
        }
        val rel = ref.relativeTo(docs.parentFile).invariantSeparatorsPath
        when {
            record && (changed || force) -> {
                ImageIO.write(image, "PNG", ref)
                println("Screenshot geschrieben: $rel ($what)")
            }
            verify && changed -> failures += "$rel: $what"
            diff != null && diff.pixels > 0 -> println("Screenshot $rel: $what")
        }
        // Liste aller abweichenden Bilder (für die Zusammenfassung in GitHub Actions)
        if (changed || diff!!.pixels > 0) File(out, "abweichungen.txt").appendText("$rel: $what\n")
    }

    // Nach jedem Test: alle Abweichungen auf einmal melden (Deutsch und Englisch)
    fun check() {
        if (failures.isEmpty()) return
        throw AssertionError(
            "Screenshots weichen von docs/ ab:\n" + failures.joinToString("\n") { "  $it" } +
                "\nNeue Aufnahmen und Differenzbilder: app/build/shots. Gewollte Änderung? " +
                "./gradlew :app:recordPaparazziDebug und die geänderten Bilder in docs/ committen.",
        )
    }
}

class ShotDiff(val pixels: Int, val image: BufferedImage) {
    companion object {
        // Ab dieser Abweichung (0–255, stärkster Farbkanal) zählt ein Pixel als deutlich anders. Rendering-Rauschen
        // (Fokus-Leuchten, Kantenglättung) bleibt meist darunter, verschobener Text liegt weit darüber.
        const val STRONG = 40

        // Erlaubte Zahl deutlich abweichender Pixel je Bild (ohne Einzelpixel, siehe compare)
        const val TOLERANCE = 60

        // Deutlich abweichende Pixel zählen, einzelne ohne ebenso abweichenden Nachbarn (Kantenrauschen) nicht.
        // Differenzbild: Vergleichsbild abgedunkelt, Abweichungen rot (gezählt) bzw. gelb (nur leicht oder vereinzelt).
        fun compare(expected: BufferedImage, actual: BufferedImage): ShotDiff? {
            val w = expected.width
            val h = expected.height
            if (actual.width != w || actual.height != h) return null
            val a = expected.getRGB(0, 0, w, h, null, 0, w)
            val b = actual.getRGB(0, 0, w, h, null, 0, w)
            val delta = IntArray(a.size) { i -> channelDelta(a[i], b[i]) }
            val strong = BooleanArray(a.size) { delta[it] > STRONG }
            val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
            var count = 0
            for (y in 0 until h) for (x in 0 until w) {
                val i = y * w + x
                val gray = (luma(a[i]) * 0.35).toInt()
                var rgb = (gray shl 16) or (gray shl 8) or gray
                if (strong[i] && hasStrongNeighbour(strong, x, y, w, h)) {
                    count++
                    rgb = 0xFF3030
                } else if (delta[i] > 2) {
                    rgb = 0xC8B400
                }
                img.setRGB(x, y, rgb)
            }
            return ShotDiff(count, img)
        }

        private fun hasStrongNeighbour(s: BooleanArray, x: Int, y: Int, w: Int, h: Int): Boolean {
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val nx = x + dx
                val ny = y + dy
                if (nx in 0 until w && ny in 0 until h && s[ny * w + nx]) return true
            }
            return false
        }

        private fun channelDelta(p: Int, q: Int): Int {
            var d = 0
            for (shift in intArrayOf(0, 8, 16, 24)) d = max(d, abs((p ushr shift and 0xFF) - (q ushr shift and 0xFF)))
            return d
        }

        private fun luma(p: Int) = (p shr 16 and 0xFF) * 0.3 + (p shr 8 and 0xFF) * 0.59 + (p and 0xFF) * 0.11
    }
}
