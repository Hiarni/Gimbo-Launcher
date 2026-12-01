package dev.hiarni.gimbo.launcher.ui

import dev.hiarni.gimbo.launcher.HdmiInput
import dev.hiarni.gimbo.launcher.InstalledApp

// Release: die Screenshot-Haken (siehe src/debug) sind feste Standardwerte, R8 faltet die Abfragen weg
object Shot {
    val sheets: List<String> get() = emptyList()
    val shelfFocus: Boolean get() = false
    val focusTile: String? get() = null
    val focusItem: String? get() = null
    val now: Long? get() = null
    val apps: List<InstalledApp>? get() = null
    val allInstalled: Boolean get() = false
    val appMenu: String? get() = null
    val ambient: Boolean get() = false
    val inputs: List<HdmiInput>? get() = null
}
