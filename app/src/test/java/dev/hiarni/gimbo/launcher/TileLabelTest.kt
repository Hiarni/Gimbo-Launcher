package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TileLabelTest {
    @Test fun relabelOnAppChange() {
        // Name der App: wird zum Namen der neuen App
        assertEquals("Prime Video", TileStore.relabel("Netflix", "Netflix", "Prime Video", builtIn = false))
        // Selbst gewählter Name bleibt
        assertEquals("Filme", TileStore.relabel("Filme", "Netflix", "Prime Video", builtIn = false))
        // Alte App deinstalliert: kein Vergleich möglich, neuer Name
        assertEquals("Prime Video", TileStore.relabel("Netflix", null, "Prime Video", builtIn = false))
        // Kachel mit eigener Grafik nimmt immer den neuen Namen
        assertEquals("SmartTube", TileStore.relabel("Jellyfin", "Mein Jellyfin", "SmartTube", builtIn = true))
    }
}
