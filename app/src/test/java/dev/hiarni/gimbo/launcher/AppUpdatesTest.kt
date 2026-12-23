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

    @Test fun supportedNamesEachAppOnce() {
        assertEquals("SmartTube, Jellyfin, Ephyro, Wholphin, Moonlight", AppUpdates.supported)
    }
}
