package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Dateinamen und Versionen wie in den echten Releases (Stand Dezember 2026)
class AppUpdatesTest {
    private fun assets(vararg names: String) = names.map { AppUpdates.Asset(it, it, 1) }

    @Test fun wholphin() {
        val files = assets(
            "Wholphin-arm64-v8a.apk", "Wholphin-armeabi-v7a.apk", "Wholphin-default-release-1.1.2-0-gc530f5c5-63-arm64-v8a.apk",
            "Wholphin-default-release-1.1.2-0-gc530f5c5-63.apk", "Wholphin-x86_64.apk",
        )
        // Fire TV Stick: 32-Bit-System, 64-Bit-Geräte nehmen die erste passende
        assertEquals("Wholphin-armeabi-v7a.apk", AppUpdates.wholphinAsset(files, listOf("armeabi-v7a", "armeabi"))?.name)
        assertEquals("Wholphin-arm64-v8a.apk", AppUpdates.wholphinAsset(files, listOf("arm64-v8a", "armeabi-v7a"))?.name)
        assertNull(AppUpdates.wholphinAsset(files, listOf("mips")))
        assertFalse(AppUpdates.isNewer("1.1.2-0-gc530f5c5", "1.1.2"))
        assertTrue(AppUpdates.isNewer("1.1.2-0-gc530f5c5", "1.1.3"))
        assertEquals("1.1.2", AppUpdates.shortVersion("1.1.2-0-gc530f5c5"))
        assertEquals("32.99", AppUpdates.shortVersion("32.99"))
    }

    @Test fun moonlight() {
        val k = AppUpdates.known.single { it.pkg == "com.limelight" }
        assertEquals("app-nonRoot-release.apk", k.pick(assets("app-root-release.apk", "app-nonRoot-release.apk"))?.name)
        assertFalse(AppUpdates.isNewer("12.2", k.version("v12.2")))
        assertTrue(AppUpdates.isNewer("12.1", k.version("v12.2")))
    }

    // Nach einer geglückten Suche schlägt die nächste fehl: der Fehler muss zu sehen sein, nicht „Alles aktuell“
    @Test fun checkErrorBeforeUpToDate() {
        assertEquals("Fehler", AppUpdates.checkText("Fehler", last = 1L, open = 0))
        assertEquals(tr("Alles aktuell", "All up to date"), AppUpdates.checkText(null, last = 1L, open = 0))
        assertNull(AppUpdates.checkText(null, last = 0L, open = 0))
        assertNull(AppUpdates.checkText(null, last = 1L, open = 2))
    }

    // Wechsel zur GitHub-Version: alte App entfernt, neue noch nicht installiert – der Eintrag muss zum Wiederholen stehen bleiben
    @Test fun removedAppStaysInList() {
        val u = AppUpdate("org.jellyfin.androidtv", "Jellyfin", "0.19.0", "0.20.2", "https://example.org/a.apk", 1, "jellyfin/jellyfin-androidtv")
        assertEquals(true, AppUpdates.stillOpen(u, installed = null, removed = true, foreign = false)?.switch)
        assertNull("vom Nutzer selbst entfernt", AppUpdates.stillOpen(u, installed = null, removed = false, foreign = false))
        assertEquals("0.20.1", AppUpdates.stillOpen(u, installed = "0.20.1", removed = false, foreign = false)?.installedVersion)
        assertNull("schon aktuell", AppUpdates.stillOpen(u, installed = "0.20.2", removed = false, foreign = true))
    }

    @Test fun supportedNamesEachAppOnce() {
        assertEquals("SmartTube, Jellyfin, Ephyro, Wholphin, Moonlight", AppUpdates.supported)
    }
}
