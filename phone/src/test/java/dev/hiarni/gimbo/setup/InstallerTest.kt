package dev.hiarni.gimbo.setup

import dadb.AdbKeyPair
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyFactory
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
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
        val dir = createTempDir()
        try {
            val priv = File(dir, "adbkey")
            val pub = File(dir, "adbkey.pub")
            AdbKeyPair.generate(priv, pub)
            val pem = priv.readText().lines().filter { it.isNotBlank() && !it.startsWith("-----") }.joinToString("")
            val rsa = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem))) as RSAPrivateCrtKey
            val public = KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(rsa.modulus, rsa.publicExponent)) as RSAPublicKey
            val expected = pub.readText().trim().substringBefore(' ')
            assertEquals(expected, Base64.getEncoder().encodeToString(Adb.adbPublicKey(public)))
        } finally {
            dir.deleteRecursively()
        }
    }
}
