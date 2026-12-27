package dev.hiarni.gimbo.setup

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.widget.Toast
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {
    private lateinit var flow: Flow

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Bildschirm bleibt an, solange die App offen ist: sonst hielte Android die Einrichtung im Hintergrund an
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        flow = Flow(applicationContext, lifecycleScope)
        // Nur Debug-Build, für Tests vom PC aus: gezielt ein Gerät einrichten (am start … --es ip 192.168.x.y)
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (debuggable && savedInstanceState == null) intent.getStringExtra("ip")?.let(flow::connectTo)
        // Zurück während der Einrichtung erst mit Hinweis: im Hintergrund könnte Android die App mitten in der Installation anhalten.
        // Zweimal kurz nacheinander bricht ab, z. B. wenn der Fernseher ausging und nicht mehr antwortet
        var lastBack = 0L
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (flow.state.phase != Phase.Working) return finish()
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastBack < 3_000) return flow.reset()
                lastBack = now
                Toast.makeText(this@MainActivity, Str.backAgain, Toast.LENGTH_SHORT).show()
            }
        })
        setContent {
            SetupTheme {
                SetupScreen(
                    state = flow.state,
                    onSearch = flow::search,
                    onConnect = flow::connectTo,
                    onContinue = flow::continueWithoutOthers,
                    onRestart = flow::reset,
                    onClose = ::finish,
                )
            }
        }
    }

    override fun onDestroy() {
        // Auch beim Neuaufbau: Die neue Oberfläche beginnt von vorn, alte Verbindungen würden den Fernseher blockieren
        flow.dispose()
        super.onDestroy()
    }
}
