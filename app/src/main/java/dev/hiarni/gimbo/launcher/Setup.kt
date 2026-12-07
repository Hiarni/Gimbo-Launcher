package dev.hiarni.gimbo.launcher

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import java.net.Inet4Address
import java.net.NetworkInterface

// Stand der einmaligen ADB-Einrichtung, für die Einrichtungsseite im Launcher
object Setup {
    data class Item(val title: String, val ok: Boolean, val hint: String)

    fun items(context: Context): List<Item> = buildList {
        val logs = HomeWatchService.canReadLogs(context)
        add(Item(tr("Home-Taste", "Home button"), logs && !HomeWatchService.logBlind,
            when {
                !logs -> tr("Protokoll lesen fehlt", "Log access missing")
                HomeWatchService.logBlind -> tr("Gimbo einmal neu starten", "Restart Gimbo once")
                else -> tr("Aktiv", "Active")
            }))
        if (Build.VERSION.SDK_INT >= 23) {
            val overlay = HomeOverlay.canShow(context)
            add(Item(tr("Einblendung nach Home", "Overlay after Home"), overlay,
                if (overlay) tr("Aktiv", "Active") else tr("Fehlt", "Missing")))
        }
        val usage = RecentApps.granted(context)
        add(Item(tr("Zuletzt genutzt", "Recently used"), usage, if (usage) tr("Aktiv", "Active") else tr("Fehlt", "Missing")))
        val install = canInstall(context)
        add(Item(tr("Updates aus der App", "Updates from the app"), install, if (install) tr("Aktiv", "Active") else tr("Fehlt", "Missing")))
        val adb = adbOn(context)
        add(Item(tr("ADB-Debugging", "ADB debugging"), adb, if (adb) tr("An", "On") else tr("Aus", "Off")))
    }

    // Was die Home-Taste wirklich braucht: Protokoll lesen, ab Android 6 die Einblendung. „Zuletzt genutzt“ und
    // „Updates aus der App“ sind Zugaben (auf manchem alten Fire OS gar nicht freigebbar) und zählen hier nicht.
    fun homeReady(context: Context): Boolean = !shotNotReady &&
        HomeWatchService.canReadLogs(context) && (Build.VERSION.SDK_INT < 23 || HomeOverlay.canShow(context))

    // Nur für die README-Aufnahme: dort meldet die Testumgebung alle Rechte als vorhanden, gezeigt wird aber die Anleitung
    internal var shotNotReady = false

    fun complete(context: Context): Boolean = homeReady(context)

    fun adbOn(context: Context): Boolean =
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1 }.getOrDefault(false)

    // Entwickleroptionen öffnen; solange sie verborgen sind, landet Fire OS auf „Mein Fire TV“ (dort „Info“ 7× drücken).
    // Klappt beides nicht, die normalen Einstellungen.
    fun openDeveloperSettings(context: Context) {
        HomeWatchService.allowAmazonUntil = SystemClock.uptimeMillis() + 4_000
        val ok = AppLauncher.tryStart(context, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) ||
            AppLauncher.tryStart(context, Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
        if (!ok) AppLauncher.openSettings(context)
    }

    private fun prefs(context: Context) = context.getSharedPreferences("gimbo_setup", Context.MODE_PRIVATE)

    // Die Einrichtungsseite öffnet sich beim ersten Start einmal von selbst, wenn die Home-Taste noch nicht eingerichtet ist
    fun autoOpenPending(context: Context): Boolean = !prefs(context).getBoolean("auto_shown", false)

    fun autoOpenDone(context: Context) = prefs(context).edit().putBoolean("auto_shown", true).apply()

    // Merkt sich, ob etwas fehlte; true genau dann, wenn die Einrichtung seit dem letzten Mal fertig geworden ist
    fun justCompleted(context: Context, missing: Boolean): Boolean {
        val p = prefs(context)
        val was = p.getBoolean("was_missing", false)
        if (was != missing) p.edit().putBoolean("was_missing", missing).apply()
        return was && !missing
    }

    private fun canInstall(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 26) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            @Suppress("DEPRECATION")
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.INSTALL_NON_MARKET_APPS, 0) == 1
        }
    }.getOrDefault(false)

    // Adresse dieses Fire TV im Heimnetz (WLAN oder Kabel), für "adb connect" bzw. das Einrichtungsskript
    fun ipAddress(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
            ?.hostAddress
    }.getOrNull()
}
