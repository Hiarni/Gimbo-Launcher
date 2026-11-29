package dev.hiarni.gimbo.launcher

import android.content.Context
import android.os.Build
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
        val adb = runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1 }.getOrDefault(false)
        add(Item(tr("ADB-Debugging", "ADB debugging"), adb, if (adb) tr("An", "On") else tr("Aus", "Off")))
    }

    fun complete(context: Context): Boolean = items(context).filter { it.title != tr("ADB-Debugging", "ADB debugging") }.all { it.ok }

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
