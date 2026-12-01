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
    private var homeTaken = false
    private val activities = HashMap<ComponentName, Boolean>()
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    // Einschalten: Der Fernseher kommt meist auf seiner Startseite hoch. Dann auf den Eingang des Sticks schalten,
    // ein zweites Mal prüfen (die Startseite kann sich nach dem Aufwachen noch einmal nach vorne schieben).
    private val screenOn = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
            when (intent.action) {
                android.content.Intent.ACTION_SCREEN_ON -> switchToStick(booting = SystemClock.elapsedRealtime() < BOOT_WINDOW_MS)
                android.content.Intent.ACTION_SCREEN_OFF -> awake = 0L   // geplantes Umschalten verwerfen
            }
        }
    }
    private var awake = 0L

    override fun onServiceConnected() {
        InputWatch.start(this)
        // Beim Start nur den Eingang selbst wählen; den Stick im Netz wählt die Einrichtungsseite (sichtbar für dich),
        // sonst könnte ein anderer Stick im Haus, der zufällig als einziger wach ist, dauerhaft gewählt werden
        Bridge.autoConfigure(this, pickTarget = false)
        runCatching {
            registerReceiver(screenOn, android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_SCREEN_ON)
                addAction(android.content.Intent.ACTION_SCREEN_OFF)
            })
        }
        // Frisch gestartet (Fernseher war ganz aus): ebenso, sobald die Oberfläche steht
        if (SystemClock.elapsedRealtime() < BOOT_WINDOW_MS) switchToStick(firstDelay = 6_000L, booting = true)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOn) }
        main.removeCallbacksAndMessages(null)
        InputWatch.stop()
        super.onDestroy()
    }

    // Direkt nach dem Aufwachen nimmt der Fernseher den Wechsel oft noch nicht an: danach zweimal nachsehen und,
    // steht noch seine Startseite vorne, erneut schalten
    // Nur wenn wirklich die Startseite des Fernsehers vorne ist: Weckt eine App (Netflix-Taste, Cast) oder ein anderes
    // Gerät per HDMI-CEC den Fernseher, bleibt es dabei. Ein Home-Druck oder Ausschalten verwirft das Umschalten.
    private fun switchToStick(firstDelay: Long = 1_500L, booting: Boolean = false) {
        if (!Bridge.autoSwitch(this) || Bridge.config(this).inputId == null) return
        val stamp = SystemClock.uptimeMillis()
        awake = stamp
        for (delay in longArrayOf(firstDelay, firstDelay + 2_000L, firstDelay + 4_500L)) {
            main.postDelayed({
                if (awake != stamp) return@postDelayed
                val home = Bridge.homePackage(this)
                // Direkt nach dem Hochfahren stand die Startseite oft schon, bevor die Bedienungshilfe lief, und es kam keine
                // Fenster-Meldung: dann gilt „unbekannt“ beim Hochfahren als Startseite (der Fernseher startet immer dort)
                val front = foreground?.packageName
                // Unbekannt nur dann wie die Startseite behandeln, wenn auch kein anderer Eingang läuft: weckt z. B. eine
                // Konsole den Fernseher per HDMI-CEC, startet er auf deren Eingang, und der bleibt
                val input = InputWatch.current
                val otherInput = input != null && Bridge.config(this).inputId?.let { !Bridge.sameInput(this, input, it) } ?: false
                if (home != null && (front == home || (front == null && booting && !otherInput))) Bridge.openInput(this)
            }, delay)
        }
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
        // Wer selbst Home drückt oder auf der Startseite schon bedient, will dort bleiben: geplantes Umschalten verwerfen
        // (Lautstärke, Stumm und Ein/Aus zählen nicht)
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode !in PASSIVE_KEYS) awake = 0L
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        // Loslassen und Wiederholungen wie das erste Drücken behandeln: sonst ginge ein halbes Home an das System,
        // wenn sich der Vordergrund dazwischen ändert (z. B. beim zweiten Drücken eines Doppel-Home)
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) return homeTaken
        homeTaken = forwarding()
        if (!homeTaken) return false
        run {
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
        private const val BOOT_WINDOW_MS = 3 * 60_000L
        private val PASSIVE_KEYS = setOf(
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE,
            KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_TV_POWER, KeyEvent.KEYCODE_WAKEUP, KeyEvent.KEYCODE_SLEEP,
        )
    }
}
