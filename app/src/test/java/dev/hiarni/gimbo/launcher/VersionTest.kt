package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Entscheidet über jedes Update (eigenes und fremde Apps): installiert, dann neueste
class VersionTest {
    @Test fun newer() {
        assertTrue(AppUpdates.isNewer("2.0.9", "2.0.10"))
        assertTrue(AppUpdates.isNewer("0.20.1", "v0.20.2"))
        assertTrue(AppUpdates.isNewer("32.80", "32.86s"))      // SmartTube stabil
        assertTrue(AppUpdates.isNewer("1.1-beta2", "1.1"))     // fertige Version nach der Vorabversion
        assertTrue(AppUpdates.isNewer("1.1-beta1", "1.1-beta2"))
    }

    @Test fun notNewer() {
        assertFalse(AppUpdates.isNewer("2.0.10", "2.0.9"))
        assertFalse(AppUpdates.isNewer("1.0", "1.0.0"))
        assertFalse(AppUpdates.isNewer("1.1", "1.1-beta2"))
        assertFalse(AppUpdates.isNewer("2.0.8", "2.0.8"))
        // Unlesbar gilt nie als neuer, sonst käme das Update im Kreis
        assertFalse(AppUpdates.isNewer("", "2.0"))
        assertFalse(AppUpdates.isNewer("2.0", "kaputt"))
    }
}
