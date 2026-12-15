package dev.hiarni.gimbo.launcher

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast

object AppLauncher {
    private const val PREFS = "gimbo"
    private const val KEY_LAST_APP = "last_app"

    @Volatile var lastFocusedTileId: String? = null

    @Volatile var lastFocusedItemId: String? = null

    fun lastTileId(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST_APP, null)

    // Amazons Einstellungen-Apps lassen sich teils nur von Amazon starten (z. B. Schnelleinstellungen unter Fire OS 8):
    // dann über den allgemeinen Einstellungen-Aufruf öffnen, der auf allen Fire-TV-Geräten geht
    val SettingsPackages = setOf(
        "com.amazon.tv.quicksettings.ui", "com.amazon.tv.settings.v2", "com.amazon.tv.settings", "com.android.settings", "com.android.tv.settings",
    )

    fun launch(context: Context, tile: Tile) {
        if (Shortcuts.isShortcut(tile.packageName)) return Shortcuts.open(context, tile.packageName)
        if (tile.packageName in SettingsPackages) return openSettings(context)
        val intent = AppResolver.launchIntent(context.packageManager, tile.packageName)?.asLauncherStart(tile.packageName)
        if (intent != null && tryStart(context, intent)) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_LAST_APP, tile.id)
                .apply()
            return
        }
        // Installiert, aber vom System gerade nicht startbar (deaktiviert, geschützt): nicht „nicht installiert“ sagen
        val text = if (intent == null) trf("{0} ist nicht installiert", "{0} is not installed", tile.label)
        else tr("App lässt sich nicht starten", "App can't be started")
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    fun launchPackage(context: Context, pkg: String) {
        if (Shortcuts.isShortcut(pkg)) return Shortcuts.open(context, pkg)
        if (pkg in SettingsPackages) return openSettings(context)
        val intent = AppResolver.launchIntent(context.packageManager, pkg)?.asLauncherStart(pkg)
        if (intent == null || !tryStart(context, intent)) {
            Toast.makeText(context, tr("App lässt sich nicht starten", "App can't be started"), Toast.LENGTH_LONG).show()
        }
    }

    private fun Intent.asLauncherStart(pkg: String): Intent {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        if (pkg in BuiltIn.jellyfin) addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return this
    }

    // Aus der Einblendung startet Fire OS die Einstellungen erst nach der 5-s-Sperre; das Zeitfenster für den Umweg
    // über die Startseite liefe dann ins Leere und würde nur ein erneutes Home verschlucken
    fun openSettings(context: Context) {
        val fromOverlay = HomeOverlay.isShowing && !MainActivity.visible
        if (!fromOverlay) HomeWatchService.allowAmazonUntil = SystemClock.uptimeMillis() + 4_000
        HomeOverlay.hideAfterLaunch()
        tryStart(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun tryStart(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: RuntimeException) {
        false
    }
}
