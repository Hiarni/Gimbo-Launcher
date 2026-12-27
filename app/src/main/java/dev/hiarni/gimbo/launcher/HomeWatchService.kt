package dev.hiarni.gimbo.launcher

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

// Erkennung der Amazon-Startseite
class HomeWatchService : Service() {

    @Volatile private var running = false
    private var thread: Thread? = null
    @Volatile private var process: Process? = null
    private val main = Handler(Looper.getMainLooper())
    private var lastTrigger = 0L
    // Verzögerter Weg (Start durch eine App): wird abgebrochen, wenn gleich danach etwas anderes startet.
    // Die echte Home-Taste läuft über einen eigenen Runnable, damit eine direkt folgende START-Zeile sie nicht verschluckt.
    private val pendingHome = Runnable { onAmazonHome() }
    private val instantHome = Runnable { onAmazonHome() }
    private val settingsUids by lazy {
        SETTINGS_PACKAGES.mapNotNull { pkg -> runCatching { packageManager.getApplicationInfo(pkg, 0).uid }.getOrNull() }.toSet()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // Bildschirm geht an (Aufwachen, z. B. per HDMI-CEC vom Fernseher): Fire OS zeigt dann, was vorher vorne war,
    // oft die Amazon-Startseite, und meldet dabei keinen Home-Start. Dann Gimbo nach vorne holen.
    private val screenOn = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) ensureFront(applicationContext, longArrayOf(1_200L, 3_500L))
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildNotification())
        runCatching { ContextCompat.registerReceiver(this, screenOn, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!canReadLogs(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!hasLogGroup()) {
            // Ab Fire OS 8 darf der Neustart den Launcher ohne Overlay-Recht nicht wieder öffnen: dann erst den
            // Einrichtungshinweis zeigen lassen, statt die sichtbare Startseite zu beenden
            val wouldVanish = Build.VERSION.SDK_INT >= 29 && MainActivity.visible && !HomeOverlay.canShow(this)
            if (!wouldVanish && restartAllowed()) {
                restart(this, "Prozess ohne Log-Gruppe")
                return START_NOT_STICKY
            }
            logBlind = true
        } else {
            logBlind = false
        }
        if (!running) {
            running = true
            thread = Thread(::watchLoop, "gimbo-home-watch").apply { isDaemon = true; start() }
            RemoteHome.start(this) { main.post(::onRemoteHome) }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOn) }
        main.removeCallbacks(pendingHome)
        main.removeCallbacks(instantHome)
        main.removeCallbacks(backHome)
        running = false
        RemoteHome.stop()
        process?.destroy()
        thread?.interrupt()
        super.onDestroy()
    }

    private fun hasLogGroup(): Boolean = runCatching {
        java.io.File("/proc/self/status").readLines()
            .firstOrNull { it.startsWith("Groups:") }
            ?.substringAfter(':')?.trim()?.split(Regex("\\s+"))
            ?.contains(AID_LOG.toString())
            ?: true
    }.getOrDefault(true)

    private fun restartAllowed(): Boolean {
        val prefs = getSharedPreferences("gimbo", Context.MODE_PRIVATE)
        // Ab Android 7 zählt das System die Starts mit; sonst Startzeitpunkt aus der Uhr (kann springen, wenn die Uhr
        // nach dem Hochfahren gestellt wird; dann darf der Zähler eben einmal mehr neu beginnen)
        val count24 = if (Build.VERSION.SDK_INT >= 24) {
            runCatching { android.provider.Settings.Global.getInt(contentResolver, android.provider.Settings.Global.BOOT_COUNT) }.getOrNull()
        } else {
            null
        }
        val boot = count24?.let { -1L - it } ?: ((System.currentTimeMillis() - SystemClock.elapsedRealtime()) / 60_000L)
        val saved = prefs.getLong("watch_restart_boot", 0L)
        val sameBoot = if (count24 != null) saved == boot else kotlin.math.abs(saved - boot) <= 1
        val count = if (sameBoot) prefs.getInt("watch_restart_count", 0) else 0
        if (count >= 2) return false
        prefs.edit().putLong("watch_restart_boot", boot).putInt("watch_restart_count", count + 1).commit()
        return true
    }

    private fun watchLoop() {
        var restarted = false
        while (running) {
            try {
                val p = ProcessBuilder(
                    "logcat", "-b", "system", "-b", "events", "-v", "brief", "-T", "1",
                    "ActivityManager:I", "ActivityTaskManager:I", "am_resume_activity:I", "wm_resume_activity:I", "am_on_resume_called:I", "wm_on_resume_called:I", "*:S",
                )
                    .redirectErrorStream(true)
                    .start()
                process = p
                try {
                    if (running) {
                        // „-T 1“ liefert nach einem Neustart die schon gelesene letzte Zeile noch einmal: sonst löste ein
                        // Home davor ein zweites Mal aus
                        var skip = restarted
                        p.inputStream.bufferedReader().useLines { lines ->
                            for (line in lines) {
                                if (!running) break
                                if (skip) { skip = false; continue }
                                handleLine(line)
                            }
                        }
                    }
                } finally {
                    p.destroy()
                }
            } catch (e: Exception) {
                Log.w(TAG, "logcat beendet: ${e.message}")
            }
            restarted = true
            if (running) SystemClock.sleep(1_000)
        }
    }

    // Die echte Home-Taste startet die Amazon-Startseite vom System aus (uid unter 10000) -> sofort reagieren.
    // Die Fire-TV-Einstellungen (auch per Alexa geöffnet) gehen über die Startseite: unter Fire OS 7 als Bereich
    // der Startseite, unter Fire OS 8 als Zwischenschritt -> von der Einstellungen-App gestartet: nichts tun.
    // Andere Apps: kurz warten und nichts tun, wenn gleich danach etwas anderes startet.
    private fun handleLine(line: String) {
        // Ereignis-Protokoll: das System (…_resume_activity) oder die Startseite selbst (…_on_resume_called, wenn sie
        // gerade neu gestartet wurde) meldet, dass sie wieder vorne ist
        if (line.contains("_resume_activity") || line.contains("_on_resume_called")) {
            if (line.contains(AMAZON_LAUNCHER) && line.contains(AMAZON_HOME_ACTIVITY)) {
                main.removeCallbacks(backHome)
                main.postDelayed(backHome, BACK_HOME_DELAY_MS)
            }
            return
        }
        if (!line.contains("START")) return
        // Jeder Start (auch interne der Amazon-Startseite) erklärt ein folgendes Wiederaufnehmen selbst
        lastStartLine = SystemClock.uptimeMillis()
        main.removeCallbacks(backHome)
        val home = homeStart(line, packageName, settingsUids)
        if (home != HomeStart.None) {
            lastStartedPkg = AMAZON_LAUNCHER
            main.removeCallbacks(pendingHome)
            when (home) {
                HomeStart.Instant -> main.post(instantHome)
                // Einstellungen-Umweg (Fire OS 8, auch per Alexa): die Startseite meldet ihr onResume auf langsamen Geräten
                // erst spät; das darf Gimbo nicht als „zurück zur Startseite“ deuten und über die Einstellungen legen
                HomeStart.Settings -> allowAmazonUntil = SystemClock.uptimeMillis() + 3_000
                else -> main.postDelayed(pendingHome, APP_HOME_DELAY_MS)
            }
        } else {
            // Eine App (oder unser HDMI-Bild) startet: Launcher nicht mehr hinterherholen. Interne Starts der
            // Amazon-Startseite und unser eigener Launcher-Start zählen nicht, sonst bliebe man dort hängen.
            val cmp = CMP.find(line)
            if (cmp == null) {
                if (!line.contains(packageName)) main.removeCallbacks(pendingHome)
                return
            }
            val pkg = cmp.groupValues[1]
            if (pkg != packageName && pkg != AMAZON_LAUNCHER) main.removeCallbacks(pendingHome)
            lastStartedPkg = pkg
            val ownLauncher = pkg == packageName && cmp.groupValues[2].endsWith(".MainActivity")
            if (!ownLauncher && pkg != AMAZON_LAUNCHER) {
                lastForeignStart = SystemClock.uptimeMillis()
                // Liegt die Einblendung offen und wurde darin nichts gewählt, kommt ein Start meist von einem Dienst im
                // Hintergrund: dann den Launcher trotzdem holen. Ein App-Start als App (Netflix-Taste der Fernbedienung,
                // Alexa „öffne …“) kommt dagegen vom Nutzer: dann bleibt die App und die Einblendung geht weg.
                val userStart = line.contains("category.LAUNCHER") || line.contains("category.LEANBACK_LAUNCHER")
                main.post {
                    if (!HomeOverlay.isShowing || HomeOverlay.launching) cancelLauncherAfterHome()
                    else if (userStart) {
                        cancelLauncherAfterHome()
                        HomeOverlay.hideSoon(0L)
                    }
                }
            }
        }
    }

    // Die Amazon-Startseite kommt ohne Start wieder nach vorne: Zurück aus einer App, die sich „über der Startseite“
    // öffnet (Jellyfin), oder Aufwachen. Keine Home-Taste, also keine 5-s-Sperre: Gimbo sofort öffnen. Nicht, wenn
    // gerade ein Start lief (Home-Ablauf, Einstellungen über die Startseite) oder die Amazon-Startseite gewollt ist.
    private val backHome = Runnable {
        val now = SystemClock.uptimeMillis()
        if (MainActivity.visible || HomeOverlay.isShowing || now < allowAmazonUntil) return@Runnable
        if (now - lastStartLine < BACK_HOME_QUIET_MS || now - lastTrigger < BACK_HOME_QUIET_MS) return@Runnable
        // Nach der Home-Taste übernimmt der Home-Ablauf (Einblendung, Start nach der 5-s-Sperre)
        if (now - lastHomeKey < 6_000L) return@Runnable
        lastTrigger = now
        openLauncher(this, home = false)
    }
    @Volatile private var lastStartLine = 0L
    @Volatile private var lastHomeKey = 0L

    private fun onAmazonHome() {
        val now = SystemClock.uptimeMillis()
        // Nur gegen die letzte echte Home-Taste entprellen (doppelte START-Zeilen): Gimbos eigenes Öffnen nach Zurück oder
        // über die Brücke darf eine gleich danach gedrückte Home-Taste nicht verschlucken
        if (now < allowAmazonUntil || now - lastHomeKey < 400) return
        lastTrigger = now
        lastHomeKey = now
        HomeOverlay.show(this)
        launcherAfterHome(this)
    }

    // Home vom Fernseher (Gimbo Home-Brücke): wie die echte Home-Taste
    private fun onRemoteHome() {
        val now = SystemClock.uptimeMillis()
        if (now - lastTrigger < 400) return
        lastTrigger = now
        openLauncher(this)
    }

    private fun buildNotification(): Notification {
        val manager = NotificationManagerCompat.from(this)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_MIN)
                .setName(tr("Home-Taste", "Home button"))
                .build(),
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_settings)
            .setContentTitle("Gimbo Launcher")
            .setContentText(tr("Home-Taste führt zum Launcher", "Home button opens the launcher"))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .build()
    }

    companion object {
        private val CMP = Regex("""cmp=([\w.]+)/([\w.$]+)""")
        private const val AMAZON_HOME_ACTIVITY = "HomeActivity"
        private const val BACK_HOME_DELAY_MS = 350L
        private const val BACK_HOME_QUIET_MS = 1_200L
        private const val APP_HOME_DELAY_MS = 600L
        private const val APP_SWITCH_DELAY_MS = 5_150L
        private val SETTINGS_PACKAGES = listOf("com.amazon.tv.settings.v2", "com.amazon.tv.settings", "com.amazon.tv.devicecontrolsettings")
        private const val TAG = "GimboHomeWatch"
        private const val CHANNEL_ID = "home_watch"
        private const val NOTIFICATION_ID = 1
        private const val AID_LOG = 1007
        const val ACTION_RESTART = "dev.hiarni.gimbo.launcher.RESTART_WATCH"
        const val EXTRA_REOPEN = "reopen"
        const val EXTRA_NOT_HOME = "not_home"

        @Volatile var allowAmazonUntil = 0L

        // Prozess ohne Log-Gruppe (Neustart nicht möglich): Home-Erkennung sieht nichts, Hinweis zeigen
        @Volatile var logBlind = false

        fun canReadLogs(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_LOGS) ==
                PackageManager.PERMISSION_GRANTED

        fun start(context: Context) {
            if (!canReadLogs(context)) return
            val intent = Intent(context, HomeWatchService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent)
                else context.startService(intent)
            }
        }

        fun restart(context: Context, reason: String) {
            val flags = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
            val pending = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, RestartReceiver::class.java).setAction(ACTION_RESTART).putExtra(EXTRA_REOPEN, MainActivity.visible),
                flags or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 1_500, pending)
            Log.i(TAG, "$reason – Neustart")
            android.os.Process.killProcess(android.os.Process.myPid())
        }

        fun otherAppInFront(context: Context): Boolean =
            topPackage(context).let { it != null && it != AMAZON_LAUNCHER && it != context.packageName }

        private val mainHandler = Handler(Looper.getMainLooper())
        private var deferredContext: Context? = null
        // Ist Gimbo schon vorne (z. B. von Hand geöffnet), kein zweiter Start: der würde offene Menüs schließen
        private val deferredStart = Runnable { if (!MainActivity.visible) deferredContext?.let { openLauncher(it) } }

        // Nach Home hält Fire OS jeden App-Wechsel aus dem Hintergrund 5 s zurück (auch per ADB oder Wecker nicht zu umgehen).
        // Start erst nach der Sperre anmelden: eine Wahl in der Einblendung wird sonst vom wartenden Launcher-Start überholt.
        fun launcherAfterHome(context: Context) {
            val app = context.applicationContext
            mainHandler.removeCallbacks(deferredStart)
            deferredContext = app
            mainHandler.postDelayed(deferredStart, APP_SWITCH_DELAY_MS)
        }

        // Zeitpunkt des letzten App-Starts laut Systemprotokoll (zur Kontrolle von Starts aus der Einblendung)
        @Volatile var lastForeignStart = 0L

        // Paket des letzten App-Starts laut Protokoll (null: unbekannt)
        @Volatile var lastStartedPkg: String? = null

        // Was ist gerade vorne? Über „Zuletzt genutzt“ (genau), sonst der letzte Start aus dem Protokoll
        fun topPackage(context: Context): String? {
            if (RecentApps.granted(context)) {
                runCatching {
                    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
                    val now = System.currentTimeMillis()
                    // Nur seit dem Hochfahren: sonst gilt nach einem Neustart noch, was davor vorne war
                    val boot = now - SystemClock.elapsedRealtime()
                    // Läuft auf dem Haupt-Thread (Aufwachen, Hochfahren): erst die letzte Viertelstunde, nur ohne Treffer weiter zurück
                    for (span in longArrayOf(15 * 60_000L, 6 * 3_600_000L)) {
                        val events = usm.queryEvents(maxOf(now - span, boot), now)
                        val e = android.app.usage.UsageEvents.Event()
                        var top: String? = null
                        while (events.hasNextEvent()) {
                            events.getNextEvent(e)
                            @Suppress("DEPRECATION")
                            val fg = e.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND ||
                                (Build.VERSION.SDK_INT >= 29 && e.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED)
                            if (fg) top = e.packageName
                        }
                        if (top != null) return top
                        if (now - span <= boot) break
                    }
                }
            }
            return lastStartedPkg
        }

        // Gimbo nach vorne holen, wenn die Amazon-Startseite vorne ist (nach Aufwachen oder Hochfahren). Läuft eine
        // andere App, bleibt sie; ist Gimbo schon da oder läuft gerade der Home-Ablauf mit Einblendung, nichts tun.
        // Mehrere Blicke, weil sich die Amazon-Startseite nach dem Hochfahren oft noch einmal nach vorne schiebt.
        // Mehrere Abläufe (Hochfahren, Einschalten, Update) laufen nebeneinander; erst eine laufende App beendet alle.
        fun ensureFront(context: Context, delays: LongArray, unknownOpens: Boolean = false) {
            val app = context.applicationContext
            val stamp = SystemClock.uptimeMillis()
            val gen = frontGen
            for (d in delays) {
                mainHandler.postDelayed({
                    if (frontGen != gen || MainActivity.visible || HomeOverlay.isShowing) return@postDelayed
                    // Seit dem Anlass ist eine App gestartet (z. B. per Cast oder Alexa geweckt): sie bleibt
                    if (lastForeignStart > stamp) {
                        frontGen++
                        return@postDelayed
                    }
                    // Meldet das System Gimbo als vorne, obwohl es nicht sichtbar ist, ist das veraltet: wie unbekannt
                    val top = topPackage(app)?.takeIf { it != app.packageName }
                    when {
                        top == AMAZON_LAUNCHER || (top == null && unknownOpens) -> openLauncher(app, home = false)
                        top != null -> frontGen++   // eine App läuft: in Ruhe lassen
                    }
                }, d)
            }
        }

        @Volatile private var frontGen = 0

        // In der Einblendung wurde etwas gewählt, das selbst startet: kein Launcher-Start mehr hinterher
        fun cancelLauncherAfterHome() {
            mainHandler.removeCallbacks(deferredStart)
        }

        // Start aus der Einblendung prüfen: Kam bis kurz nach der Sperre kein App-Start im Protokoll an (App fehlt,
        // Jellyfin-/Kodi-Eintrag ließ sich nicht öffnen …), doch den Launcher holen statt auf der Amazon-Startseite zu bleiben
        fun confirmLaunch(context: Context, since: Long, delayMs: Long) {
            val app = context.applicationContext
            mainHandler.postDelayed({
                if (lastForeignStart < since && !MainActivity.visible) openLauncher(app, home = false)
            }, delayMs)
        }

        // home = false: nicht wegen der Home-Taste (Zurück aus einer App, Aufwachen, Neustart); dann bleibt der Fokus, wo er war
        fun openLauncher(context: Context, home: Boolean = true) {
            val intent = Intent(context, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
            ).putExtra(EXTRA_NOT_HOME, !home)
            runCatching { context.startActivity(intent) }
        }
    }
}

// Außerhalb des Dienstes: dessen Begleitobjekt braucht Androids Haupt-Thread, die Prüfung soll ohne testbar sein
private const val AMAZON_LAUNCHER = "com.amazon.tv.launcher"
private val UID = Regex("""from uid (\d+)""")

internal enum class HomeStart { None, Instant, Settings, Pending }

// Start der Amazon-Startseite: vom System (Home-Taste, uid unter 10000) sofort, von den Einstellungen gar nicht,
// von einer anderen App erst nach kurzem Warten
internal fun homeStart(line: String, own: String, settingsUids: Set<Int>): HomeStart {
    if (!line.contains("START") || line.contains(own) || !line.contains(AMAZON_LAUNCHER) ||
        !line.contains("act=android.intent.action.MAIN") || !line.contains("android.intent.category.HOME")
    ) return HomeStart.None
    val uid = UID.find(line)?.groupValues?.get(1)?.toIntOrNull()
    return when {
        uid == null || uid < android.os.Process.FIRST_APPLICATION_UID -> HomeStart.Instant
        uid in settingsUids -> HomeStart.Settings
        else -> HomeStart.Pending
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        HomeWatchService.start(context)
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) SpeedCompile.runIfDue(context)
        val prefs = context.getSharedPreferences("gimbo", Context.MODE_PRIVATE)
        // Nur direkt nach einem Update aus dem Launcher (sonst holte ein späteres ADB-Update ihn über eine laufende App)
        val fresh = System.currentTimeMillis() - prefs.getLong(Updater.KEY_REOPEN_AT, 0L) < 10 * 60_000L
        val updated = intent.action == Intent.ACTION_MY_PACKAGE_REPLACED && prefs.getBoolean(Updater.KEY_REOPEN, false) && fresh
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) prefs.edit().remove(Updater.KEY_REOPEN).remove(Updater.KEY_REOPEN_AT).apply()
        if (updated && !MainActivity.visible) HomeWatchService.openLauncher(context, home = false)
        // Update von außen (ADB, Einrichtung): nur zurück, wenn danach die Amazon-Startseite vorne ist
        else if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) HomeWatchService.ensureFront(context, longArrayOf(1_500L, 5_000L))
        // Nach dem Hochfahren: nur wenn die Amazon-Startseite vorne ist (eine gestartete App bleibt), und mehrmals,
        // weil sich Fire OS nach dem Hochfahren noch eine Weile selbst ordnet
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && !MainActivity.created) {
            HomeWatchService.ensureFront(context, longArrayOf(500L, 4_000L, 10_000L, 20_000L), unknownOpens = true)
        }
    }
}

// Neustart nach fehlender Log-Berechtigung oder nach dem Vorübersetzen
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != HomeWatchService.ACTION_RESTART) return
        HomeWatchService.start(context)
        if (intent.getBooleanExtra(HomeWatchService.EXTRA_REOPEN, false)) HomeWatchService.openLauncher(context, home = false)
        // Home-Taste während des Neustarts gedrückt: niemand hat sie gesehen
        else HomeWatchService.ensureFront(context, longArrayOf(500L, 3_000L))
    }
}
