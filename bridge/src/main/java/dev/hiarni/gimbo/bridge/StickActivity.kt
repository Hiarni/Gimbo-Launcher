package dev.hiarni.gimbo.bridge

import android.app.Activity
import android.content.Intent
import android.os.Bundle

// Kachel „Fire TV Stick“ auf der Startseite des Fernsehers: schaltet direkt auf den HDMI-Eingang des Sticks.
// Ist noch kein Eingang gewählt, öffnet sich die Einrichtung der Brücke.
class StickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Bridge.openInput(this)) {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        finish()
    }
}
