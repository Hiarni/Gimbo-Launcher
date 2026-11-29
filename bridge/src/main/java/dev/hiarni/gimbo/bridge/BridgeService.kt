package dev.hiarni.gimbo.bridge

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

// Fängt Home ab, solange der Fernseher den gewählten Eingang zeigt, und schickt sie an Gimbo auf dem Stick.
// Zweimal schnell Home öffnet die Startseite des Fernsehers. Überall sonst bleibt Home unverändert.
class BridgeService : AccessibilityService() {
    @Volatile private var foreground: ComponentName? = null
    private var lastHome = 0L
    private val activities = HashMap<ComponentName, Boolean>()
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onServiceConnected() {
        InputWatch.start(this)
    }

    override fun onDestroy() {
        InputWatch.stop()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        val component = ComponentName(pkg, cls)
        // Nur echte Activities zählen, keine Dialoge, Einblendungen oder Lautstärke-Anzeigen
        val isActivity = activities.getOrPut(component) {
            runCatching { packageManager.getActivityInfo(component, 0); true }.getOrDefault(false)
        }
        if (isActivity) foreground = component
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME || !forwarding()) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val now = SystemClock.uptimeMillis()
            if (now - lastHome < DOUBLE_PRESS_MS) {
                lastHome = 0L
                performGlobalAction(GLOBAL_ACTION_HOME)
            } else {
                lastHome = now
                // Antwortet der Stick nicht (aus, WLAN weg, Gimbo ohne Home-Taste): doch die Startseite des Fernsehers
                Bridge.sendHome(this) { ok -> if (!ok) main.post { performGlobalAction(GLOBAL_ACTION_HOME) } }
            }
        }
        return true
    }

    private fun forwarding(): Boolean {
        val cfg = Bridge.config(this)
        val input = cfg.inputId ?: return false
        if (cfg.targetId == null) return false
        val viewer = Bridge.viewer(this, input) ?: return false
        // Protokoll-Recht erst nach dem Start des Dienstes vergeben: Eingangserkennung jetzt starten
        InputWatch.start(this)
        val current = InputWatch.current
        val fg = foreground
        // Direkt nach dem Start des Dienstes (z. B. nach dem Einschalten) ist das Fenster noch unbekannt: dann zählt der Eingang
        if (fg == null) return current != null && Bridge.sameInput(this, current, input)
        if (fg != viewer) return false
        // Ohne Protokoll-Recht ist der Eingang unbekannt: dann gilt jeder Eingang in der Fernseher-App
        return current == null || Bridge.sameInput(this, current, input)
    }

    override fun onInterrupt() {}

    companion object {
        private const val DOUBLE_PRESS_MS = 450L
    }
}
