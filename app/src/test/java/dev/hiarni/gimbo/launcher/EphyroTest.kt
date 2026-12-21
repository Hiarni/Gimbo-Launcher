package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

// Ephyro steht als eigene Quelle neben Jellyfin, ohne an Jellyfin etwas zu ändern
class EphyroTest {
    private fun item(source: Source, ref: String = "x") = MediaItem("i", "t", "s", 0f, null, null, source, ref)

    @Test fun orderPutsEphyroBelowJellyfin() {
        // Stand vor Ephyro: Ephyro kommt direkt unter Jellyfin und „Neu hinzugefügt“, nicht ans Ende
        val old = listOf(Source.Plex, Source.Jellyfin, Source.Latest, Source.Emby, Source.Kodi, Source.Recent)
        assertEquals(
            listOf(Source.Plex, Source.Jellyfin, Source.Latest, Source.Ephyro, Source.Emby, Source.Kodi, Source.Recent),
            Source.completeOrder(old),
        )
        // Sehr alter Stand ohne „Neu hinzugefügt“
        assertEquals(
            listOf(Source.Jellyfin, Source.Latest, Source.Ephyro, Source.Plex, Source.Emby, Source.Kodi, Source.Recent),
            Source.completeOrder(listOf(Source.Jellyfin, Source.Plex, Source.Emby, Source.Kodi, Source.Recent)),
        )
        // Selbst verschobenes Ephyro bleibt, wo es ist
        val moved = listOf(Source.Ephyro, Source.Jellyfin, Source.Latest, Source.Plex, Source.Emby, Source.Kodi, Source.Recent)
        assertEquals(moved, Source.completeOrder(moved))
        assertEquals(Source.DefaultOrder, Source.completeOrder(emptyList()))
    }

    @Test fun latestOpensOnItsServer() {
        assertEquals(Source.Jellyfin, item(Source.Latest, Source.Jellyfin.name).server)
        assertEquals(Source.Ephyro, item(Source.Latest, Source.Ephyro.name).server)
        assertEquals(Source.Emby, item(Source.Latest, Source.Emby.name).server)
        assertEquals(Source.Ephyro, item(Source.Ephyro).server)
        assertEquals(Source.Jellyfin, item(Source.Jellyfin).server)
    }

    @Test fun updatesFromGitHub() {
        val k = AppUpdates.known.single { it.pkg == "dev.hiarni.ephyro" }
        assertEquals("Hiarni/Ephyro", k.repo)
        val assets = listOf(AppUpdates.Asset("Ephyro-v0.4.0.apk", "a", 1), AppUpdates.Asset("Ephyro.apk", "b", 1))
        assertEquals("Ephyro.apk", k.pick(assets)?.name)
        assertEquals("0.4.0", k.version("v0.4.0"))
    }

    @Test fun ownTileArt() {
        assertEquals("ephyro", BuiltIn.artKey("dev.hiarni.ephyro"))
        assertEquals("jellyfin", BuiltIn.artKey("org.jellyfin.androidtv"))
        assertFalse("dev.hiarni.ephyro" in BuiltIn.jellyfin)
    }
}
