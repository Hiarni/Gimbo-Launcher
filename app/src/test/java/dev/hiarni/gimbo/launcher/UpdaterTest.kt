package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

class UpdaterTest {
    private val b64: (String) -> ByteArray = { Base64.getDecoder().decode(it) }

    private fun keys(): KeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    /** Wie das Signier-Werkzeug am PC (.NET): Signatur als r||s, nicht DER. */
    private fun sig(k: KeyPair, name: String, sha: String) = name + " " + Base64.getEncoder().encodeToString(
        Signature.getInstance("SHA256withECDSAinP1363Format").run { initSign(k.private); update("$name\n$sha".toByteArray()); sign() },
    )

    @Test fun nurSigniertePaketeDieserVersion() {
        val k = keys()
        val pub = Base64.getEncoder().encodeToString(k.public.encoded)
        val sha = "a".repeat(64)
        val apk = "Gimbo-Launcher-v9.9.9.apk"
        val block = { line: String -> "Notizen\n\n<!-- gimbo-signature\n$line\n-->\n" }
        // viele Signaturen, damit auch r oder s mit führender 0 bzw. gesetztem Vorzeichenbit vorkommen
        repeat(40) { assertTrue(Updater.trusted("v9.9.9", apk, sha, block(sig(k, apk, sha)), pub, b64)) }
        assertFalse("fehlt", Updater.trusted("v9.9.9", apk, sha, "Notizen", pub, b64))
        assertFalse("ohne Prüfsumme", Updater.trusted("v9.9.9", apk, null, block(sig(k, apk, sha)), pub, b64))
        assertFalse("andere Prüfsumme", Updater.trusted("v9.9.9", apk, sha, block(sig(k, apk, "b".repeat(64))), pub, b64))
        assertFalse("fremder Schlüssel", Updater.trusted("v9.9.9", apk, sha, block(sig(keys(), apk, sha)), pub, b64))
        val alt = "Gimbo-Launcher-v1.0.0.apk"
        assertFalse("altes Paket", Updater.trusted("v9.9.9", alt, sha, block(sig(k, alt, sha)), pub, b64))
        assertFalse("Unsinn", Updater.trusted("v9.9.9", apk, sha, block("$apk AAAA"), pub, b64))
    }

    // Der eingebaute Schlüssel ist ein gültiger P-256-Schlüssel (sonst schlüge jede Prüfung still fehl)
    @Test fun eingebauterSchluessel() {
        val key = java.security.KeyFactory.getInstance("EC").generatePublic(java.security.spec.X509EncodedKeySpec(b64(Updater.RELEASE_KEY)))
        assertTrue(key.algorithm == "EC")
    }

    // GitHub-Sperre: gilt bis zu ihrem Ende, aber nicht ewig, wenn die Uhr zurückgestellt wurde
    @Test fun githubLimit() {
        val now = 1_000_000_000_000L
        assertTrue(AppUpdates.limited(now + 60_000, now))
        assertFalse("abgelaufen", AppUpdates.limited(now - 1, now))
        assertFalse("Uhr zurückgestellt", AppUpdates.limited(now + 30L * 24 * 60 * 60 * 1000, now))
    }
}
