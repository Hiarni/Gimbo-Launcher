package dev.hiarni.gimbo.launcher

import dev.hiarni.gimbo.launcher.ui.Daytime
import dev.hiarni.gimbo.launcher.ui.flicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SkyTest {
    private fun utc(y: Int, m: Int, d: Int) = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m, d, 12, 0) }

    @Test fun moonPhase() {
        assertEquals(0.5f, Daytime.moonPhase(utc(2026, Calendar.DECEMBER, 24)), 0.03f)   // Vollmond
        assertEquals(0f, Daytime.moonPhase(utc(2026, Calendar.DECEMBER, 9)), 0.03f)      // Neumond
    }

    @Test fun flickerIsShortAndRare() {
        assertEquals(1f, flicker(11f), 0.001f)
        assertTrue(flicker(11.35f) > 0.3f)   // Nachflackern
        assertEquals(0f, flicker(12f), 0f)
        // Höchstens knapp 3 % der Zeit hell
        val lit = (0 until 900).count { flicker(it / 10f) > 0.05f }
        assertTrue("lit=$lit", lit <= 27)
    }
}
