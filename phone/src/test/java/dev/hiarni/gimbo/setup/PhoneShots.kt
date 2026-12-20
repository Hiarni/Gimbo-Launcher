package dev.hiarni.gimbo.setup

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.Snapshot
import app.cash.paparazzi.SnapshotHandler
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Rule
import org.junit.Test

// README-Bild der Handy-App: Start, „Zulassen“ und Fertig nebeneinander, Deutsch (docs/handy-app.png) und
// Englisch (docs/en/handy-app.png). Schreibt nur bei ./gradlew :phone:recordPaparazziDebug.
class PhoneShots {
    private val shots = LinkedHashMap<String, BufferedImage>()

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = object : SnapshotHandler {
            override fun newFrameHandler(snapshot: Snapshot, frameCount: Int, fps: Int) = object : SnapshotHandler.FrameHandler {
                override fun handle(image: BufferedImage) { shots[snapshot.name!!] = image }
                override fun close() = Unit
            }
            override fun close() = Unit
        },
    )

    private val tv = "192.168.178.25"

    private fun states() = listOf(
        UiState(),
        UiState(Phase.Allow, listOf(Device(tv, "Fire TV Stick 4K", Str.waitingAllow))),
        UiState(
            Phase.Done,
            listOf(
                Device(
                    tv, "Fire TV Stick 4K", Str.done, ready = true, ok = true,
                    checks = listOf(Installer.Check(Str.homeButton, true), Installer.Check(Str.overlay, true), Installer.Check(Str.updates, true)),
                ),
            ),
        ),
    )

    @Test fun deutsch() = shoot(german = true, "handy-app.png")

    @Test fun english() = shoot(german = false, "en/handy-app.png")

    private fun shoot(german: Boolean, file: String) {
        Str.german = german
        states().forEachIndexed { i, state ->
            paparazzi.snapshot("s$i") {
                SetupTheme { SetupScreen(state, {}, {}, {}, {}, {}) }
            }
        }
        if (!System.getProperty("paparazzi.test.record").toBoolean()) return
        val docs = File(System.getProperty("gimbo.docs") ?: return)
        val out = File(docs, file).apply { parentFile?.mkdirs() }
        ImageIO.write(combine(shots.values.toList()), "PNG", out)
        println("Screenshot geschrieben: $out")
    }

    // Drei Handys nebeneinander auf dunklem Grund, mit runden Ecken
    private fun combine(images: List<BufferedImage>): BufferedImage {
        val scale = 0.42
        val w = (images[0].width * scale).toInt()
        val h = (images[0].height * scale).toInt()
        val gap = 48
        val pad = 56
        val result = BufferedImage(pad * 2 + images.size * w + (images.size - 1) * gap, pad * 2 + h, BufferedImage.TYPE_INT_ARGB)
        val g = result.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.color = Color(0x0C, 0x0F, 0x27)
        g.fillRoundRect(0, 0, result.width, result.height, 64, 64)
        images.forEachIndexed { i, img ->
            val x = pad + i * (w + gap)
            val shape = RoundRectangle2D.Float(x.toFloat(), pad.toFloat(), w.toFloat(), h.toFloat(), 56f, 56f)
            g.clip = shape
            g.drawImage(img, x, pad, w, h, null)
            g.clip = null
            g.color = Color(255, 255, 255, 40)
            g.draw(shape)
        }
        g.dispose()
        return result
    }
}
