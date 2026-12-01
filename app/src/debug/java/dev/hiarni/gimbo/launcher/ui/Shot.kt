package dev.hiarni.gimbo.launcher.ui

import dev.hiarni.gimbo.launcher.HdmiInput
import dev.hiarni.gimbo.launcher.InstalledApp

// Haken für die Screenshot-Tests (app/src/test, Paparazzi): Seiten, Fokus, Uhrzeit, Apps und HDMI-Eingänge vorgeben.
// Nur im Debug-Build veränderbar, im Release gibt es dieselben Namen als feste Werte (src/release).
// Die Standardwerte ändern nichts am Verhalten der App.
object Shot {
    var sheets: List<String> = emptyList()
    var shelfFocus = false
    var focusTile: String? = null
    var focusItem: String? = null
    var now: Long? = null
    var apps: List<InstalledApp>? = null
    var allInstalled = false
    var appMenu: String? = null
    var ambient = false
    var inputs: List<HdmiInput>? = null
}
