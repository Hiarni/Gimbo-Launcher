package dev.hiarni.gimbo.setup

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import java.io.File

// Zustand der Einrichtung, wie ihn die Oberfläche zeigt
enum class Phase { Start, NoWifi, Searching, NotFound, Allow, Working, Done, Failed }

enum class StepState { Waiting, Running, Done, Failed }

data class Step(val label: String, val state: StepState = StepState.Waiting, val detail: String? = null)

data class Device(
    val ip: String,
    val name: String? = null,
    val status: String,
    val ready: Boolean = false,
    val steps: List<Step> = emptyList(),
    val checks: List<Installer.Check> = emptyList(),
    val ok: Boolean? = null,
    val bridge: Boolean = false,
)

data class UiState(
    val phase: Phase = Phase.Start,
    val devices: List<Device> = emptyList(),
    val download: Step? = null,
    val message: String? = null,
    // zuletzt eingetippte IP (bleibt im Feld stehen, wenn dort nichts antwortet)
    val ip: String = "",
)

internal fun failRunning(steps: List<Step>) = steps.map { if (it.state == StepState.Running) it.copy(state = StepState.Failed) else it }

// Ablauf: suchen → am Fernseher zulassen → laden → je Gerät installieren und Freigaben setzen → prüfen
class Flow(private val context: Context, private val scope: CoroutineScope) {
    var state by mutableStateOf(UiState())
        private set

    private val tvs = LinkedHashMap<String, Installer.Tv>()
    // Verbindungen, die noch aufs „Zulassen“ warten: beim Abbrechen schließen, sonst blockieren sie den Fernseher
    private val pending = java.util.Collections.synchronizedSet(HashSet<java.net.Socket>())
    // Wie viele Geräte „Zulassen“ gedrückt haben (auch solche, die keine Fire TVs sind)
    private val allowed = java.util.concurrent.atomic.AtomicInteger()
    private var job: Job? = null
    private var skipWaiting: CompletableDeferred<Unit>? = null

    fun reset() {
        job?.cancel()
        synchronized(tvs) { accepting = false }
        closeAll()
        edit { UiState() }
    }

    fun search() = run {
        if (Adb.ownAddresses().isEmpty()) {
            edit { UiState(Phase.NoWifi) }
            return@run
        }
        edit { UiState(Phase.Searching) }
        val found = withContext(Dispatchers.IO) { Adb.scan() }
        if (found.isEmpty()) edit { UiState(Phase.NotFound) } else allowAndSetUp(found)
    }

    fun connectTo(ip: String) = run {
        val host = ip.trim()
        if (host.isEmpty()) return@run
        edit { UiState(Phase.Searching) }
        val ok = withContext(Dispatchers.IO) { Adb.reachable(host) }
        if (!ok) edit { UiState(Phase.NotFound, message = Str.ipNoAnswer.replace("{0}", host), ip = host) } else allowAndSetUp(listOf(host))
    }

    // „Weiter ohne die anderen“: nicht länger auf Geräte warten, an denen niemand „Zulassen“ drückt
    fun continueWithoutOthers() {
        skipWaiting?.complete(Unit)
    }

    private fun run(block: suspend () -> Unit) {
        job?.cancel()
        job = scope.launch {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                android.util.Log.w("GimboSetup", "Ablauf", e)
                edit { it.copy(phase = Phase.Failed, message = e.message) }
            }
        }
    }

    // Mehrere Geräte laufen gleichzeitig: Änderungen nacheinander, sonst überschreiben sie sich
    private val lock = Any()

    private fun edit(change: (UiState) -> UiState) = synchronized(lock) { state = change(state) }

    private fun update(ip: String, change: (Device) -> Device) =
        edit { s -> s.copy(devices = s.devices.map { if (it.ip == ip) change(it) else it }) }

    @Volatile private var accepting = false
    // Nummer des Durchgangs: eine Verbindung aus einem abgebrochenen gehört nie zum neuen
    @Volatile private var round = 0

    private suspend fun allowAndSetUp(ips: List<String>) {
        closeAll()
        allowed.set(0)
        edit { UiState(Phase.Allow, devices = ips.map { Device(it, status = Str.waitingAllow) }) }
        val skip = CompletableDeferred<Unit>().also { skipWaiting = it }
        val mine = synchronized(tvs) { accepting = true; ++round }
        // Alle gleichzeitig verbinden: an jedem Fernseher erscheint die Frage, zwei Minuten Zeit zum Bestätigen
        val all = scope.async(Dispatchers.IO) {
            ips.map { ip -> async { authorize(ip, mine) } }.awaitAll()
        }
        select<Unit> {
            all.onAwait { }
            skip.onAwait { }
        }
        skipWaiting = null
        synchronized(tvs) { accepting = false }
        closePending()
        // Wer noch wartet, wird nicht eingerichtet
        state.devices.filter { !it.ready && it.status == Str.waitingAllow }.forEach { d -> update(d.ip) { it.copy(status = Str.noAllow) } }
        if (!all.isCompleted) all.cancel()

        val ready = synchronized(tvs) { tvs.values.filter { it.kind != null } }
        if (ready.isEmpty()) {
            closeAll()
            edit { it.copy(phase = Phase.Failed, message = if (allowed.get() > 0) Str.nothingSupported else Str.nothingAllowed) }
            return
        }
        // Die Home-Brücke nützt nur mit einem Fire TV (Stick) im Haus
        val hasFireTv = ready.any { it.kind == Installer.Kind.Launcher }
        val plan = ready.filter { it.kind == Installer.Kind.Launcher } + if (hasFireTv) ready.filter { it.kind == Installer.Kind.Bridge } else emptyList()
        ready.filter { it !in plan }.forEach { tv -> update(tv.ip) { it.copy(status = Str.bridgeSkipped, ready = false) } }
        if (plan.isEmpty()) {
            closeAll()
            edit { it.copy(phase = Phase.Failed, message = Str.noFireTv) }
            return
        }
        // Platz auf dem Handy freigeben, auch nach Abbruch oder Fehler (nicht, wenn schon ein neuer Durchgang lädt)
        val me = currentCoroutineContext()[Job]
        try {
            setUp(plan)
        } finally {
            if (job == null || job === me) context.cacheDir.listFiles { f -> f.name.endsWith(".apk") || f.name.endsWith(".part") }?.forEach { it.delete() }
        }
    }

    private suspend fun authorize(ip: String, mine: Int) {
        fun current() = accepting && round == mine
        // Erst nach der Übernahme in tvs aus pending: bis dahin findet „Abbrechen“ die Verbindung dort und schließt sie
        var socket: java.net.Socket? = null
        val started = System.currentTimeMillis()
        val authMs = 120_000L
        try {
            val adb = Adb.connect(context, ip, authMs) { socket = it; pending += it }
            allowed.incrementAndGet()
            val tv = Installer.identify(ip, adb)
            // Zu spät zugelassen („Weiter ohne die anderen“ schon gedrückt): nicht mehr einrichten
            val taken = synchronized(tvs) {
                val take = current() && tv.kind != null && ip !in tvs
                if (take) { tvs[ip] = tv; socket?.let { pending -= it } }
                take
            }
            if (!taken) {
                runCatching { adb.close() }
                if (tv.kind == null && current()) update(ip) { it.copy(name = tv.name, status = Str.notSupported) }
                return
            }
            update(ip) { it.copy(name = tv.name, status = Str.ready, ready = true, bridge = tv.kind == Installer.Kind.Bridge) }
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            // Zeit abgelaufen oder beim Warten abgebrochen: nicht zugelassen; sofort abgewiesen: Verbindung belegt
            val timedOut = System.currentTimeMillis() - started >= authMs - 1_000
            if (round == mine) update(ip) { it.copy(status = if (timedOut || !accepting) Str.noAllow else Str.busy) }
        } finally {
            socket?.let { pending -= it }
        }
    }

    private suspend fun setUp(plan: List<Installer.Tv>) = withContext(Dispatchers.IO) {
        edit { it.copy(phase = Phase.Working, download = Step(Str.loading, StepState.Running)) }
        for (tv in plan) update(tv.ip) { it.copy(steps = stepsFor(tv)) }
        val release = try {
            Installer.latestRelease()
        } catch (e: Throwable) {
            ensureActive()
            edit { it.copy(phase = Phase.Failed, message = if (e is Installer.RateLimited) Str.rateLimited else Str.noInternet) }
            closeAll()
            return@withContext
        }
        var notSigned = false
        fun fetch(prefix: String, version: String? = null): File? = release.url(prefix)?.let { url ->
            runCatching {
                Installer.download(context, url, release.notes, version) { pct -> ensureActive(); edit { it.copy(download = Step(Str.loading, StepState.Running, "$pct %")) } }
            }.onFailure { if (it is Installer.NotSigned) notSigned = true }.getOrNull()
        }
        val launcherApk = if (plan.any { it.kind == Installer.Kind.Launcher }) fetch("Gimbo-Launcher", release.version) else null
        val bridgeApk = if (plan.any { it.kind == Installer.Kind.Bridge }) fetch("Gimbo-TV-Home-Bridge") else null
        val tileApk = if (plan.any { it.kind == Installer.Kind.Bridge }) fetch("Gimbo-TV-Stick-Tile") else null
        ensureActive()
        val missing = (plan.any { it.kind == Installer.Kind.Launcher } && launcherApk == null) || (plan.any { it.kind == Installer.Kind.Bridge } && bridgeApk == null)
        if (missing) {
            edit { it.copy(phase = Phase.Failed, message = if (notSigned) Str.notSigned else Str.noInternet, download = Step(Str.loading, StepState.Failed)) }
            closeAll()
            return@withContext
        }
        edit { it.copy(download = Step(Str.loading, StepState.Done, "v${release.version}")) }

        for (tv in plan) {
            ensureActive()
            val ok = runCatching {
                if (tv.kind == Installer.Kind.Launcher) setUpLauncher(tv, launcherApk!!, release.version) else setUpBridge(tv, bridgeApk!!, tileApk)
            }.getOrElse { android.util.Log.w("GimboSetup", tv.ip, it); false }
            ensureActive()
            // Verbindung mittendrin abgerissen: den laufenden Schritt rot zeigen, sonst nennt die Endseite keinen Grund
            if (!ok) update(tv.ip) { d -> d.copy(steps = failRunning(d.steps)) }
            update(tv.ip) { it.copy(ok = ok) }
        }
        closeAll()
        ensureActive()
        edit { it.copy(phase = Phase.Done) }
    }

    private fun stepsFor(tv: Installer.Tv): List<Step> = if (tv.kind == Installer.Kind.Launcher) {
        listOf(Step(Str.transfer), Step(Str.grants), Step(Str.compile), Step(Str.starting))
    } else {
        listOf(Step(Str.bridgeInstall), Step(Str.bridgeSetup), Step(Str.tileInstall))
    }

    private fun mark(ip: String, index: Int, s: StepState, detail: String? = null) = update(ip) { d ->
        d.copy(steps = d.steps.mapIndexed { i, step -> if (i == index) step.copy(state = s, detail = detail ?: step.detail) else step })
    }

    private fun setUpLauncher(tv: Installer.Tv, apk: File, version: String): Boolean {
        mark(tv.ip, 0, StepState.Running)
        // Gleiche oder neuere Version schon drauf: nicht installieren (pm install würde ein Downgrade ablehnen)
        val installed = Installer.installedVersion(tv, Installer.LAUNCHER)
        if (installed != null && !Installer.isNewer(version, installed)) {
            mark(tv.ip, 0, StepState.Done, Str.alreadyCurrent)
        } else when (Installer.install(tv, apk, Installer.LAUNCHER, needsBackup = true)) {
            Installer.Result.Ok -> mark(tv.ip, 0, StepState.Done, "v$version")
            Installer.Result.BackupFirst -> {
                mark(tv.ip, 0, StepState.Failed, Str.backupFirst)
                return false
            }
            Installer.Result.Failed -> {
                mark(tv.ip, 0, StepState.Failed, Str.installFailed)
                return false
            }
        }
        mark(tv.ip, 1, StepState.Running)
        mark(tv.ip, 1, if (Installer.grantLauncher(tv)) StepState.Done else StepState.Failed)
        mark(tv.ip, 2, StepState.Running)
        mark(tv.ip, 2, if (Installer.compile(tv, Installer.LAUNCHER)) StepState.Done else StepState.Failed)
        mark(tv.ip, 3, StepState.Running)
        mark(tv.ip, 3, if (Installer.startLauncher(tv)) StepState.Done else StepState.Failed)
        val checks = Installer.verifyLauncher(tv)
        update(tv.ip) { it.copy(checks = checks) }
        return checks.all { it.ok }
    }

    private fun setUpBridge(tv: Installer.Tv, bridge: File, tile: File?): Boolean {
        mark(tv.ip, 0, StepState.Running)
        if (Installer.install(tv, bridge, Installer.BRIDGE) != Installer.Result.Ok) {
            mark(tv.ip, 0, StepState.Failed, Str.installFailed)
            return false
        }
        mark(tv.ip, 0, StepState.Done)
        mark(tv.ip, 1, StepState.Running)
        mark(tv.ip, 1, if (Installer.setupBridge(tv)) StepState.Done else StepState.Failed)
        mark(tv.ip, 2, StepState.Running)
        val tileOk = tile != null && Installer.install(tv, tile, Installer.TILE) == Installer.Result.Ok
        mark(tv.ip, 2, if (tileOk) StepState.Done else StepState.Failed)
        Installer.openBridge(tv)
        val checks = Installer.verifyBridge(tv)
        update(tv.ip) { it.copy(checks = checks) }
        return checks.all { it.ok }
    }

    private fun closePending() {
        synchronized(pending) {
            pending.forEach { runCatching { it.close() } }
            pending.clear()
        }
    }

    private fun closeAll() {
        closePending()
        synchronized(tvs) {
            tvs.values.forEach { runCatching { it.adb.close() } }
            tvs.clear()
        }
    }

    fun dispose() {
        job?.cancel()
        synchronized(tvs) { accepting = false }
        closeAll()
    }
}
