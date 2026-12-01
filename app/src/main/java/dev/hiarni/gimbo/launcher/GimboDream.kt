package dev.hiarni.gimbo.launcher

import android.service.dreams.DreamService
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dev.hiarni.gimbo.launcher.ui.AmbientLayer
import dev.hiarni.gimbo.launcher.ui.LeftToRight

// Gimbos Ruhemodus als Bildschirmschoner von Fire OS: erscheint dann auch, wenn eine App (z. B. ein pausierter Film)
// vorne ist. Fire OS bietet ihn in den Einstellungen nicht an; eingetragen wird er per ADB (Einrichtungsskript).
class GimboDream : DreamService() {
    private val owner = DreamOwner()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // Bedienbar, damit das Fenster den Fokus hat: sonst bliebe die Bewegung (Einbrennschutz) stehen.
        // Jede Taste beendet den Bildschirmschoner (dispatchKeyEvent).
        isInteractive = true
        isFullscreen = true
        isScreenBright = true
        val config = TileStore.load(this)
        I18n.apply(config.language)
        val weather = if (config.weatherEnabled) WeatherRepository.cached(this, config.weatherPlace, config.fahrenheit) else null
        Shelves.restore(this)
        val rows = Shelves.rows(this, config)
        ClockZone.apply(this)
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent { LeftToRight { AmbientLayer(config, weather, ACCENT, { 1f }, rows) } }
        }
        setContentView(view)
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_UP) finish()
        return true
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        owner.set(Lifecycle.State.RESUMED)
    }

    override fun onDreamingStopped() {
        owner.set(Lifecycle.State.CREATED)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        owner.set(Lifecycle.State.DESTROYED)
        super.onDetachedFromWindow()
    }

    private class DreamOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val savedState = SavedStateRegistryController.create(this)

        init {
            savedState.performRestore(null)
            registry.currentState = Lifecycle.State.CREATED
        }

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

        fun set(state: Lifecycle.State) {
            if (registry.currentState != Lifecycle.State.DESTROYED) registry.currentState = state
        }
    }

    companion object {
        const val COMPONENT = "dev.hiarni.gimbo.launcher/.GimboDream"
        private val ACCENT = Color(0xFF3D6FE8)
    }
}
