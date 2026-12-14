package dev.hiarni.gimbo.setup

import dadb.AdbKeyPair
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

// Handtest gegen ein echtes Gerät, ohne Oberfläche: derselbe Ablauf wie in der App (erkennen, per nc übertragen,
// installieren, Freigaben, kompilieren, prüfen). Läuft nur mit Ziel und APK, die ADB-Schlüssel des PCs gelten dabei:
//   adb disconnect <IP>   (Fire OS erlaubt nur eine ADB-Verbindung)
//   ./gradlew :phone:testDebugUnitTest --tests '*DeviceTest*' -Pgimbo.tv=<IP> -Pgimbo.apk=<Pfad zur Launcher-APK>
class DeviceTest {
    @Test fun setUpLauncher() {
        val ip = System.getProperty("gimbo.tv").orEmpty()
        val apk = File(System.getProperty("gimbo.apk").orEmpty())
        assumeTrue(ip.isNotEmpty() && apk.isFile)
        val home = File(System.getProperty("user.home"), ".android")
        val keys = AdbKeyPair.read(File(home, "adbkey"), File(home, "adbkey.pub"))
        TvAdb.connect(ip, 5555, keys, connectMs = 4_000, authMs = 30_000, readMs = 10 * 60_000).use { adb ->
            val tv = Installer.identify(ip, adb)
            println("Gerät: ${tv.name} · ${tv.kind} · API ${tv.sdk}")
            assertTrue("kein Fire TV", tv.kind == Installer.Kind.Launcher)
            Installer.log = { println("  $it") }
            val t0 = System.currentTimeMillis()
            assertTrue("Installation fehlgeschlagen", Installer.install(tv, apk, Installer.LAUNCHER, needsBackup = true) == Installer.Result.Ok)
            println("Installiert in ${(System.currentTimeMillis() - t0) / 1000} s, Version ${Installer.installedVersion(tv, Installer.LAUNCHER)}")
            Installer.grantLauncher(tv)
            Installer.compile(tv, Installer.LAUNCHER)
            Installer.startLauncher(tv)
            val checks = Installer.verifyLauncher(tv)
            checks.forEach { println("  ${if (it.ok) "OK" else "FEHLT"}  ${it.label}") }
            assertTrue(checks.all { it.ok })
            adb.close()
            // Nach close() darf nichts still neu verbinden
            assertTrue(runCatching { adb.shell("true") }.isFailure)
        }
    }
}
