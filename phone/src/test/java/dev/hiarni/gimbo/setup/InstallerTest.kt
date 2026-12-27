package dev.hiarni.gimbo.setup

import dadb.AdbKeyPair
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64

class InstallerTest {
    // Entscheidet, ob installiert wird (sonst lehnt pm install ein Downgrade ab)
    @Test fun versions() {
        assertTrue(Installer.isNewer("2.0.10", "2.0.9"))
        assertTrue(Installer.isNewer("2.1", "2.0.9"))
        assertFalse(Installer.isNewer("2.0.9", "2.0.10"))
        assertFalse(Installer.isNewer("2.0", "2.0.0"))
    }

    // Der selbst geschriebene ADB-Schlüssel muss genau das Format haben, das ADB (hier dadb) erzeugt,
    // sonst kann ihn kein Fernseher zulassen
    @Test fun adbKeyFormat() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        try {
            val priv = File(dir, "adbkey")
            val pub = File(dir, "adbkey.pub")
            AdbKeyPair.generate(priv, pub)
            val pem = priv.readText().lines().filter { it.isNotBlank() && !it.startsWith("-----") }.joinToString("")
            val rsa = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)))
            val public = Adb.publicOf(rsa)
            val expected = pub.readText().trim().substringBefore(' ')
            assertEquals(expected, Base64.getEncoder().encodeToString(Adb.adbPublicKey(public)))
        } finally {
            dir.deleteRecursively()
        }
    }

    // Vor dem Deinstallieren zählt nur ein klares „ok“, keine Fehlermeldung
    @Test fun backupOnlyWithOk() {
        assertTrue(Installer.backupFound("ok\r\n"))
        assertFalse(Installer.backupFound(""))
        assertFalse(Installer.backupFound("error: device offline"))
        assertFalse(Installer.backupFound("sh: stat: not found\n"))
    }

    @Test fun brokenConnectionFailsRunningStep() {
        val steps = listOf(Step("a", StepState.Done), Step("b", StepState.Running), Step("c"))
        assertEquals(listOf(StepState.Done, StepState.Failed, StepState.Waiting), failRunning(steps).map { it.state })
    }

    // Eine alte, echt signierte APK darf nicht als neue Version durchgehen
    @Test fun onlyTheReleasedVersion() {
        assertTrue(Installer.rightVersion("2.4.1", "2.4.1"))
        assertFalse(Installer.rightVersion("2.3.0", "2.4.1"))
        assertFalse(Installer.rightVersion(null, "2.4.1"))
        assertTrue(Installer.rightVersion("1.14", null))
    }

    @Test fun gitHubLimit() {
        assertTrue(Installer.httpError(403) is Installer.RateLimited)
        assertTrue(Installer.httpError(429) is Installer.RateLimited)
        assertFalse(Installer.httpError(500) is Installer.RateLimited)
    }

    // Nur Dateien mit gültiger Gimbo-Signatur über genau ihre Prüfsumme werden installiert
    @Test fun gimboSignatur() {
        val b64: (String) -> ByteArray = { Base64.getDecoder().decode(it) }
        val gen = { KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair() }
        val k = gen()
        val pub = Base64.getEncoder().encodeToString(k.public.encoded)
        fun sig(key: java.security.KeyPair, name: String, sha: String) = name + " " + Base64.getEncoder().encodeToString(
            Signature.getInstance("SHA256withECDSAinP1363Format").run { initSign(key.private); update("$name\n$sha".toByteArray()); sign() },
        )
        val sha = "c".repeat(64)
        val apk = "Gimbo-TV-Home-Bridge.apk"
        val notes = { line: String -> "Text\n\n<!-- gimbo-signature\n$line\n-->\n" }
        repeat(30) { assertTrue(Installer.signed(notes(sig(k, apk, sha)), apk, sha, pub, b64)) }
        assertFalse("fehlt", Installer.signed("Text", apk, sha, pub, b64))
        assertFalse("andere Datei", Installer.signed(notes(sig(k, "Gimbo-Launcher.apk", sha)), apk, sha, pub, b64))
        assertFalse("andere Prüfsumme", Installer.signed(notes(sig(k, apk, sha)), apk, "d".repeat(64), pub, b64))
        assertFalse("fremder Schlüssel", Installer.signed(notes(sig(gen(), apk, sha)), apk, sha, pub, b64))
        // Der eingebaute Schlüssel ist ein gültiger P-256-Schlüssel
        assertEquals("EC", KeyFactory.getInstance("EC").generatePublic(java.security.spec.X509EncodedKeySpec(b64(Installer.RELEASE_KEY))).algorithm)
    }
}
