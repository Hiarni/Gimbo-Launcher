package dev.hiarni.gimbo.bridge

import android.app.Activity
import android.content.Intent
import android.os.Bundle

// Kachel „Fire TV Stick“ auf der Startseite des Fernsehers: schaltet direkt auf den HDMI-Eingang des Sticks.
// Ist noch kein Eingang gewählt, öffnet sich die Einrichtung der Brücke.
class StickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Noch kein Eingang gewählt: den mit dem Fire TV selbst suchen, sonst die Einrichtung öffnen
        if (Bridge.config(this).inputId == null) Bridge.findStickInput(this)?.let { Bridge.setInput(this, it) }
        if (!Bridge.openInput(this)) {
            startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        finish()
    }
}
