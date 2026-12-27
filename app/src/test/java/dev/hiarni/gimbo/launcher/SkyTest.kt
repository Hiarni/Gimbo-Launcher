package dev.hiarni.gimbo.launcher

import dev.hiarni.gimbo.launcher.ui.Daytime
import dev.hiarni.gimbo.launcher.ui.flicker
import dev.hiarni.gimbo.launcher.ui.jumpTo
import dev.hiarni.gimbo.launcher.ui.minutesOf
import dev.hiarni.gimbo.launcher.ui.radarTitle
import dev.hiarni.gimbo.launcher.ui.rainLine
import dev.hiarni.gimbo.launcher.ui.wordTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SkyTest {
    private fun utc(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0) =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m, d, h, min) }

    // Wetter-Ort mit Auf- und Untergang in seiner Ortszeit und seinem Versatz zu UTC
    private fun weather(rise: String, set: String, offsetHours: Int) = Weather(
        5, 0, true, listOf(DayForecast("", 0, 9, 1, sunrise = rise, sunset = set)), 0L, utcOffsetMs = offsetHours * 3_600_000L,
    )

    // Umschalter: die verborgene Reihe ist nicht ausgelegt; der Weg nach unten darf dort nicht ewig warten
    @Test fun jumpToHiddenRowReturns() = kotlinx.coroutines.runBlocking {
        kotlinx.coroutines.withTimeout(2_000) { androidx.compose.foundation.lazy.LazyListState().jumpTo(0) }
    }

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

    @Test fun noJumpAtMidnightAfterLateSunset() {
        // Helsinki im Juni: Untergang 22:50, um 23:59 muss der Himmel schon (fast) Nacht sein wie um 0:00
        val late = weather("03:55", "22:50", 0)
        val before = Daytime.scene(late, utc(2026, Calendar.JUNE, 21, 23, 59))
        val after = Daytime.scene(late, utc(2026, Calendar.JUNE, 22, 0, 0))
        assertEquals(after.stars, before.stars, 0.05f)
        assertEquals(after.top.red, before.top.red, 0.02f)
    }

    // Trondheim und Reykjavík im Juni: um 20 Uhr ist es noch hell, und um Mitternacht springt nichts
    @Test fun nordicSummerStaysBright() {
        for ((rise, set) in listOf("03:02" to "23:37", "02:55" to "00:03", "01:30" to "23:10")) {
            val w = weather(rise, set, 0)
            val evening = utc(2026, Calendar.JUNE, 21, 20)
            assertTrue("$rise–$set", Daytime.sunProgress(w, evening) != null)
            assertNull(Daytime.nightProgress(w, evening))
            assertEquals(0f, Daytime.scene(w, evening).stars, 0f)
            val before = Daytime.scene(w, utc(2026, Calendar.JUNE, 21, 23, 59))
            val after = Daytime.scene(w, utc(2026, Calendar.JUNE, 22, 0, 0))
            assertEquals(after.stars, before.stars, 0.05f)
        }
    }

    // Tromsø Ende November: die Sonne ist nur 2,5 Stunden da, um 16 Uhr ist Nacht
    @Test fun shortNordicWinterDay() {
        val w = weather("10:15", "12:45", 0)
        val noon = utc(2026, Calendar.NOVEMBER, 24, 11, 30)
        val later = utc(2026, Calendar.NOVEMBER, 24, 16)
        assertEquals(0.5f, Daytime.sunProgress(w, noon)!!, 0.01f)
        assertNull(Daytime.sunProgress(w, later))
        assertEquals(1f, Daytime.scene(w, later).stars, 0.01f)
    }

    @Test fun snowIsNotCalledRain() {
        fun hour(label: String, code: Int, chance: Int) = HourForecast(label, code, -4, chance, 0f, true)
        val now = Weather(-4, 73, true, emptyList(), 0L, allHours = listOf(hour("14", 73, 80), hour("18", 3, 0)))
        val later = Weather(-4, 3, true, emptyList(), 0L, allHours = listOf(hour("14", 3, 0), hour("15", 73, 80)))
        val rain = Weather(4, 3, true, emptyList(), 0L, allHours = listOf(hour("14", 3, 0), hour("15", 61, 80)))
        try {
            I18n.apply(AppLanguage.Deutsch)
            assertEquals("Schnee, ab 18 Uhr trocken", now.radarTitle())
            assertEquals("Schnee ab 15 Uhr", later.radarTitle())
            assertEquals("Schnee ab 15 Uhr", later.rainLine())
            assertEquals("Regen ab 15 Uhr", rain.radarTitle())
            // Es schneit jetzt und in allen Stunden danach
            val steady = now.copy(allHours = List(3) { hour("${14 + it}", 73, 90) })
            assertEquals("Schnee in den nächsten Stunden", steady.rainLine())
        } finally {
            I18n.apply(AppLanguage.System)
        }
    }

    @Test fun sunrisePerPlaceClock() {
        assertEquals(432, minutesOf("07:12"))
        assertNull(minutesOf(null))
        // London (UTC+0), Sonne 08:00–16:00: um 12:00 UTC steht sie genau in der Mitte, egal welche Zone das Gerät hat
        val london = weather("08:00", "16:00", 0)
        val noon = utc(2026, Calendar.DECEMBER, 15, 12)
        val before = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Vienna"))
            assertEquals(0.5f, Daytime.sunProgress(london, noon)!!, 0.01f)
            // 17:00 UTC: in London schon Nacht
            assertNull(Daytime.sunProgress(london, utc(2026, Calendar.DECEMBER, 15, 17)))
            assertEquals(0.0625f, Daytime.nightProgress(london, utc(2026, Calendar.DECEMBER, 15, 17))!!, 0.01f)
        } finally {
            TimeZone.setDefault(before)
        }
    }

    @Test fun wordClock() {
        try {
            I18n.apply(AppLanguage.Deutsch)
            assertEquals("es ist fünf vor halb vier", wordTime(15, 25).text)
            assertEquals("es ist halb vier", wordTime(15, 30).text)
            assertEquals("es ist fünf nach halb vier", wordTime(15, 34).text)
            assertEquals("es ist ein Uhr", wordTime(0, 58).text)
            I18n.apply(AppLanguage.English)
            assertEquals("it is quarter to four", wordTime(15, 45).text)
        } finally {
            I18n.apply(AppLanguage.System)
        }
    }

    @Test fun clockZone() {
        // Werks-Rücksprung erkannt: System New York, eingestellt war Wien
        assertEquals("Europe/Vienna", ClockZone.pick("America/New_York", "Europe/Vienna") { "Europe/Vienna" })
        // Wirklich in New York: bleibt
        assertEquals("America/New_York", ClockZone.pick("America/New_York", "Europe/Vienna") { "America/New_York" })
        assertEquals("America/New_York", ClockZone.pick("America/New_York", "Europe/Vienna") { null })
        // UTC ohne Eintrag gilt als Werkseinstellung
        assertEquals("Europe/Vienna", ClockZone.pick("UTC", "Europe/Vienna") { null })
        // Echte Zone oder kein Wetter-Ort: nie umstellen
        assertEquals("Europe/Berlin", ClockZone.pick("Europe/Berlin", "Europe/Vienna") { error("nicht lesen") })
        assertEquals("UTC", ClockZone.pick("UTC", null) { error("nicht lesen") })
    }

    @Test fun homeButtonLines() {
        val own = "dev.hiarni.gimbo.launcher"
        val settings = setOf(10042)
        val home = "START u0 {act=android.intent.action.MAIN cat=[android.intent.category.HOME] flg=0x10200000 cmp=com.amazon.tv.launcher/.ui.HomeActivity_vNext}"
        assertEquals(HomeStart.Instant, homeStart("$home from uid 1000", own, settings))   // Fire OS 7
        assertEquals(HomeStart.Instant, homeStart("$home from uid 0", own, settings))      // Fire OS 8
        assertEquals(HomeStart.Instant, homeStart(home, own, settings))                    // Fire OS 5/6 ohne uid
        assertEquals(HomeStart.Settings, homeStart("$home from uid 10042", own, settings))
        assertEquals(HomeStart.Pending, homeStart("$home from uid 10117", own, settings))
        // Gimbo selbst und andere Apps lösen nichts aus
        assertEquals(HomeStart.None, homeStart("$home from uid 10117 pkg=$own", own, settings))
        assertEquals(
            HomeStart.None,
            homeStart("START u0 {act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] cmp=org.jellyfin.androidtv/.ui.startup.StartupActivity} from uid 10117", own, settings),
        )
    }
}
