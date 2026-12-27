package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

// Zerlegen von Eingaben und Serverantworten: kleine Funktionen, die bei einem Umbau leicht unbemerkt brechen
class ParserTest {
    @Test
    fun jellyfinAddress() {
        assertEquals("http://192.168.1.5:8096", Jellyfin.normalize("192.168.1.5"))
        assertEquals("http://host:8096/jf", Jellyfin.normalize("host/jf/"))
        assertEquals("http://host:9000", Jellyfin.normalize(" host:9000 "))
        assertEquals("http://h:1", Jellyfin.normalize("Http://h:1"))
        assertEquals("https://jf.example.org", Jellyfin.normalize("https://jf.example.org"))
        assertEquals("http://[fd00::5]:8096", Jellyfin.normalize("[fd00::5]"))
        assertEquals("http://[fd00::5]:8920", Jellyfin.normalize("[fd00::5]:8920"))
        assertEquals("http://[fd00::5]:8096/jf", Jellyfin.normalize("fd00::5/jf"))
    }

    @Test
    fun kodiAddress() {
        assertEquals("192.168.1.5" to 8080, Kodi.parseHost("http://192.168.1.5:8080/"))
        assertEquals("192.168.1.5" to null, Kodi.parseHost("192.168.1.5"))
        assertEquals("[fd00::5]" to null, Kodi.parseHost("fd00::5"))
        assertEquals("[fd00::5]" to 8080, Kodi.parseHost("[fd00::5]:8080"))
        assertEquals("192.168.1.5" to null, Kodi.parseHost("192.168.1.5:80800"))   // Tippfehler: Port aus dem Feld
    }

    @Test
    fun updateNotesPickLanguage() {
        val info = UpdateInfo("9.9.9", "", 0, "Text\n<!--\n- Folge S1 · F2 neu · Episode S1E2 new\n- Nur ein Text\n-->")
        try {
            I18n.apply(AppLanguage.Deutsch)
            assertEquals(listOf("Folge S1 · F2 neu", "Nur ein Text"), Updater.notesFor(info))
            I18n.apply(AppLanguage.English)
            assertEquals(listOf("Episode S1E2 new", "Nur ein Text"), Updater.notesFor(info))
        } finally {
            I18n.apply(AppLanguage.System)
        }
    }

    // Nacht der Zeitumstellung in Wien: auf 01:00 folgt 03:00; beide Stunden müssen genau eine Stunde auseinander liegen
    @Test
    fun weatherHoursAcrossClockChange() {
        val body = """
            {"timezone":"Europe/Vienna","utc_offset_seconds":7200,
             "current":{"temperature_2m":5,"weather_code":3,"is_day":0},
             "daily":{"time":["2026-03-29"],"weather_code":[3],"temperature_2m_max":[9],"temperature_2m_min":[1]},
             "hourly":{"time":["2026-03-29T01:00","2026-03-29T03:00"],"temperature_2m":[4,3],"weather_code":[3,3]}}
        """.trimIndent()
        val hours = WeatherRepository.parse(body, 1774742400000L + 2 * 3_600_000L, "test").allHours
        assertEquals(1774742400000L, hours[0].time)   // 2026-03-29 00:00 UTC = 01:00 Winterzeit
        assertEquals(1774742400000L + 3_600_000L, hours[1].time)   // 01:00 UTC = 03:00 Sommerzeit
        assertEquals("3", hours[1].label)
    }

    // Gerät kennt für den Ort eine veraltete Regel (hier: Wien im Sommer mit +1 statt +2 gemeldet): der gelieferte Versatz gilt
    @Test
    fun weatherHoursWithOutdatedZoneData() {
        val body = """
            {"timezone":"Europe/Vienna","utc_offset_seconds":3600,
             "current":{"temperature_2m":5,"weather_code":3,"is_day":1},
             "daily":{"time":["2026-07-01"],"weather_code":[3],"temperature_2m_max":[9],"temperature_2m_min":[1]},
             "hourly":{"time":["2026-07-01T12:00"],"temperature_2m":[4],"weather_code":[3]}}
        """.trimIndent()
        val noonUtc = 1782907200000L   // 2026-07-01 12:00 UTC
        assertEquals(noonUtc - 3_600_000L, WeatherRepository.parse(body, noonUtc, "test").allHours[0].time)
    }

    @Test fun kodiOnAnotherDevice() {
        val own = setOf("127.0.0.1", "192.168.1.20")
        assertEquals(true, Kodi.isOtherDevice("192.168.1.5", own))
        assertEquals(false, Kodi.isOtherDevice("192.168.1.20", own))
        assertEquals(false, Kodi.isOtherDevice("127.0.0.1", own))
        assertEquals(false, Kodi.isOtherDevice("localhost", own))
        // Nach dem Standby noch kein WLAN: nur die eigene Schleife ist da, Kodi liegt vielleicht hier
        assertEquals(false, Kodi.isOtherDevice("192.168.1.20", setOf("127.0.0.1", "::1", "fe80::1%wlan0")))
        assertEquals(false, Kodi.isOtherDevice("192.168.1.5", emptySet()))
    }

    @Test fun newestBackupFirst() {
        val dir = java.nio.file.Files.createTempDirectory("gimbo").toFile()
        fun file(name: String, age: Long) = java.io.File(dir, name).apply { writeText(name); setLastModified(1_700_000_000_000L - age) }
        val old = file("Gimbo-Launcher-Sicherung.json", 60_000)
        val new = file("Gimbo-Launcher-Sicherung (1).json", 0)
        file("anderes.json", 0)
        assertEquals(listOf(new, old), Backup.newestBackup(dir.listFiles()!!.toList() + old))
        assertEquals(new.name, Backup.readNewest(old))
        new.delete()
        assertEquals(old.name, Backup.readNewest(old))
        dir.deleteRecursively()
    }

    // Reykjavík im Juni: Aufgang 02:55, Untergang 00:03
    @Test fun sunsetAfterMidnight() {
        val rise = 2 * 60 + 55
        fun day(now: Int) = dev.hiarni.gimbo.launcher.ui.sunSpan(rise, 3, now).let { (set, n) -> n in rise..set }
        assertEquals(true, day(12 * 60))
        assertEquals(true, day(2))
        assertEquals(false, day(60))
        assertEquals(720 to 600, dev.hiarni.gimbo.launcher.ui.sunSpan(420, 720, 600))
    }

    // Plex-Konto nur abmelden, wenn plex.tv sicher sagt, dass der Zugang weg ist
    @Test fun plexSignOut() {
        assertEquals(true, Plex.signOutAfter(401, answered = true, known = false, reached = false))   // Zugriff entzogen
        assertEquals(true, Plex.signOutAfter(401, answered = true, known = true, reached = true))     // auch frisch abgelehnt
        assertEquals(false, Plex.signOutAfter(401, answered = true, known = true, reached = false))   // Server gerade nicht erreichbar
        assertEquals(false, Plex.signOutAfter(401, answered = false, known = false, reached = false)) // plex.tv weg
        assertEquals(false, Plex.signOutAfter(-1, answered = true, known = false, reached = false))   // Server aus
        assertEquals(false, Plex.signOutAfter(200, answered = true, known = true, reached = true))
    }
}
