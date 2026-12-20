package dev.hiarni.gimbo.launcher

import android.content.Context
import android.provider.Settings
import java.util.TimeZone

// Manche Fire-TV-Fernseher (Xiaomi, Fire OS 8) springen nach jedem Neustart auf New York zurück und lassen sich nicht umstellen:
// dann gilt die Zeitzone des Wetter-Orts (von Open-Meteo). Rücksprung nur, wenn „notifiedTimeZone“ (die eingestellte Zone)
// abweicht; fehlt der Eintrag, gilt nur UTC/GMT als Werkseinstellung.
object ClockZone {
    private const val PREFS = "clock"
    private const val KEY_PLACE = "place_zone"
    private val FACTORY = setOf("America/New_York", "GMT", "UTC", "Etc/UTC", "Etc/GMT")

    @Volatile private var placeZone: String? = null
    @Volatile private var loaded = false

    // Zeitzone des Wetter-Orts merken (auch für den nächsten Start, bevor neue Wetterdaten da sind)
    fun remember(context: Context, id: String?) {
        if (id.isNullOrBlank() || TimeZone.getTimeZone(id).id != id) return
        if (placeZone == id) return
        placeZone = id
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_PLACE, id).apply()
    }

    // Wetter aus: keine Zone eines Wetter-Orts mehr verwenden
    fun forget(context: Context) {
        if (placeZone == null && loaded) return
        placeZone = null
        loaded = true
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_PLACE).apply()
    }

    // Liest die Systemzone frisch; Ergebnis: ob sich die Zone geändert hat
    fun apply(context: Context): Boolean {
        if (!loaded) {
            placeZone = placeZone ?: context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_PLACE, null)
            loaded = true
        }
        val before = TimeZone.getDefault().id
        TimeZone.setDefault(null)
        val system = TimeZone.getDefault().id
        val zone = pick(system, placeZone) {
            runCatching { Settings.Global.getString(context.contentResolver, "notifiedTimeZone") }.getOrNull()
        }
        if (zone != system) TimeZone.setDefault(TimeZone.getTimeZone(zone))
        return TimeZone.getDefault().id != before
    }

    // Systemzone oder die des Wetter-Orts; noted (die zuletzt eingestellte Zone) wird nur bei Bedarf gelesen
    internal fun pick(system: String, place: String?, noted: () -> String?): String {
        if (system !in FACTORY || place == null || place == system) return system
        val n = noted()
        val factory = if (n.isNullOrBlank()) system != "America/New_York" else n != system
        return if (factory) place else system
    }
}
