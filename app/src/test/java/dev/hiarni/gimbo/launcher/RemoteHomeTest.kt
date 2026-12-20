package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteHomeTest {
    private val key = "bridge-key"
    private val n = "nonce-1"

    @Test fun unpairedNeedsKey() {
        assertTrue(RemoteHome.accepts(null, key, "", n))
        assertFalse(RemoteHome.accepts(null, "", "", n))
        assertFalse(RemoteHome.accepts(null, "", RemoteHome.sign(key, n), n))
    }

    @Test fun pairedKeyOrSignature() {
        assertTrue(RemoteHome.accepts(key, key, "", n))
        assertFalse(RemoteHome.accepts(key, "other", "", n))
        assertTrue(RemoteHome.accepts(key, "", RemoteHome.sign(key, n), n))
        assertFalse(RemoteHome.accepts(key, "", RemoteHome.sign(key, n), "nonce-2"))
        assertFalse(RemoteHome.accepts(key, "", RemoteHome.sign("other", n), n))
        assertFalse(RemoteHome.accepts(key, "", "", ""))
    }

    // Alte, mitgeschnittene Befehle: nur 10 Minuten gültig; ohne Zeit nur, bis die Brücke einmal Zeit geschickt hat
    @Test fun replayWindow() {
        val now = 1_765_800_000_000L
        assertTrue(RemoteHome.fresh("1765800000.abc", now, strict = true))
        assertTrue(RemoteHome.fresh("1765799500.abc", now, strict = true))
        assertFalse(RemoteHome.fresh("1765799000.abc", now, strict = true))   // 1000 s alt
        assertFalse(RemoteHome.fresh("1765801000.abc", now, strict = true))   // Uhr weit vorne
        assertTrue(RemoteHome.fresh("0c9d6c1e-uuid", now, strict = false))    // ältere Brücke ohne Zeit
        assertFalse(RemoteHome.fresh("0c9d6c1e-uuid", now, strict = true))
    }

    // Muss zu Bridge.sign passen (HMAC-SHA256, hex): bekannter Wert
    @Test fun signIsHmacSha256Hex() {
        assertEquals(
            "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
            RemoteHome.sign("key", "The quick brown fox jumps over the lazy dog"),
        )
    }
}
