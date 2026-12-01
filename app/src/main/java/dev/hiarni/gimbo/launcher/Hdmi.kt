package dev.hiarni.gimbo.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.media.tv.TvView
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// HDMI-Eingänge des Fernsehers. Nur Fire-TV-Fernseher haben welche, beim Stick ist die Liste leer.
data class HdmiInput(
    val id: String,
    val port: Int,
    val portLabel: String,
    val name: String?,
    val state: Int,
    val deviceName: String? = name,
    val hidden: Boolean = false,
    val showPort: Boolean = true,
) {
    val title: String get() = name ?: portLabel
    // Name ohne eigenen Namen: was das Gerät meldet, sonst der Anschluss
    val original: String get() = deviceName ?: portLabel
    val fullTitle: String get() = if (name != null && showPort) "$name  ·  $portLabel" else title
    val stateLabel: String
        get() = when (state) {
            TvInputManager.INPUT_STATE_CONNECTED -> tr("Eingeschaltet", "Powered on")
            TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> tr("Standby", "Standby")
            else -> tr("Kein Gerät", "No device")
        }
}

object HdmiInputs {
    @Volatile internal var cached: List<HdmiInput> = emptyList()

    // Eigene Namen und ausgeblendete Eingänge aus den Launcher-Einstellungen
    @Volatile var names: Map<String, String> = emptyMap()
        private set
    @Volatile var hiddenIds: Set<String> = emptySet()
        private set
    @Volatile var showPort: Boolean = true
        private set

    // Neue Einstellungen übernehmen; die zuletzt gelesene Liste bekommt sie sofort, nicht erst beim nächsten Abfragen
    fun configure(names: Map<String, String>, hiddenIds: Set<String>, showPort: Boolean) {
        if (names == this.names && hiddenIds == this.hiddenIds && showPort == this.showPort) return
        this.names = names
        this.hiddenIds = hiddenIds
        this.showPort = showPort
        cached = cached.map { it.copy(name = nameFor(it.id, it.deviceName), hidden = it.id in hiddenIds, showPort = showPort) }
    }

    private fun nameFor(id: String, deviceName: String?) = names[id]?.takeIf { it.isNotBlank() } ?: deviceName

    fun list(context: Context): List<HdmiInput> {
        // Screenshot-Test (nur Debug, im Release immer null)
        dev.hiarni.gimbo.launcher.ui.Shot.inputs?.let { cached = it; return it }
        val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return emptyList()
        val hdmi = runCatching { manager.tvInputList }.getOrNull().orEmpty()
            .filter { it.type == TvInputInfo.TYPE_HDMI && it.isPassthroughInput }
        // isHidden und eigene Namen gibt es erst ab Android 7 (Fire OS 6)
        val modern = Build.VERSION.SDK_INT >= 24
        val result = hdmi.filter { it.parentId == null && !(modern && runCatching { it.isHidden(context) }.getOrDefault(false)) }.map { info ->
            // Ein per HDMI-CEC erkanntes Gerät hängt als Unter-Eingang am Anschluss und bringt seinen Namen mit
            val child = hdmi.firstOrNull { it.parentId == info.id }
            val portLabel = info.loadLabel(context)?.toString()?.takeIf { it.isNotBlank() } ?: "HDMI"
            val custom = if (modern) info.loadCustomLabel(context)?.toString()?.takeIf { it.isNotBlank() && it != portLabel } else null
            val device = child?.let { (if (modern) it.loadCustomLabel(context) else null) ?: it.loadLabel(context) }?.toString()?.takeIf { it.isNotBlank() && it != portLabel }
            val port = Regex("""\d+""").find(portLabel)?.value?.toIntOrNull() ?: 99
            val state = runCatching { manager.getInputState(info.id) }.getOrDefault(TvInputManager.INPUT_STATE_DISCONNECTED)
            val deviceName = custom ?: device
            HdmiInput(info.id, port, portLabel, nameFor(info.id, deviceName), state, deviceName, info.id in hiddenIds, showPort)
        }.sortedWith(compareBy({ it.port }, { it.id }))
        cached = result
        return result
    }

    fun lastKnown(): List<HdmiInput> = cached

    fun open(context: Context, id: String) {
        HomeOverlay.hideAfterLaunch()
        AppLauncher.tryStart(context, Intent(context, HdmiActivity::class.java).putExtra(HdmiActivity.EXTRA_INPUT, id))
    }
}

// Eigene Einträge in der App-Übersicht (lassen sich auch als Kachel ablegen): Fire-TV-Einstellungen und HDMI-Eingänge
object Shortcuts {
    private const val PREFIX = "gimbo:"
    const val SETTINGS = "gimbo:settings"
    private const val HDMI = "gimbo:hdmi:"

    fun isShortcut(pkg: String) = pkg.startsWith(PREFIX)
    fun hdmiKey(id: String) = HDMI + id
    fun hdmiId(pkg: String) = if (pkg.startsWith(HDMI)) pkg.removePrefix(HDMI) else null

    private fun settingsLabel() = tr("Einstellungen", "Settings")

    fun list(context: Context): List<InstalledApp> =
        listOf(InstalledApp(SETTINGS, AppNames.of(SETTINGS, settingsLabel()), settingsLabel())) +
            HdmiInputs.list(context).filterNot { it.hidden }.map { InstalledApp(hdmiKey(it.id), it.title, it.original) }

    fun label(pkg: String): String? = when {
        pkg == SETTINGS -> AppNames.of(SETTINGS, settingsLabel())
        else -> hdmiId(pkg)?.let { id -> HdmiInputs.lastKnown().firstOrNull { it.id == id }?.title ?: "HDMI" }
    }

    fun open(context: Context, pkg: String) {
        if (pkg == SETTINGS) AppLauncher.openSettings(context) else hdmiId(pkg)?.let { HdmiInputs.open(context, it) }
    }

    fun icon(pkg: String): Bitmap {
        val size = 192
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        val settings = pkg == SETTINGS
        val (a, b) = if (settings) 0xFF6A7290.toInt() to 0xFF2C3142.toInt() else 0xFF5B7FF0.toInt() to 0xFF243A8C.toInt()
        paint.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), a, b, Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 42f, 42f, paint)
        paint.shader = null
        paint.color = Color.WHITE
        if (settings) drawGear(c, paint, size / 2f) else drawHdmi(c, paint, size / 2f, 64f)
        return out
    }

    private fun drawGear(c: Canvas, paint: Paint, center: Float) {
        paint.style = Paint.Style.FILL
        val path = Path()
        val teeth = 8
        for (i in 0 until teeth * 2) {
            val angle = i * PI / teeth
            val r = if (i % 2 == 0) 58f else 46f
            val half = PI / teeth / 2
            val a1 = angle - half * 0.85
            val a2 = angle + half * 0.85
            val x1 = center + (r * cos(a1)).toFloat()
            val y1 = center + (r * sin(a1)).toFloat()
            val x2 = center + (r * cos(a2)).toFloat()
            val y2 = center + (r * sin(a2)).toFloat()
            if (i == 0) path.moveTo(x1, y1) else path.lineTo(x1, y1)
            path.lineTo(x2, y2)
        }
        path.close()
        path.addCircle(center, center, 20f, Path.Direction.CCW)
        path.fillType = Path.FillType.EVEN_ODD
        c.drawPath(path, paint)
    }

    // HDMI-Buchse: oben breit, unten abgeschrägt
    fun hdmiPath(cx: Float, cy: Float, w: Float): Path {
        val h = w * 0.42f
        val bevel = w * 0.16f
        return Path().apply {
            moveTo(cx - w / 2, cy - h / 2)
            lineTo(cx + w / 2, cy - h / 2)
            lineTo(cx + w / 2, cy + h / 2 - bevel)
            lineTo(cx + w / 2 - bevel, cy + h / 2)
            lineTo(cx - w / 2 + bevel, cy + h / 2)
            lineTo(cx - w / 2, cy + h / 2 - bevel)
            close()
        }
    }

    private fun drawHdmi(c: Canvas, paint: Paint, center: Float, half: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 10f
        paint.strokeJoin = Paint.Join.ROUND
        c.drawPath(hdmiPath(center, center, half * 2), paint)
        paint.style = Paint.Style.FILL
        val pinY = center - half * 0.06f
        c.drawRoundRect(RectF(center - half * 0.6f, pinY - 5f, center + half * 0.6f, pinY + 5f), 5f, 5f, paint)
    }
}

// Zeigt einen HDMI-Eingang bildschirmfüllend über die Android-TV-Schnittstelle.
// Zurück führt zum Launcher, Home wie gewohnt auch.
class HdmiActivity : Activity() {
    private lateinit var tv: TvView
    private lateinit var info: TextView
    private val hideInfo = Runnable { info.animate().alpha(0f).setDuration(400).start() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Direkt gestartet (Prozess war beendet): eigene Namen und Sprache erst laden
        if (HdmiInputs.lastKnown().isEmpty()) TileStore.load(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        tv = TvView(this).apply { setBackgroundColor(Color.BLACK) }
        info = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = runCatching { ResourcesCompat.getFont(this@HdmiActivity, R.font.inter_semibold) }.getOrNull()
            setShadowLayer(12f, 0f, 2f, 0x99000000.toInt())
            setPadding(dp(28), dp(14), dp(28), dp(14))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                setColor(0xB315171E.toInt())
            }
        }
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(tv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(info, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(40) })
        }
        tv.setCallback(object : TvView.TvInputCallback() {
            override fun onVideoAvailable(inputId: String) {
                info.removeCallbacks(hideInfo)
                info.postDelayed(hideInfo, 2_500)
            }

            override fun onVideoUnavailable(inputId: String, reason: Int) {
                if (reason == TvInputManager.VIDEO_UNAVAILABLE_REASON_TUNING) return
                show(currentTitle + "  ·  " + tr("Kein Signal", "No signal"), stay = true)
            }

            override fun onConnectionFailed(inputId: String) = show(tr("Eingang lässt sich nicht öffnen", "Input can't be opened"), stay = true)
            override fun onDisconnected(inputId: String) = show(tr("Eingang getrennt", "Input disconnected"), stay = true)
        })
        setContentView(root)
        tune(intent)
    }

    private var currentTitle = ""

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tune(intent)
    }

    private fun tune(intent: Intent) {
        val id = intent.getStringExtra(EXTRA_INPUT) ?: return finish()
        val input = HdmiInputs.lastKnown().firstOrNull { it.id == id } ?: HdmiInputs.list(this).firstOrNull { it.id == id }
        currentTitle = input?.fullTitle ?: "HDMI"
        show(currentTitle, stay = false)
        tv.tune(id, TvContract.buildChannelUriForPassthroughInput(id))
    }

    private fun show(text: String, stay: Boolean) {
        info.removeCallbacks(hideInfo)
        info.text = text
        info.visibility = View.VISIBLE
        info.animate().alpha(1f).setDuration(200).start()
        if (!stay) info.postDelayed(hideInfo, 4_000)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            event.startTracking()
            return true
        }
        // Übrige Tasten an das HDMI-Gerät weitergeben (HDMI-CEC, sofern unterstützt)
        return tv.dispatchKeyEvent(event) || super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        // Erst beim Loslassen schließen, sonst landet das Loslassen im Launcher und schließt dort die Liste
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.isTracking && !event.isCanceled) finish()
            return true
        }
        return tv.dispatchKeyEvent(event) || super.onKeyUp(keyCode, event)
    }

    override fun onStop() {
        super.onStop()
        tv.reset()
        finish()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_INPUT = "input"
    }
}
