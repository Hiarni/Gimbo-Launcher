package dev.hiarni.gimbo.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigTest {
    @Test fun roundCornersSurviveSaving() {
        // Kacheln und Cover unabhängig voneinander
        for (tiles in listOf(true, false)) for (covers in listOf(true, false)) {
            val c = TileStore.fromJson(TileStore.toJson(LauncherConfig(tiles = emptyList(), roundTiles = tiles, roundCovers = covers)))
            assertEquals(tiles to covers, c.roundTiles to c.roundCovers)
        }
        // Einstellungen aus älteren Versionen kennen den Wert nicht: es bleibt rund
        val old = org.json.JSONObject(TileStore.toJson(LauncherConfig(tiles = emptyList(), roundTiles = false, roundCovers = false)))
            .apply { remove("roundTiles"); remove("roundCovers") }.toString()
        assertTrue(TileStore.fromJson(old).run { roundTiles && roundCovers })
    }
}
