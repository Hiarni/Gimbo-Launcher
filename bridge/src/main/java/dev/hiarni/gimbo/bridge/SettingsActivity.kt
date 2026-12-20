package dev.hiarni.gimbo.bridge

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

// Einrichtung auf dem Fernseher: Eingang des Sticks und Gimbo-Gerät wählen, Verbindung testen
class SettingsActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var scroll: ScrollView
    private var devices: List<Bridge.Device>? = null
    private var searching = false
    private var testResult: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(64), dp(40), dp(64), dp(40))
        }
        scroll = ScrollView(this).apply {
            setBackgroundColor(0xFF101218.toInt())
            addView(list)
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        render()
        if (devices == null) search(fromButton = false)
        // Noch nichts gewählt: selbst einrichten und die Seite danach neu zeigen
        Bridge.autoConfigure(this) { changed -> if (changed) runOnUiThread { render() } }
    }

    private fun serviceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        return enabled.split(':').any { it.startsWith("$packageName/") }
    }

    private fun render(focusTag: String? = null) {
        val keep = focusTag ?: (currentFocus?.tag as? String)
        list.removeAllViews()
        val cfg = Bridge.config(this)
        text(getString(R.string.app_name), 30f, Color.WHITE, bold = true)
        text(getString(R.string.intro), 17f, DIM, top = 8)

        section(getString(R.string.section_status))
        val service = serviceEnabled()
        val logs = Bridge.canReadLogs(this)
        if (service && logs) {
            // Alles eingerichtet: eine Zeile reicht, damit Eingang und Stick ohne Scrollen sichtbar sind
            text("${getString(R.string.status_service)}: ${getString(R.string.on)}   ·   ${getString(R.string.status_logs)}: ${getString(R.string.on)}", 16f, DIM)
        } else {
            row("status-service", getString(R.string.status_service), getString(if (service) R.string.on else R.string.off)) {}
            row("status-logs", getString(R.string.status_logs), getString(if (logs) R.string.on else R.string.off)) {}
            text(getString(R.string.setup_hint), 15f, DIM, top = 10)
            if (!logs) text("adb shell pm grant $packageName android.permission.READ_LOGS", 15f, Color.WHITE, mono = true, top = 6)
            if (!service) {
                // hängt die Brücke an, statt andere Bedienungshilfen (z. B. TalkBack) abzuschalten; die schon aktiven liest die
                // Brücke selbst, so kommt der Befehl ohne $(…) aus und klappt in cmd, PowerShell und bash gleich
                val ours = "$packageName/$packageName.BridgeService"
                val enabled = runCatching { Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) }.getOrNull().orEmpty()
                val others = enabled.split(':').filter { it.isNotBlank() && it != ours && it != "null" && !it.contains(' ') }
                text("adb shell settings put secure enabled_accessibility_services ${(others + ours).joinToString(":")}", 15f, Color.WHITE, mono = true, top = 6)
                text("adb shell settings put secure accessibility_enabled 1", 15f, Color.WHITE, mono = true, top = 6)
            }
        }

        section(getString(R.string.section_input))
        val inputs = Bridge.inputs(this)
        if (inputs.isEmpty()) text(getString(R.string.no_inputs), 16f, DIM)
        inputs.forEach { input ->
            val title = input.device?.let { "${input.label}  ·  $it" } ?: input.label
            row("input-${input.id}", title, if (input.id == cfg.inputId) "✓" else null) {
                Bridge.setInput(this, input.id)
                render("input-${input.id}")
            }
        }

        section(getString(R.string.section_power))
        val auto = Bridge.autoSwitch(this)
        row("auto", getString(R.string.auto_switch), getString(if (auto) R.string.on else R.string.off)) {
            Bridge.setAutoSwitch(this, !auto)
            render("auto")
        }
        text(getString(R.string.stick_tile_hint), 15f, DIM, top = 8)

        section(getString(R.string.section_device))
        val found = devices
        when {
            searching -> text(getString(R.string.searching), 16f, DIM)
            found.isNullOrEmpty() -> text(getString(R.string.no_devices), 16f, DIM)
        }
        found.orEmpty().forEach { d ->
            val title = if (d.model.isNotBlank() && d.model != d.name) "${d.name}  ·  ${d.model}" else d.name
            row("device-${d.id}", title, if (d.id == cfg.targetId) "✓" else d.ip) {
                Bridge.setTarget(this, d)
                render("device-${d.id}")
            }
        }
        if (cfg.targetId != null && found.orEmpty().none { it.id == cfg.targetId }) {
            row("device-saved", cfg.targetName ?: "Gimbo", getString(R.string.saved_not_found)) {}
        }
        row("search", getString(R.string.search_again), null) { search(fromButton = true) }

        section(getString(R.string.section_test))
        val testValue = when (testResult) {
            true -> getString(R.string.test_ok)
            false -> getString(R.string.test_failed)
            null -> null
        }
        row("test", getString(R.string.test_send), testValue) {
            if (cfg.targetId == null) return@row
            Bridge.sendHome(this, waitMs = 900, pair = true) { ok -> runOnUiThread { testResult = ok; render("test") } }
        }
        text(getString(R.string.footer), 15f, DIM, top = 18)

        val target = keep?.let { list.findViewWithTag<View>(it) } ?: firstFocusable()
        target?.requestFocus()
    }

    private fun firstFocusable(): View? = (0 until list.childCount).map { list.getChildAt(it) }.firstOrNull { it.isFocusable }

    // Beim Öffnen sucht die Seite selbst; der Fokus bleibt dann oben statt auf „Erneut suchen“ zu springen
    private fun search(fromButton: Boolean) {
        if (searching) return
        searching = true
        val focus = if (fromButton) "search" else currentFocus?.tag as? String
        render(focus)
        Thread {
            val found = Bridge.discover()
            runOnUiThread {
                devices = found
                searching = false
                render(if (fromButton) "search" else currentFocus?.tag as? String)
            }
        }.start()
    }

    private fun section(title: String) = text(title.uppercase(), 14f, FAINT, bold = true, top = 26, bottom = 8)

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false, mono: Boolean = false, top: Int = 0, bottom: Int = 0) {
        list.addView(TextView(this).apply {
            text = value
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            typeface = when {
                mono -> Typeface.MONOSPACE
                bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                else -> Typeface.DEFAULT
            }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        })
    }

    private fun row(tag: String, title: String, value: String?, onClick: () -> Unit) {
        val row = LinearLayout(this).apply {
            this.tag = tag
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isClickable = true
            setPadding(dp(22), dp(14), dp(22), dp(14))
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), rounded(Color.WHITE))
                addState(intArrayOf(), rounded(0x14FFFFFF))
            }
            setOnClickListener { onClick() }
        }
        val titleView = TextView(this).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        }
        val valueView = TextView(this).apply {
            text = value.orEmpty()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        }
        fun colors(focused: Boolean) {
            titleView.setTextColor(if (focused) BASE else Color.WHITE)
            valueView.setTextColor(if (focused) BASE else DIM)
        }
        colors(false)
        row.setOnFocusChangeListener { v, focused ->
            colors(focused)
            // Fokussierte Zeile mit Abstand nach oben ins Bild holen, damit darunter Folgendes sichtbar bleibt
            if (focused) v.post { scroll.smoothScrollTo(0, maxOf(0, v.top - scroll.height / 3)) }
        }
        row.addView(titleView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(valueView)
        list.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })
    }

    private fun rounded(color: Int) = GradientDrawable().apply {
        cornerRadius = dp(14).toFloat()
        setColor(color)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val DIM = 0xB3FFFFFF.toInt()
        private const val FAINT = 0x80FFFFFF.toInt()
        private const val BASE = 0xFF101218.toInt()
    }
}
