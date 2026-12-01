package dev.hiarni.gimbo.launcher

import android.content.Context
import java.util.TimeZone

// Zeitzone für Gimbos Uhr. Normalerweise die des Systems. Manche Fire-TV-Fernseher (Xiaomi, Fire OS 8) fallen aber nach
// jedem Neustart auf ihre Werkseinstellung New York zurück und lassen sich in den Einstellungen nicht umstellen. Steht
// das System auf so einer Werkseinstellung und liegt der Wetter-Ort in einer anderen Zeitzone, nimmt Gimbo die des
// Wetter-Orts (kommt von Open-Meteo mit den Wetterdaten).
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

    // Zeitzone für Gimbo setzen (frisch vom System gelesen). Ergebnis: ob sie sich geändert hat.
    fun apply(context: Context): Boolean {
        if (!loaded) {
            placeZone = placeZone ?: context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_PLACE, null)
            loaded = true
        }
        val before = TimeZone.getDefault().id
        TimeZone.setDefault(null)
        val system = TimeZone.getDefault().id
        val place = placeZone
        if (system in FACTORY && place != null && place != system) TimeZone.setDefault(TimeZone.getTimeZone(place))
        return TimeZone.getDefault().id != before
    }
}
