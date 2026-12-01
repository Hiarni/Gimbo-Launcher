package dev.hiarni.gimbo.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat

// Gimbos Ruhemodus als Bildschirmschoner von Fire OS ein- und ausschalten. Fire OS bietet fremde Bildschirmschoner in
// seinen Einstellungen nicht an; Gimbo trägt sich darum selbst ein. Das braucht WRITE_SECURE_SETTINGS, das nur per ADB
// vergeben werden kann (Einrichtungsskript). Beim Ausschalten kommt der vorige Bildschirmschoner zurück.
object Screensaver {
    private const val COMPONENTS = "screensaver_components"
    private const val ENABLED = "screensaver_enabled"
    private const val AMAZON = "com.amazon.ftv.screensaver/.app.services.ScreensaverService"
    private const val PREFS = "screensaver"

    fun canSwitch(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun isGimbo(context: Context): Boolean = runCatching {
        Settings.Secure.getString(context.contentResolver, COMPONENTS)?.contains(context.packageName) == true &&
            Settings.Secure.getInt(context.contentResolver, ENABLED, 1) == 1
    }.getOrDefault(false)

    // Wann Fire OS den Bildschirmschoner startet (Minuten), null: nie
    fun startMinutes(context: Context): Int? = runCatching {
        val ms = Settings.System.getLong(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
        if (ms <= 0 || ms >= 24L * 3_600_000L) null else (ms / 60_000L).toInt().coerceAtLeast(1)
    }.getOrNull()

    fun set(context: Context, on: Boolean): Boolean {
        if (!canSwitch(context)) return false
        val cr = context.contentResolver
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return runCatching {
            if (on) {
                // Bisherigen Zustand merken (nur, wenn er nicht schon Gimbo ist)
                val current = Settings.Secure.getString(cr, COMPONENTS)
                if (current?.contains(context.packageName) != true) {
                    prefs.edit()
                        .putBoolean("saved", true)
                        .putString("components", current)
                        .putInt("enabled", Settings.Secure.getInt(cr, ENABLED, 1))
                        .apply()
                }
                Settings.Secure.putString(cr, COMPONENTS, GimboDream.COMPONENT)
                Settings.Secure.putInt(cr, ENABLED, 1)
            } else if (prefs.getBoolean("saved", false) || prefs.contains("enabled")) {   // „enabled“: gemerkt von 1.24-Testständen
                Settings.Secure.putString(cr, COMPONENTS, prefs.getString("components", null))
                Settings.Secure.putInt(cr, ENABLED, prefs.getInt("enabled", 1))
            } else {
                // Gemerkter Zustand fehlt (z. B. nach Neuinstallation): nur den Standard-Bildschirmschoner eintragen
                val fallback = Settings.Secure.getString(cr, "screensaver_default_component") ?: AMAZON
                Settings.Secure.putString(cr, COMPONENTS, fallback)
            }
            true
        }.getOrDefault(false)
    }
}
