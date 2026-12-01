package dev.hiarni.gimbo.launcher

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.Settings
import java.util.Locale

// Speicher des Fire TV: frei/gesamt und (ab Fire OS 7, mit „Zuletzt genutzt“-Freigabe) die Apps, die am meisten belegen.
// Sticks mit 8 GB laufen schnell voll; dann scheitern Updates still.
object Storage {
    const val LOW_BYTES = 1_000_000_000L

    data class Summary(val freeBytes: Long, val totalBytes: Long)
    data class AppUse(val pkg: String, val label: String, val totalBytes: Long, val cacheBytes: Long)

    fun summary(): Summary = runCatching {
        val fs = StatFs(Environment.getDataDirectory().path)
        Summary(fs.availableBytes, fs.totalBytes)
    }.getOrDefault(Summary(Long.MAX_VALUE, 0L))

    fun biggestApps(context: Context, count: Int): List<AppUse> {
        if (Build.VERSION.SDK_INT < 26 || !RecentApps.granted(context)) return emptyList()
        val stats = context.getSystemService(StorageStatsManager::class.java) ?: return emptyList()
        val pm = context.packageManager
        val user = Process.myUserHandle()
        val launchable = runCatching {
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0) +
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        }.getOrDefault(emptyList()).map { it.activityInfo.packageName }.distinct()
        return launchable.mapNotNull { pkg ->
            runCatching {
                val s = stats.queryStatsForPackage(StorageManager.UUID_DEFAULT, pkg, user)
                val label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                AppUse(pkg, label, s.appBytes + s.dataBytes, s.cacheBytes)   // dataBytes enthält den Cache schon
            }.getOrNull()
        }.sortedByDescending { it.totalBytes }.take(count)
    }

    fun openAppInfo(context: Context, pkg: String) {
        AppLauncher.tryStart(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    }

    // „1,4 GB“ bzw. „820 MB“ in der Schreibweise der gewählten Sprache
    fun format(bytes: Long): String {
        if (bytes <= 0L || bytes == Long.MAX_VALUE) return "–"
        val locale: Locale = I18n.locale
        return if (bytes >= 1_000_000_000L) String.format(locale, "%.1f GB", bytes / 1e9) else String.format(locale, "%d MB", bytes / 1_000_000L)
    }
}
