package dev.hiarni.gimbo.launcher.ui

import androidx.compose.ui.graphics.asComposePath
import dev.hiarni.gimbo.launcher.Shortcuts
import dev.hiarni.gimbo.launcher.HdmiInputs
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.State
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.mutableLongStateOf
import android.view.SoundEffectConstants
import android.os.SystemClock
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.hiarni.gimbo.launcher.AppLauncher
import dev.hiarni.gimbo.launcher.Backdrop
import dev.hiarni.gimbo.launcher.BuiltIn
import dev.hiarni.gimbo.launcher.WeatherStyle
import dev.hiarni.gimbo.launcher.ClockStyle
import dev.hiarni.gimbo.launcher.InstalledApps
import dev.hiarni.gimbo.launcher.MediaItem
import dev.hiarni.gimbo.launcher.MediaRow
import dev.hiarni.gimbo.launcher.Source
import dev.hiarni.gimbo.launcher.Ephyro
import dev.hiarni.gimbo.launcher.Jellyfin
import dev.hiarni.gimbo.launcher.Emby
import dev.hiarni.gimbo.launcher.LauncherConfig
import dev.hiarni.gimbo.launcher.R
import dev.hiarni.gimbo.launcher.Tile
import dev.hiarni.gimbo.launcher.Updater
import dev.hiarni.gimbo.launcher.TileImages
import dev.hiarni.gimbo.launcher.TileStore
import dev.hiarni.gimbo.launcher.TileStyle
import dev.hiarni.gimbo.launcher.Weather
import dev.hiarni.gimbo.launcher.tr
import dev.hiarni.gimbo.launcher.trf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

private val NavKeys = setOf(
    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter,
)

private val BaseTileWidth = 384.dp
private val BaseTileHeight = 216.dp
internal val TileRadius = 18.dp

// Fokus-Rahmen (3 dp innen, wie border nach clip): liest die Animation erst beim Zeichnen, sonst baut sich die Kachel je Bild neu auf
internal fun Modifier.focusFrame(shape: androidx.compose.ui.graphics.Shape, color: () -> Color) = drawWithContent {
    drawContent()
    val c = color()
    if (c.alpha > 0f) {
        drawOutline(shape.createOutline(size, layoutDirection, this), c, style = androidx.compose.ui.graphics.drawscope.Stroke(6.dp.toPx()))
    }
}
private val TileGap = 28.dp

private const val UiScale = 0.76f

private sealed interface Sheet {
    data object Settings : Sheet
    data class Menu(val id: String) : Sheet
    data class Edit(val id: String) : Sheet
    data class PickApp(val forId: String?) : Sheet
    data class PickImage(val forId: String?) : Sheet
    data object WeatherPlace : Sheet
    data object AllApps : Sheet
    data object ClockStyles : Sheet
    data object Setup : Sheet
    data object Ambient : Sheet
    data object Backdrops : Sheet
    data object WeatherStyles : Sheet
    data object Sizes : Sheet
    data class SourceInfo(val source: Source) : Sheet
    data class Connect(val source: Source) : Sheet
    data object Licenses : Sheet
    data object GitHub : Sheet
    data object Languages : Sheet
    data object Update : Sheet
    data object AppUpdates : Sheet
    data object Inputs : Sheet
    data object InputSettings : Sheet
    data class InputEdit(val id: String) : Sheet
}

// Screenshot-Test: Namen aus Shot.sheets in Seiten übersetzen (im Release ist die Liste immer leer)
private fun shotSheet(s: String): Sheet = when {
    s == "settings" -> Sheet.Settings
    s == "github" -> Sheet.GitHub
    s == "apps" -> Sheet.AllApps
    s == "clock" -> Sheet.ClockStyles
    s == "backdrops" -> Sheet.Backdrops
    s == "setup" -> Sheet.Setup
    s == "ambient" -> Sheet.Ambient
    s == "weather" -> Sheet.WeatherStyles
    s == "sizes" -> Sheet.Sizes
    s == "inputs" -> Sheet.Inputs
    s == "inputsettings" -> Sheet.InputSettings
    s.startsWith("edit:") -> Sheet.Edit(s.removePrefix("edit:"))
    s.startsWith("menu:") -> Sheet.Menu(s.removePrefix("menu:"))
    else -> Sheet.SourceInfo(Source.valueOf(s.removePrefix("source:")))
}

// Eine Reihe, die gerade nicht gezeigt wird, ist nicht ausgelegt: scrollToItem würde dort ewig warten
internal suspend fun LazyListState.jumpTo(index: Int) {
    if (layoutInfo.totalItemsCount > 0) runCatching { scrollToItem(index) }
}

@Composable
fun LauncherScreen(
    config: LauncherConfig,
    weather: Weather?,
    initialTileId: String?,
    showHomeSetup: Boolean,
    onConfigChange: (LauncherConfig) -> Unit,
    onLaunch: (Tile) -> Unit,
    onOpenFireTvSettings: () -> Unit,
    editable: Boolean = true,
    requestImageAccess: ((Boolean) -> Unit) -> Unit = { it(false) },
    refreshKey: Int = 0,
    homeKey: Int = 0,
    // homeKey kam von der Home-Taste (nicht vom Zurück aus einer App oder vom Aufwachen)
    homeJump: Boolean = true,
    animateIntro: Boolean = true,
    online: Boolean = true,
    onLaunchPackage: (String) -> Unit = {},
    onExport: () -> Unit = {},
    onImport: () -> Unit = {},
    onKeepScreenOn: (Boolean) -> Unit = {},
    rows: List<MediaRow> = emptyList(),
    onOpenItem: (MediaItem) -> Unit = {},
    onSourceConnected: (Source) -> Unit = {},
    onSourceSignOut: (Source) -> Unit = {},
    onOpenHomeSheet: (HomeSheet) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(config)
    // Volle Stunde, ab der zu altes Wetter ausgeblendet wird: ein Zähler für Kopf und Layout, damit beide gleichzeitig umschalten
    val hourTick by produceState(System.currentTimeMillis() / 3_600_000L) {
        while (true) {
            val now = System.currentTimeMillis()
            delay(3_600_000L - now % 3_600_000L + 1_000L)
            value = System.currentTimeMillis() / 3_600_000L
        }
    }
    // (Stand bei der letzten Komposition, daraus gesendeter Stand) für schnell wiederholtes Verschieben
    val movePending = remember { arrayOfNulls<Pair<LauncherConfig, LauncherConfig>>(1) }
    HdmiInputs.configure(config.hdmiNames, config.hdmiHidden, config.hdmiShowPort)
    dev.hiarni.gimbo.launcher.AppNames.names = config.appNames

    var focusedId by remember { mutableStateOf(initialTileId ?: config.tiles.firstOrNull()?.id) }
    val focusedTile = config.tiles.firstOrNull { it.id == focusedId } ?: config.tiles.firstOrNull()
    val accentTarget = focusedTile?.let { t ->
        BuiltIn.artKey(t.packageName)?.let { Color(BuiltIn.accent(it).first) } ?: Color(t.color)
    } ?: Color(0xFFC9A8FF)
    val accent = remember(accentTarget) { lerp(accentTarget, Color.White, 0.15f) }
    var sheets by remember { mutableStateOf(Shot.sheets.map(::shotSheet)) }
    var movingId by remember { mutableStateOf<String?>(null) }
    var focusedItem by remember { mutableStateOf<MediaItem?>(Shot.focusItem?.let { k -> rows.flatMap { it.items }.firstOrNull { it.key == k } }) }
    val tileListState = rememberLazyListState()
    val rowStates = remember { mutableMapOf<Source, LazyListState>() }
    fun rowState(source: Source) = rowStates.getOrPut(source) { LazyListState() }
    val firstRequesters = remember { mutableMapOf<Source, FocusRequester>() }
    fun firstRequester(source: Source) = firstRequesters.getOrPut(source) { FocusRequester() }
    val shelfRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val firstRowHeight = remember { mutableIntStateOf(0) }
    var shelfHasFocus by remember { mutableStateOf(Shot.shelfFocus) }
    var contentHasFocus by remember { mutableStateOf(false) }
    val glowTarget = remember { mutableStateOf<GlowTarget?>(null) }
    val glowVisible = remember { mutableStateOf(false) }
    // „Neu hinzugefügt“ neben oder umschaltbar mit der ersten Reihe: dann zählt sie nicht als eigene Reihe
    val companionRow = rows.firstOrNull { it.source == Source.Latest }?.takeIf {
        config.latestLayout != dev.hiarni.gimbo.launcher.LatestLayout.Darunter && rows.size > 1 && rows.first().source != Source.Latest
    }
    // Umschalter: 0 die erste Reihe, 1 „Neu hinzugefügt“. Nach einem Neustart die erste; baut sich nur die Oberfläche neu auf, die mit der gemerkten Karte
    var shelfTab by remember(companionRow == null) {
        mutableIntStateOf(if (companionRow?.items?.any { it.key == AppLauncher.lastFocusedItemId } == true) 1 else 0)
    }
    // Gemerkt: eine neue Liste je Neuaufbau (jeder Pfeiltastendruck) baut sonst alle Kacheln und Karten neu
    val shelfRows = remember(rows, companionRow) { if (companionRow != null) rows - companionRow else rows }
    val showShelf = shelfRows.isNotEmpty()
    val stacked = shelfRows.size > 1
    var focusTick by remember { mutableIntStateOf(0) }
    val requesters = remember { mutableMapOf<String, FocusRequester>() }
    // Nur Fokus-Merker für gezeigte Einträge und vorhandene Kacheln behalten, sonst wächst die Tabelle über Monate
    LaunchedEffect(rows) { shelfRequesters.keys.retainAll(rows.flatMap { r -> r.items.map { it.key } }.toSet()) }
    LaunchedEffect(config.tiles) { requesters.keys.retainAll(config.tiles.map { it.id }.toSet()) }
    val addRequester = remember { FocusRequester() }

    val tilePackages = remember(config.tiles) { config.tiles.map { it.packageName }.toSet() }
    val installed = remember(tilePackages, refreshKey, dev.hiarni.gimbo.launcher.ImageCache.generation.intValue) {
        tilePackages.filter { Shot.allInstalled || InstalledApps.isInstalled(context.packageManager, it) }.toSet()
    }

    val sheetStates = rememberSaveableStateHolder()
    fun sheetKey(index: Int, sheet: Sheet) = "$index:$sheet"
    val restoreId = remember { arrayOfNulls<String>(1) }
    // Über einen Knopf oben rechts geöffnet: beim Schließen dorthin zurück statt auf die Kachel
    val restoreButton = remember { arrayOfNulls<String>(1) }
    val buttonRequesters = remember { mutableMapOf<String, FocusRequester>() }
    fun buttonRequester(name: String) = buttonRequesters.getOrPut(name) { FocusRequester() }
    // Welcher Knopf gerade den Fokus hat: prüft, ob das Zurückholen geklappt hat
    val focusedButton = remember { arrayOfNulls<String>(1) }
    fun Modifier.headerButton(name: String) = focusRequester(buttonRequester(name)).onFocusChanged {
        if (it.hasFocus) focusedButton[0] = name else if (focusedButton[0] == name) focusedButton[0] = null
    }
    // Wird bei jedem closeAll neu gezählt: so baut sich auch dasselbe Sheet frisch auf, wenn es gleich wieder kommt
    var sheetGen by remember { mutableIntStateOf(0) }
    fun push(sheet: Sheet) {
        if (sheets.isEmpty()) {
            restoreId[0] = focusedId
            restoreButton[0] = null
        }
        sheets = sheets + sheet
    }
    fun pushFromButton(name: String, sheet: Sheet) {
        val first = sheets.isEmpty()
        push(sheet)
        if (first) restoreButton[0] = name
    }
    fun pop() {
        val top = sheets.lastOrNull() ?: return
        sheetStates.removeState(sheetKey(sheets.lastIndex, top))
        sheets = sheets.dropLast(1)
    }
    fun closeAll() {
        sheets.forEachIndexed { i, sh -> sheetStates.removeState(sheetKey(i, sh)) }
        sheets = emptyList()
        sheetGen++
    }
    // Beim ersten Start ohne eingerichtete Home-Taste einmal die Einrichtung zeigen (z. B. nach Installation per Downloader)
    LaunchedEffect(showHomeSetup) {
        // Nur wenn wirklich Rechte fehlen; „Gimbo einmal neu starten“ (logBlind) lösen die drei Schritte nicht
        if (showHomeSetup && editable && sheets.isEmpty() && !dev.hiarni.gimbo.launcher.Setup.homeReady(context) &&
            dev.hiarni.gimbo.launcher.Setup.autoOpenPending(context)
        ) {
            kotlinx.coroutines.delay(1_200)
            if (sheets.isEmpty()) {
                push(Sheet.Setup)
                dev.hiarni.gimbo.launcher.Setup.autoOpenDone(context)
            }
        }
    }
    fun update(tile: Tile) = onConfigChange(latest.copy(tiles = latest.tiles.map { if (it.id == tile.id) tile else it }))
    fun remove(id: String) {
        movingId = null
        // Das Bild räumt der nächste Start weg (TileImages.sweep), erst wenn die Einstellungen sicher gespeichert sind
        val rest = latest.tiles.filterNot { it.id == id }
        val index = latest.tiles.indexOfFirst { it.id == id }
        focusedId = rest.getOrNull(index.coerceAtMost(rest.size - 1))?.id
        restoreId[0] = null
        restoreButton[0] = null
        onConfigChange(latest.copy(tiles = rest))
        closeAll()
        focusTick++
    }
    fun move(id: String, delta: Int) {
        // Tasten-Wiederholungen kommen schneller als die nächste Komposition: vom zuletzt gesendeten Stand weiterrechnen, sonst gehen Schritte verloren
        val base = movePending[0]?.takeIf { it.first === latest }?.second ?: latest
        val list = base.tiles.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return
        val to = (from + delta).coerceIn(0, list.size - 1)
        if (to == from) return
        list.add(to, list.removeAt(from))
        val next = base.copy(tiles = list)
        movePending[0] = latest to next
        onConfigChange(next)
        focusTick++
    }

    val intro = remember { Animatable(if (animateIntro) 0f else 1f) }
    LaunchedEffect(Unit) { intro.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }

    LaunchedEffect(focusTick, sheets.isEmpty()) {
        if (sheets.isNotEmpty()) return@LaunchedEffect
        val wanted = restoreId[0] ?: focusedId
        restoreId[0] = null
        val button = restoreButton[0]
        restoreButton[0] = null
        withFrameNanos { }
        // Knopf noch da (z. B. „Update“ ist nach dem Einspielen weg): dorthin, sonst auf die Kachel
        if (button != null) {
            // Beim Öffnen wandert der Fokus kurz über die Kacheln: die gemerkte Kachel gilt wieder, damit Runter vom Knopf dorthin führt
            if (wanted != null && config.tiles.any { it.id == wanted }) {
                focusedId = wanted
                AppLauncher.lastFocusedTileId = wanted
            }
            runCatching { buttonRequester(button).requestFocus() }
            withFrameNanos { }
            if (focusedButton[0] == button) return@LaunchedEffect
        }
        val id = wanted?.takeIf { fid -> config.tiles.any { it.id == fid } } ?: config.tiles.firstOrNull()?.id
        if (id == null) {
            if (editable) runCatching { addRequester.requestFocus() }
            return@LaunchedEffect
        }
        val index = config.tiles.indexOfFirst { it.id == id }
        if (tileListState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            runCatching { tileListState.scrollToItem(index) }
            withFrameNanos { }
        }
        // Halb im Rand verschwunden (z. B. nach Verschieben an den Anfang oder das Ende): ganz ins Bild holen
        val info = tileListState.layoutInfo
        info.visibleItemsInfo.firstOrNull { it.index == index }?.let { item ->
            val end = info.viewportEndOffset - info.afterContentPadding
            val shift = when {
                item.offset < 0 -> item.offset.toFloat()
                item.offset + item.size > end -> (item.offset + item.size - end).toFloat()
                else -> 0f
            }
            if (shift != 0f) runCatching { tileListState.animateScrollBy(shift) }
        }
        runCatching { requesters[id]?.requestFocus() }
    }

    var lastInput by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var ambient by remember { mutableStateOf(Shot.ambient) }
    var importing by remember { mutableStateOf(false) }
    var swallowWake by remember { mutableStateOf(false) }
    fun resetForHome() {
        // Wunsch aus der Einblendung (z. B. Alle Apps): kommt erst mit dem Launcher nach der 5-s-Sperre an
        if (HomeRequests.at > 0 && SystemClock.uptimeMillis() - HomeRequests.at < 7_000) {
            HomeRequests.at = 0L
            return
        }
        // Offene Vorschau (Uhr-, Wetter-Stil, Hintergrund) verwerfen statt den gerade gezeigten Stil zu behalten
        if (sheets.isNotEmpty()) BackDispatch.sheetBack?.invoke()
        closeAll()
        restoreButton[0] = null
        movingId = null
        TextEditing.active = false
        OkGuard.swallow = false
    }
    fun focusFirstTile() {
        focusedId = config.tiles.firstOrNull()?.id
        focusedItem = null
        AppLauncher.lastFocusedTileId = focusedId
        AppLauncher.lastFocusedItemId = null
    }
    LaunchedEffect(homeKey) {
        if (homeKey <= 0) return@LaunchedEffect
        resetForHome()
        if (editable && config.homeToFirst && homeJump && sheets.isEmpty()) {
            focusFirstTile()
            runCatching { tileListState.scrollToItem(0) }
            focusTick++
        }
    }
    val request = HomeRequests.sheet
    LaunchedEffect(request, homeKey) {
        if (!editable || request == null) return@LaunchedEffect
        HomeRequests.sheet = null
        if (sheets.isNotEmpty()) BackDispatch.sheetBack?.invoke()
        closeAll()
        movingId = null
        ambient = false
        push(
            when (request) {
                HomeSheet.AllApps -> Sheet.AllApps
                HomeSheet.Inputs -> Sheet.Inputs
                else -> Sheet.Settings
            },
        )
    }
    LaunchedEffect(HomeRequests.focusRescue) {
        if (editable && HomeRequests.focusRescue > 0 && sheets.isEmpty()) focusTick++
    }
    LaunchedEffect(refreshKey) {
        lastInput = SystemClock.uptimeMillis()
        ambient = false
        if (refreshKey > 0 && !editable) {
            resetForHome()
        }
        // Die Einblendung kommt immer von der Home-Taste; im Launcher zählt nur homeKey, nicht das Zurück aus einer App
        if (refreshKey > 0 && movingId == null && sheets.isEmpty() && config.homeToFirst && !editable) {
            focusFirstTile()
            runCatching { tileListState.scrollToItem(0) }
            focusTick++
        } else if (refreshKey > 0 && movingId == null && sheets.isEmpty()) {
            AppLauncher.lastFocusedTileId?.let { id -> if (config.tiles.any { it.id == id }) focusedId = id }
            val itemKey = AppLauncher.lastFocusedItemId
            val row = if (itemKey == null) null else rows.firstOrNull { r -> r.items.any { it.key == itemKey } }
            val index = row?.items?.indexOfFirst { it.key == itemKey } ?: -1
            if (row != null && index >= 0) {
                focusedItem = row.items[index]
                // Nur für die beiden Reihen des Umschalters; bei einer Karte weiter unten bleibt er, wie er war
                if (row.source == companionRow?.source) shelfTab = 1
                else if (row.source == shelfRows.firstOrNull()?.source) shelfTab = 0
                // Zwei Bilder: erst dann ist eine gerade umgeschaltete Reihe ausgelegt
                repeat(2) { withFrameNanos { } }
                val state = rowState(row.source)
                if (state.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                    state.jumpTo(index)
                    withFrameNanos { }
                }
                if (runCatching { shelfRequesters.getValue(itemKey!!).requestFocus() }.isFailure) {
                    focusedItem = null
                    focusTick++
                }
            } else {
                focusedItem = null
                focusTick++
            }
        }
    }
    // Ruhemodus blockiert (Menü offen oder Kachel wird verschoben): Fire OS darf nach der Wartezeit übernehmen, sonst bleibt das Bild ewig an
    var idleBlocked by remember { mutableStateOf(false) }
    LaunchedEffect(config.ambientMinutes, editable) {
        if (!editable || config.ambientMinutes <= 0) {
            ambient = false
            idleBlocked = false
            return@LaunchedEffect
        }
        while (true) {
            delay(5_000)
            val over = SystemClock.uptimeMillis() - lastInput > config.ambientMinutes * 60_000L
            val blocked = sheets.isNotEmpty() || movingId != null
            if (!ambient && !blocked && over) ambient = true
            idleBlocked = over && blocked && !ambient
        }
    }
    val keepOn by rememberUpdatedState(onKeepScreenOn)
    LaunchedEffect(ambient, idleBlocked, config.ambientMinutes, config.ambientScreenOff, editable) {
        if (!editable) return@LaunchedEffect
        if (config.ambientMinutes <= 0 || idleBlocked) {
            keepOn(false)
            return@LaunchedEffect
        }
        keepOn(true)
        // Danach darf Fire OS den Bildschirm abschalten; "Nie" hält ihn an
        if (ambient && config.ambientScreenOff > 0) {
            delay(config.ambientScreenOff * 60_000L)
            keepOn(false)
        }
    }
    val ambientFade = animateFloatAsState(if (ambient) 1f else 0f, tween(1200), label = "ambient")
    val ambientShown by remember { derivedStateOf { ambientFade.value > 0f } }
    val ambientFull by remember { derivedStateOf { ambientFade.value >= 1f } }

    val homeFocusable = sheets.isEmpty() && movingId == null

    val backAction by rememberUpdatedState<() -> Unit> {
        if (sheets.isNotEmpty()) {
            if (BackDispatch.sheetBack?.invoke() != true) pop()
        } else if (movingId != null) {
            movingId = null
            focusTick++
        }
    }
    if (editable) {
        DisposableEffect(Unit) {
            BackDispatch.handler = { backAction() }
            onDispose { BackDispatch.handler = null }
        }
    }

    LaunchedEffect(contentHasFocus, sheets.isEmpty(), ambient) {
        if (contentHasFocus || sheets.isNotEmpty() || ambient) return@LaunchedEffect
        delay(120)
        if (!contentHasFocus) focusTick++
    }
    LaunchedEffect(showShelf) { if (!showShelf) focusedItem = null }

    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { e ->
                lastInput = SystemClock.uptimeMillis()
                Motion.lastInput = lastInput
                if (ambient || swallowWake) {
                    if (e.type == KeyEventType.KeyDown) {
                        ambient = false
                        swallowWake = true
                    } else if (e.type == KeyEventType.KeyUp) {
                        swallowWake = false
                    }
                    return@onPreviewKeyEvent true
                }
                if (!contentHasFocus && sheets.isEmpty() && e.key in NavKeys && (editable || config.tiles.isNotEmpty())) {
                    if (e.type == KeyEventType.KeyDown) focusTick++
                    return@onPreviewKeyEvent true
                }
                if (OkGuard.swallow && e.type == KeyEventType.KeyUp &&
                    (e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter)
                ) {
                    OkGuard.swallow = false
                    return@onPreviewKeyEvent true
                }
                if (e.key == Key.Back && TextEditing.active) return@onPreviewKeyEvent false
                if (config.sounds && e.type == KeyEventType.KeyDown) {
                    when (e.key) {
                        Key.DirectionUp -> SoundEffectConstants.NAVIGATION_UP
                        Key.DirectionDown -> SoundEffectConstants.NAVIGATION_DOWN
                        Key.DirectionLeft -> SoundEffectConstants.NAVIGATION_LEFT
                        Key.DirectionRight -> SoundEffectConstants.NAVIGATION_RIGHT
                        else -> null
                    }?.let { view.playSoundEffect(it) }
                }
                if (e.key != Key.Back) return@onPreviewKeyEvent false
                when {
                    sheets.isNotEmpty() -> {
                        if (e.type == KeyEventType.KeyUp && BackDispatch.sheetBack?.invoke() != true) pop()
                        true
                    }
                    movingId != null -> { if (e.type == KeyEventType.KeyUp) { movingId = null; focusTick++ }; true }
                    else -> false
                }
            },
    ) {
        if (!ambientFull) {
            var mediaCovers by remember { mutableStateOf(false) }
            BackdropLayer(config, focusedTile, freshWeather(weather, hourTick), covered = config.jellyfinBackdrop && mediaCovers, refreshKey = refreshKey)
            if (config.jellyfinBackdrop) MediaBackdrop(focusedItem.takeIf { shelfHasFocus && sheets.isEmpty() }, config.mediaBlur) { mediaCovers = it }
            FocusGlow(glowTarget, glowVisible)
        }

        val base = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(base.density * UiScale, base.fontScale),
            LocalUiSounds provides config.sounds,
            LocalRoundCorners provides config.roundTiles,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .onFocusChanged { contentHasFocus = it.hasFocus }
                    .graphicsLayer {
                        alpha = intro.value
                        translationY = (1f - intro.value) * 20.dp.toPx()
                    },
            ) {
                val rowsProgress by animateFloatAsState(
                    if (stacked && shelfHasFocus) 1f else 0f,
                    tween(450, easing = FastOutSlowInEasing),
                    label = "rows",
                )
                val pickerOpen = sheets.lastOrNull().let { it == Sheet.ClockStyles || it == Sheet.WeatherStyles || it == Sheet.Sizes }
                val pickerShift by animateFloatAsState(if (pickerOpen) 1f else 0f, tween(450, easing = FastOutSlowInEasing), label = "pickerShift")
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        translationX = -pickerShift * (StylePickerWidth / 2).toPx()
                        // Startseite unter dem deckenden Ruhemodus nicht zeichnen (spart auf schwachen Sticks GPU-Zeit)
                        alpha = if (ambientFade.value >= 1f) 0f else 1f
                    },
                ) {
                    HomeLayout(
                        wantTileScale = config.tileScale,
                        collapsed = showShelf && shelfHasFocus,
                        headerKey = listOf(config.clockStyle, config.weatherStyle, config.clockScale, config.weatherScale, config.panelStyle,
                            // Gleiche Regel wie Header, sonst bliebe Platz für ein schon ausgeblendetes Wetter
                            freshWeather(weather, hourTick) != null),
                        reportFit = editable,
                        tileRowHeight = { scale -> BaseTileHeight * scale + 52.dp },
                        modifier = Modifier.fillMaxSize(),
                        rowsProgress = { rowsProgress },
                        stackedShelf = stacked,
                        firstRowHeight = { firstRowHeight.intValue },
                        header = {
                        Header(config, weather, hourTick, accent, collapsed = showShelf && shelfHasFocus)
                        },
                        tiles = { tileScale ->
                        TileRow(
                            scale = tileScale,
                            modifier = Modifier.onPreviewKeyEvent { e ->
                                if (movingId == null && (e.key == Key.DirectionLeft || e.key == Key.DirectionRight)) {
                                    val index = config.tiles.indexOfFirst { it.id == focusedId }
                                    val edge = index >= 0 &&
                                        ((e.key == Key.DirectionLeft && index == 0) ||
                                            (e.key == Key.DirectionRight && index == config.tiles.lastIndex))
                                    return@onPreviewKeyEvent edge
                                }
                                if (!showShelf || movingId != null || e.key != Key.DirectionDown) return@onPreviewKeyEvent false
                                if (e.type == KeyEventType.KeyDown) {
                                    val first = shelfRows.firstOrNull()?.source
                                    if (first != null) scope.launch {
                                        rowState(first).jumpTo(0)
                                        withFrameNanos { }
                                        runCatching { firstRequester(first).requestFocus() }
                                    }
                                }
                                true
                            },
                            config = config,
                            installed = installed,
                            movingId = movingId,
                            focusEnabled = homeFocusable,
                            editable = editable,
                            listState = tileListState,
                            requesterFor = { id -> requesters.getOrPut(id) { FocusRequester() } },
                            addRequester = addRequester,
                            onFocused = {
                                focusedId = it
                                focusedItem = null
                                glowVisible.value = true
                                AppLauncher.lastFocusedTileId = it
                                AppLauncher.lastFocusedItemId = null
                            },
                            onFocusLost = { glowVisible.value = false },
                            onGlow = { glowTarget.value = it },
                            onClick = { tile ->
                                if (movingId != null) { movingId = null; focusTick++ } else onLaunch(tile)
                            },
                            onMenu = { tile -> focusedId = tile.id; push(Sheet.Menu(tile.id)) },
                            onMove = { id, delta -> move(id, delta) },
                            onMoveDone = { movingId = null; focusTick++ },
                            onAdd = { push(Sheet.PickApp(null)) },
                        )
                        },
                        shelf = if (!showShelf) null else { {
                            val shelfDensity = LocalDensity.current
                            CompositionLocalProvider(
                                LocalDensity provides Density(shelfDensity.density * config.shelfScale, shelfDensity.fontScale),
                                LocalRoundCorners provides config.roundCovers,
                            ) {
                            Box(Modifier.onFocusChanged { shelfHasFocus = it.hasFocus }) {
                            ShelfStack(
                                companion = companionRow,
                                layout = config.latestLayout,
                                tab = shelfTab,
                                onTab = {
                                    shelfTab = it
                                    // Nach dem Standby soll die gewählte Reihe stehen bleiben, nicht die der zuletzt gewählten Karte
                                    AppLauncher.lastFocusedItemId = (if (it == 0) shelfRows.firstOrNull() else companionRow)?.items?.firstOrNull()?.key
                                },
                                posters = config.latestPosters,
                                panel = config.shelfPanel,
                                rows = shelfRows,
                                scrollable = stacked,
                                focusEnabled = homeFocusable,
                                stateFor = ::rowState,
                                firstRequesterFor = ::firstRequester,
                                requesterFor = { key -> shelfRequesters.getOrPut(key) { FocusRequester() } },
                                onUp = { focusTick++ },
                                onFocused = {
                                    focusedItem = it
                                    AppLauncher.lastFocusedItemId = it.key
                                },
                                onClick = onOpenItem,
                                onFirstRowHeight = { firstRowHeight.intValue = it },
                            )
                            }
                            }
                        } },
                    )
                }

                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 64.dp)
                        .onPreviewKeyEvent { e ->
                            if (e.key != Key.DirectionDown && e.key != Key.DirectionUp) return@onPreviewKeyEvent false
                            if (e.key == Key.DirectionDown && e.type == KeyEventType.KeyDown) focusTick++
                            true
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!online) {
                        OfflineBadge()
                        Spacer(Modifier.width(10.dp))
                    }
                    val update = Updater.available
                    val hasInputs by produceState(
                        config.hdmiButton && HdmiInputs.lastKnown().any { it.id !in config.hdmiHidden },
                        config.hdmiButton,
                        config.hdmiHidden,
                        // Bei jeder Rückkehr neu fragen: startet der Eingangsdienst später als nach 10 s, fehlte der Knopf sonst bis zum Neustart
                        refreshKey,
                    ) {
                        if (!config.hdmiButton) {
                            value = false
                            return@produceState
                        }
                        // Fire OS meldet die Eingänge kurz nach dem Start manchmal noch nicht: ein paar Mal nachfragen
                        for (attempt in 0 until 4) {
                            value = withContext(Dispatchers.IO) { HdmiInputs.list(context).any { !it.hidden } }
                            if (value) break
                            kotlinx.coroutines.delay(2_500)
                        }
                    }
                    if (editable && update != null) {
                        Box(Modifier.headerButton("update")) {
                            UpdateButton(trf("Update {0}", "Update {0}", update.version), homeFocusable) { pushFromButton("update", Sheet.Update) }
                        }
                        Spacer(Modifier.width(14.dp))
                    }
                    // Updates anderer Apps (SmartTube, Jellyfin …) gleich sichtbar, auch wenn die App keine Kachel hat
                    val appUpdates = dev.hiarni.gimbo.launcher.AppUpdates.updates
                    if (editable && appUpdates.isNotEmpty()) {
                        Box(Modifier.headerButton("appupdates")) {
                            val text = appUpdates.singleOrNull()?.let { trf("Update {0}", "Update {0}", it.label) }
                                ?: trf("{0} App-Updates", "{0} app updates", appUpdates.size)
                            UpdateButton(text, homeFocusable) { pushFromButton("appupdates", Sheet.AppUpdates) }
                        }
                        Spacer(Modifier.width(14.dp))
                    }
                    if (showHomeSetup) {
                        Box(Modifier.headerButton("setup")) {
                            Pill(tr("Home-Taste einrichten", "Set up Home button"), homeFocusable) {
                                pushFromButton("setup", Sheet.Setup)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    if (hasInputs) {
                        Box(Modifier.headerButton("inputs")) {
                            InputsButton(homeFocusable) {
                                if (editable) pushFromButton("inputs", Sheet.Inputs) else onOpenHomeSheet(HomeSheet.Inputs)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    Box(Modifier.headerButton("apps")) {
                        AppsButton(homeFocusable) {
                            if (editable) pushFromButton("apps", Sheet.AllApps) else onOpenHomeSheet(HomeSheet.AllApps)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.headerButton("gear")) {
                        GearButton(homeFocusable) {
                            if (editable) pushFromButton("gear", Sheet.Settings) else onOpenHomeSheet(HomeSheet.Settings)
                        }
                    }
                }

                if (movingId != null) {
                    BasicText(
                        tr("◀ ▶  verschieben   ·   OK  fertig", "◀ ▶  move   ·   OK  done"),
                        style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = Palette.TextDim),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                    )
                }

                sheets.lastOrNull()?.let { sheet ->
                    key(sheet, sheetGen) {
                        sheetStates.SaveableStateProvider(sheetKey(sheets.lastIndex, sheet)) {
                        SheetHost(
                            sheet = sheet,
                            config = config,
                            requestImageAccess = requestImageAccess,
                            onConfigChange = onConfigChange,
                            onUpdate = ::update,
                            onPush = ::push,
                            onPop = ::pop,
                            onCloseAll = ::closeAll,
                            onAmbientNow = {
                                closeAll()
                                ambient = true
                            },
                            onRemove = ::remove,
                            onStartMove = { id -> closeAll(); focusedId = id; restoreId[0] = null; restoreButton[0] = null; movingId = id; focusTick++ },
                            onCreated = { tile ->
                                onConfigChange(latest.copy(tiles = latest.tiles + tile))
                                focusedId = tile.id
                                AppLauncher.lastFocusedTileId = tile.id
                                AppLauncher.lastFocusedItemId = null
                                closeAll()
                                push(Sheet.Edit(tile.id))
                            },
                            onImportImage = { forId, uri ->
                                // Doppeltes OK während des Imports ignorieren (der Stick braucht dafür 1–2 s)
                                if (importing) return@SheetHost
                                importing = true
                                scope.launch {
                                    val id = forId ?: "backdrop"
                                    val path = try {
                                        withContext(Dispatchers.IO) {
                                            if (forId == null) TileImages.import(context, uri, id, 1920, 1080)
                                            else TileImages.import(context, uri, id)
                                        }
                                    } finally {
                                        importing = false
                                    }
                                    if (path == null) {
                                        android.widget.Toast.makeText(context, tr("Bild konnte nicht geladen werden", "Couldn't load the picture"), android.widget.Toast.LENGTH_LONG).show()
                                    }
                                    if (path != null) {
                                        val cfg = latest
                                        val next = if (forId == null) {
                                            cfg.copy(backdrop = Backdrop.Bild, backdropImage = path)
                                        } else {
                                            cfg.copy(tiles = cfg.tiles.map {
                                                if (it.id == forId) it.copy(imagePath = path, style = TileStyle.Image) else it
                                            })
                                        }
                                        // Das ersetzte Bild räumt der nächste Start weg, wenn die Einstellungen sicher gespeichert sind
                                        onConfigChange(next)
                                    }
                                    if (sheets.lastOrNull() == Sheet.PickImage(forId)) pop()
                                }
                            },
                            onFireTvSettings = { closeAll(); onOpenFireTvSettings() },
                            onLaunchPackage = { pkg -> closeAll(); onLaunchPackage(pkg) },
                            onExport = onExport,
                            onImport = { closeAll(); onImport(); focusTick++ },
                            onSourceConnected = { source ->
                                // Mit Zurück verlassen und erst danach fertig geworden: ein inzwischen offenes anderes Menü stehen lassen
                                val open = (sheets.lastOrNull() as? Sheet.Connect)?.source.let { it == source || (it == Source.Latest && source == Source.Jellyfin) }
                                if (open) closeAll()
                                onSourceConnected(source)
                                if (open) focusTick++
                            },
                            onSourceSignOut = onSourceSignOut,
                        )
                        }
                    }
                }

                if (ambientShown) AmbientLayer(config, weather, accent, { ambientFade.value }, rows)
            }
        }
    }
}

@Composable
private fun SheetHost(
    sheet: Sheet,
    config: LauncherConfig,
    requestImageAccess: ((Boolean) -> Unit) -> Unit,
    onConfigChange: (LauncherConfig) -> Unit,
    onUpdate: (Tile) -> Unit,
    onPush: (Sheet) -> Unit,
    onPop: () -> Unit,
    onCloseAll: () -> Unit,
    onRemove: (String) -> Unit,
    onStartMove: (String) -> Unit,
    onCreated: (Tile) -> Unit,
    onImportImage: (String?, Uri) -> Unit,
    onFireTvSettings: () -> Unit,
    onLaunchPackage: (String) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onSourceConnected: (Source) -> Unit,
    onSourceSignOut: (Source) -> Unit,
    onAmbientNow: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val opened = remember { config }
    val current by rememberUpdatedState(config)
    fun tile(id: String) = config.tiles.firstOrNull { it.id == id }
    when (sheet) {
        Sheet.Settings -> SettingsSheet(
            config = config,
            onChange = onConfigChange,
            onInputs = { onPush(Sheet.InputSettings) },
            onAddApp = { onPush(Sheet.PickApp(null)) },
            onPickBackdropImage = { onPush(Sheet.PickImage(null)) },
            onPickBackdrop = { onPush(Sheet.Backdrops) },
            onPickWeatherPlace = { onPush(Sheet.WeatherPlace) },
            onPickClockStyle = { onPush(Sheet.ClockStyles) },
            onPickSizes = { onPush(Sheet.Sizes) },
            onPickWeatherStyle = { onPush(Sheet.WeatherStyles) },
            onFireTvSettings = onFireTvSettings,
            onExport = onExport,
            onImport = onImport,
            onSource = { onPush(Sheet.SourceInfo(it)) },
            onLicenses = { onPush(Sheet.Licenses) },
            onGitHub = { onPush(Sheet.GitHub) },
            onSetup = { onPush(Sheet.Setup) },
            onAmbient = { onPush(Sheet.Ambient) },
            onPickLanguage = { onPush(Sheet.Languages) },
            onCheckUpdates = { scope.launch {
                val found = Updater.check(context) != null
                // Die Suche läuft auch nach „Zurück“ zu Ende: dann die Seite nicht mehr aufspringen lassen
                ensureActive()
                if (found) onPush(Sheet.Update)
            } },
            onOpenUpdate = { onPush(Sheet.Update) },
            onAppUpdates = { onPush(Sheet.AppUpdates) },
        )
        Sheet.AppUpdates -> AppUpdatesSheet(config, onConfigChange)
        Sheet.Update -> UpdateSheet(
            onInstall = { scope.launch { Updater.install(context) } },
            onLater = onPop,
        )
        Sheet.Languages -> LanguageSheet(config.language) {
            onConfigChange(config.copy(language = it))
            onPop()
        }
        is Sheet.SourceInfo -> SourceSheet(
            source = sheet.source,
            config = config,
            onChange = onConfigChange,
            onConnect = { onPush(Sheet.Connect(sheet.source)) },
            onSignOut = { onSourceSignOut(sheet.source) },
        )
        is Sheet.Connect -> when (sheet.source) {
            Source.Jellyfin, Source.Latest -> ServerSetupSheet(Jellyfin) { onSourceConnected(Source.Jellyfin) }
            Source.Ephyro -> ServerSetupSheet(Ephyro) { onSourceConnected(Source.Ephyro) }
            Source.Emby -> ServerSetupSheet(Emby) { onSourceConnected(Source.Emby) }
            Source.Plex -> PlexSetupSheet { onSourceConnected(Source.Plex) }
            Source.Kodi -> KodiSetupSheet { onSourceConnected(Source.Kodi) }
            Source.Recent -> LaunchedEffect(Unit) { onPop() }
        }
        Sheet.Licenses -> LicensesSheet()
        Sheet.GitHub -> GitHubSheet()
        Sheet.Setup -> SetupSheet()
        Sheet.Ambient -> AmbientSheet(config, onConfigChange, onTryNow = onAmbientNow, onRequestImages = requestImageAccess)
        Sheet.Inputs -> InputsSheet(
            onOpen = { HdmiInputs.open(context, it.id) },
            onSettings = { onPush(Sheet.InputSettings) },
        )
        Sheet.InputSettings -> InputSettingsSheet(
            config = config,
            onChange = onConfigChange,
            onEdit = { onPush(Sheet.InputEdit(it.id)) },
        )
        is Sheet.InputEdit -> InputEditSheet(
            id = sheet.id,
            config = config,
            onChange = onConfigChange,
            onAddTile = { input ->
                onCreated(TileStore.newTile(context, dev.hiarni.gimbo.launcher.InstalledApp(dev.hiarni.gimbo.launcher.Shortcuts.hdmiKey(input.id), input.title)))
            },
            onGone = onPop,
        )
        Sheet.Sizes -> SizeSheet(config, onConfigChange)
        Sheet.Backdrops -> StylePickerSheet(
            title = tr("Hintergrund", "Background"),
            options = Backdrop.entries.map { it.label },
            selected = config.backdrop.ordinal,
            onPreview = { onConfigChange(config.copy(backdrop = Backdrop.entries[it])) },
            onDone = {
                onPop()
                // Eigenes Bild ohne Bild: gleich eins aussuchen; die Auswahl setzt „Bild“ selbst, damit nach Abbruch nicht „Bild“ ohne Bild bleibt
                if (config.backdrop == Backdrop.Bild && config.backdropImage == null) {
                    onConfigChange(config.copy(backdrop = opened.backdrop.takeIf { it != Backdrop.Bild } ?: Backdrop.entries.first()))
                    onPush(Sheet.PickImage(null))
                }
            },
            onDiscard = { onConfigChange(current.copy(backdrop = opened.backdrop)) },
            leading = { i -> BackdropSwatch(Backdrop.entries[i], i == config.backdrop.ordinal) },
        )
        Sheet.ClockStyles -> StylePickerSheet(
            title = tr("Uhr-Stil", "Clock style"),
            options = ClockStyle.entries.map { it.label },
            selected = config.clockStyle.ordinal,
            onPreview = { onConfigChange(config.copy(clockStyle = ClockStyle.entries[it])) },
            onDone = onPop,
            onDiscard = { onConfigChange(current.copy(clockStyle = opened.clockStyle, panelStyle = opened.panelStyle)) },
        ) {
            PanelChoice(config.panelStyle) { onConfigChange(config.copy(panelStyle = it)) }
        }
        Sheet.WeatherStyles -> StylePickerSheet(
            title = tr("Wetter-Stil", "Weather style"),
            options = WeatherStyle.entries.map { it.label },
            selected = config.weatherStyle.ordinal,
            onPreview = { onConfigChange(config.copy(weatherStyle = WeatherStyle.entries[it])) },
            onDone = onPop,
            onDiscard = {
                onConfigChange(current.copy(weatherStyle = opened.weatherStyle, panelStyle = opened.panelStyle, colorIcons = opened.colorIcons))
            },
        ) {
            PanelChoice(config.panelStyle) { onConfigChange(config.copy(panelStyle = it)) }
            ToggleRow(tr("Farbige Symbole", "Colored icons"), config.colorIcons) { onConfigChange(config.copy(colorIcons = it)) }
        }
        Sheet.AllApps -> AllAppsSheet(
            order = config.appOrder,
            onOrderChange = { onConfigChange(config.copy(appOrder = it)) },
            hidden = config.hiddenApps,
            onHiddenChange = { onConfigChange(config.copy(hiddenApps = it)) },
            onLaunch = { onLaunchPackage(it.packageName) },
            onAddTile = { onCreated(TileStore.newTile(context, it)) },
            onRename = { app, name -> onConfigChange(current.renamed(app.packageName, name, app.original, app.label)) },
        )
        Sheet.WeatherPlace -> WeatherPlaceSheet(config.weatherPlace) { place ->
            onConfigChange(config.copy(weatherPlace = place))
            onPop()
        }
        is Sheet.Menu -> tile(sheet.id)?.let { t ->
            TileMenuSheet(
                tile = t,
                onEdit = { onPop(); onPush(Sheet.Edit(t.id)) },
                onMove = { onStartMove(t.id) },
                onAdd = { onPop(); onPush(Sheet.PickApp(null)) },
                onRemove = { onRemove(t.id) },
                onAppUpdates = { onPop(); onPush(Sheet.AppUpdates) },
            )
        } ?: LaunchedEffect(Unit) { onPop() }
        is Sheet.Edit -> tile(sheet.id)?.let { t ->
            EditTileSheet(
                tile = t,
                onChange = onUpdate,
                onPickApp = { onPush(Sheet.PickApp(t.id)) },
                onPickImage = { onPush(Sheet.PickImage(t.id)) },
                onRemove = { onRemove(t.id) },
                onDone = onCloseAll,
            )
        } ?: LaunchedEffect(Unit) { onPop() }
        is Sheet.PickApp -> {
            val t = sheet.forId?.let(::tile)
            AppPickerSheet(
                title = if (t == null) tr("App hinzufügen", "Add app") else tr("App wählen", "Choose app"),
                current = t?.packageName,
            ) { app ->
                if (t == null) {
                    onCreated(TileStore.newTile(context, app))
                } else {
                    val oldLabel = InstalledApps.label(context.packageManager, t.packageName)
                    onUpdate(
                        t.copy(
                            packageName = app.packageName,
                            label = TileStore.relabel(t.label, oldLabel, app.label, BuiltIn.artKey(t.packageName) != null),
                            style = TileStore.fitStyle(context, t.style, app.packageName),
                        ),
                    )
                    onPop()
                }
            }
        }
        is Sheet.PickImage -> ImagePickerSheet(
            title = if (sheet.forId == null) tr("Hintergrundbild", "Background image") else tr("Kachelbild", "Tile image"),
            requestAccess = requestImageAccess,
            onBack = onPop,
        ) { uri -> onImportImage(sheet.forId, uri) }
    }
}

private data class GlowTarget(val center: Offset, val radius: Float, val color: Color)

@Composable
private fun TileRow(
    modifier: Modifier = Modifier,
    scale: Float,
    config: LauncherConfig,
    installed: Set<String>,
    movingId: String?,
    focusEnabled: Boolean,
    editable: Boolean,
    listState: LazyListState,
    requesterFor: (String) -> FocusRequester,
    addRequester: FocusRequester,
    onFocused: (String) -> Unit,
    onFocusLost: () -> Unit,
    onGlow: (GlowTarget) -> Unit,
    onClick: (Tile) -> Unit,
    onMenu: (Tile) -> Unit,
    onMove: (String, Int) -> Unit,
    onMoveDone: () -> Unit,
    onAdd: () -> Unit,
) {
    KeepInsideEdges(80.dp) {
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TileGap, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 80.dp, vertical = 26.dp),
    ) {
        items(config.tiles, key = { it.id }) { tile ->
            HomeTile(
                tile = tile,
                scale = scale,
                installed = tile.packageName in installed,
                moving = movingId == tile.id,
                focusEnabled = focusEnabled || movingId == tile.id,
                modifier = Modifier.animateItem().focusRequester(requesterFor(tile.id)),
                onFocused = { onFocused(tile.id) },
                onFocusLost = onFocusLost,
                onGlow = onGlow,
                onClick = { onClick(tile) },
                onMenu = if (editable) ({ onMenu(tile) }) else null,
                onMove = { delta -> onMove(tile.id, delta) },
                onMoveDone = onMoveDone,
            )
        }
        if (editable && config.tiles.isEmpty()) {
            item { AddTile(scale, focusEnabled, Modifier.focusRequester(addRequester), onAdd) }
        }
    }
    }
}

@Composable
private fun FocusGlow(targetState: State<GlowTarget?>, visibleState: State<Boolean>) {
    val t = targetState.value ?: return
    val alpha by animateFloatAsState(if (visibleState.value) 1f else 0f, tween(350), label = "glowA")
    val cx by animateFloatAsState(t.center.x, spring(stiffness = Spring.StiffnessMediumLow), label = "glowX")
    val cy by animateFloatAsState(t.center.y, spring(stiffness = Spring.StiffnessMediumLow), label = "glowY")
    val r by animateFloatAsState(t.radius, spring(stiffness = Spring.StiffnessMediumLow), label = "glowR")
    val color by animateColorAsState(t.color, tween(450), label = "glowC")
    if (alpha <= 0f) return
    Canvas(Modifier.fillMaxSize().graphicsLayer()) {
        val c = Offset(cx, cy)
        drawCircle(
            Brush.radialGradient(
                listOf(color.copy(alpha = 0.5f * alpha), color.copy(alpha = 0.16f * alpha), Color.Transparent),
                c,
                r,
            ),
            radius = r,
            center = c,
        )
    }
}

@Composable
private fun HomeTile(
    tile: Tile,
    scale: Float,
    installed: Boolean,
    moving: Boolean,
    focusEnabled: Boolean,
    modifier: Modifier,
    onFocused: () -> Unit,
    onFocusLost: () -> Unit,
    onGlow: (GlowTarget) -> Unit,
    onClick: () -> Unit,
    onMenu: (() -> Unit)?,
    onMove: (Int) -> Unit,
    onMoveDone: () -> Unit,
) {
    var focused by remember { mutableStateOf(Shot.focusTile == tile.id) }
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val p by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "tileFocus",
    )
    val lift by animateFloatAsState(if (moving) 1f else 0f, tween(200), label = "tileLift")
    var pressed by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (pressed) 1f else 0f, tween(90), label = "tilePress")
    val shape = coverShape(TileRadius)
    val glow = Color(BuiltIn.artKey(tile.packageName)?.let { BuiltIn.accent(it).first } ?: tile.color)

    fun reportGlow() {
        val c = coords[0] ?: return
        if (!c.isAttached) return
        val pos = c.positionInRoot()
        val w = c.size.width.toFloat()
        val h = c.size.height.toFloat()
        onGlow(GlowTarget(Offset(pos.x + w / 2f, pos.y + h * 0.72f), w * 0.85f, glow))
    }

    Box(
        modifier
            .zIndex((if (focused) 1f else 0f) + (if (moving) 1f else 0f))
            .size(BaseTileWidth * scale, BaseTileHeight * scale)
            .onGloballyPositioned {
                coords[0] = it
                if (focused) reportGlow()
            }
            .graphicsLayer {
                val s = 1f + 0.08f * p + 0.04f * lift - 0.05f * press
                scaleX = s
                scaleY = s
                translationY = -10.dp.toPx() * lift
            }
            .clip(shape)
            .drawWithContent {
                drawContent()
                val dim = if (installed) 0.32f else 0.55f
                drawRect(Color.Black.copy(alpha = dim * (1f - p) + (if (installed) 0f else 0.25f * p)))
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.16f * p), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.6f, size.height),
                    ),
                )
            }
            .focusFrame(shape) { lerp(Color.White, Color(0xFFB48CFF), lift).copy(alpha = 0.95f * max(p, lift)) }
            .onFocusChanged {
                val was = focused
                focused = it.isFocused
                if (it.isFocused) {
                    onFocused()
                    reportGlow()
                } else if (was) {
                    onFocusLost()
                }
            }
            .onPreviewKeyEvent { e ->
                if (!moving) return@onPreviewKeyEvent false
                val delta = when (e.key) {
                    Key.DirectionLeft -> -1
                    Key.DirectionRight -> 1
                    Key.DirectionUp, Key.DirectionDown, Key.Menu -> return@onPreviewKeyEvent true
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (e.type == KeyEventType.KeyUp) onMoveDone()
                        return@onPreviewKeyEvent true
                    }
                    else -> return@onPreviewKeyEvent false
                }
                if (e.type == KeyEventType.KeyDown) onMove(delta)
                true
            }
            .tvClickable(enabled = focusEnabled, onLongClick = onMenu, onPress = { pressed = it }, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density * scale, d.fontScale)) {
            TileFace(tile)
        }
        // Für diese App liegt ein Update bereit (App-Updates)
        if (dev.hiarni.gimbo.launcher.AppUpdates.updates.any { it.pkg == tile.packageName }) {
            UpdateBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
        }
        if (moving) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("◀", "▶").forEach {
                    BasicText(
                        it,
                        style = TextStyle(fontSize = 22.sp, color = Color.White),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTile(scale: Float, focusEnabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(180), label = "add")
    val shape = coverShape(TileRadius)
    Box(
        modifier
            .size(BaseTileWidth * scale, BaseTileHeight * scale)
            .graphicsLayer { val s = 1f + 0.06f * p; scaleX = s; scaleY = s }
            .clip(shape)
            .background(lerp(Color.White.copy(alpha = 0.05f), Color.White, p))
            .border(2.dp, Color.White.copy(alpha = 0.18f), shape)
            .onFocusChanged { focused = it.isFocused }
            .tvClickable(enabled = focusEnabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            tr("+  App hinzufügen", "+  Add app"),
            style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 22.sp, color = lerp(Palette.TextDim, Palette.Base, p)),
        )
    }
}

// Letzte Eingabe auf der Fernbedienung: kein Wetterleuchten mitten im Bedienen
internal object Motion {
    const val CALM_MS = 1_500L
    @Volatile var lastInput = 0L
}

@Composable
internal fun BackdropLayer(config: LauncherConfig, focused: Tile?, weather: Weather?, flashes: Boolean = true, covered: Boolean = false, refreshKey: Int = 0) {
    // Eine einzige Szene für alle Arten: Wechsel (auch in der Vorschau der Auswahl) blenden weich über
    val backdrop = config.backdrop
    val art = focused?.let { BuiltIn.artKey(it.packageName) }
    val follow = remember(art, focused?.color) {
        when {
            art != null -> BuiltIn.accent(art).let { Scenes.accent(Color(it.first), Color(it.second)) }
            focused != null -> Scenes.accent(Color(focused.color), lerp(Color(focused.color), Color(0xFF1B2A6B), 0.55f))
            else -> Scenes.Neutral
        }
    }
    // Shot.now: feste Uhrzeit für Screenshots (sonst null)
    val sky = {
        val now = java.util.Calendar.getInstance().apply { Shot.now?.let { timeInMillis = it } }
        if (backdrop == Backdrop.Wetter) SkyWeather.scene(weather, now) else Daytime.scene(weather, now)
    }
    // Immer das neueste Wetter: ändert sich nur die Zeitverschiebung (Zeitumstellung), startet die Schleife nicht neu
    val skyNow by rememberUpdatedState(sky)
    val daytime by produceState(remember(backdrop) { sky() }, weather?.sunrise, weather?.sunset, weather?.code, backdrop, refreshKey) {
        // refreshKey: nach dem Standby gleich passend zur Uhr, die Wartezeit unten steht im Schlaf still
        // Alle 2 Minuten neu, die Übergänge mischt SceneBackground weich
        while (backdrop == Backdrop.Tageszeit || backdrop == Backdrop.Wetter) {
            value = skyNow()
            delay(120_000)
        }
    }
    // Ohne eigenes Bild mit null aufrufen: gibt das große Bild im Zwischenspeicher frei
    val image = rememberBackdropImage(config.backdropImage.takeIf { backdrop == Backdrop.Bild }, config.backdropBlur)
    val scene = when (backdrop) {
        Backdrop.Follow -> follow
        Backdrop.Tageszeit, Backdrop.Wetter -> daytime
        Backdrop.Schlicht -> Scenes.Plain
        Backdrop.Bild -> Scenes.Neutral
        else -> Scenes.of(backdrop) ?: Scenes.Neutral
    }
    // Ruhige Hintergründe (Schlicht, eigenes Bild) bewegen sich nicht, verdeckte (Titelbild darüber) auch nicht
    SceneBackground(scene, animate = backdrop != Backdrop.Schlicht && image == null && !covered, flashes = flashes)
    if (image != null) {
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.6f))),
            ),
        )
    }
}

// Eigenes Hintergrundbild nur einmal dekodieren (sonst nach jedem Ruhemodus und in der Vorschau erneut, mit Aufblitzen)
private object BackdropImageCache {
    var key: String? = null
    var image: ImageBitmap? = null
}

@Composable
private fun rememberBackdropImage(path: String?, blur: Boolean): ImageBitmap? {
    val key = path?.let { "$it|$blur" }
    val image by produceState(BackdropImageCache.image.takeIf { key != null && BackdropImageCache.key == key }, key) {
        if (key == null) {
            BackdropImageCache.key = null
            BackdropImageCache.image = null
            value = null
            return@produceState
        }
        if (BackdropImageCache.key == key && BackdropImageCache.image != null) {
            value = BackdropImageCache.image
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            TileImages.decode(path, sample = if (blur) 2 else 1)
                ?.let { if (blur) TileImages.soften(it) else it }
                ?.also { it.prepareToDraw() }
                ?.asImageBitmap()
        }
        if (loaded != null) {
            BackdropImageCache.key = key
            BackdropImageCache.image = loaded
        }
        value = loaded
    }
    return image
}

// Wetter, das zur vollen Stunde hourTick älter als 6 Stunden ist, wird nicht mehr gezeigt
internal fun freshWeather(weather: Weather?, hourTick: Long): Weather? =
    weather?.takeIf { hourTick * 3_600_000L - it.fetchedAt < 6 * 3_600_000L }

@Composable
internal fun Header(
    config: LauncherConfig,
    weather: Weather?,
    hourTick: Long,
    accent: Color,
    collapsed: Boolean,
    modifier: Modifier = Modifier,
) {
    val size = config.weatherScale
    // Uhr klein/groß: in der größeren Größe setzen und während der Bewegung nur als Ebene skalieren (Neusetzen ruckelt auf schwachen Sticks);
    // am Ende in der Zielgröße, wieder scharf. Die gemeldete Höhe folgt der Bewegung, so gleiten Kacheln und Reihen mit.
    val target = if (collapsed) 0.6f * config.clockScale else config.clockScale
    val anim = remember { androidx.compose.animation.core.Animatable(target) }
    var render by remember { androidx.compose.runtime.mutableFloatStateOf(target) }
    LaunchedEffect(target) {
        render = maxOf(target, anim.value)
        anim.animateTo(target, tween(400, easing = FastOutSlowInEasing))
        render = target
    }
    val current = freshWeather(weather, hourTick)
    CompositionLocalProvider(LocalPanels provides config.panelStyle) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val k = anim.value / render
                val w = (placeable.width * k).roundToInt()
                val h = (placeable.height * k).roundToInt()
                layout(w, h) {
                    placeable.placeWithLayer((w - placeable.width) / 2, 0) {
                        scaleX = k
                        scaleY = k
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    }
                }
            },
        ) {
            Scaled(render) { ClockFace(config.clockStyle, accent, current) }
        }
        if (current != null) key(hourTick) {
            val weather = current
            AnimatedVisibility(visible = !collapsed) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(20.dp * size))
                    Scaled(size) {
                        WeatherPanel(config.weatherStyle, weather, config.colorIcons, config.weatherPlace.name)
                    }
                }
            }
            AnimatedVisibility(visible = collapsed) {
                Scaled(size.coerceAtMost(1.2f), Modifier.padding(top = 8.dp)) { WeatherMini(weather, config.colorIcons) }
            }
        }
    }
    }
}

@Composable
private fun GearButton(enabled: Boolean, onClick: () -> Unit) = RoundIconButton(enabled, onClick) { tint ->
    Image(
        painter = painterResource(R.drawable.ic_settings),
        contentDescription = tr("Einstellungen", "Settings"),
        modifier = Modifier.size(22.dp),
        colorFilter = ColorFilter.tint(tint),
    )
}

// HDMI-Eingänge (nur auf Fernsehern mit Eingängen sichtbar)
@Composable
private fun InputsButton(enabled: Boolean, onClick: () -> Unit) = RoundIconButton(enabled, onClick) { tint ->
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val port = Shortcuts.hdmiPath(w / 2, size.height / 2, w * 0.92f).asComposePath()
        drawPath(port, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.1f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawRoundRect(
            tint,
            topLeft = Offset(w * 0.25f, size.height / 2 - w * 0.06f),
            size = androidx.compose.ui.geometry.Size(w * 0.5f, w * 0.1f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f),
        )
    }
}

@Composable
private fun Pill(text: String, enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(180), label = "pill")
    Box(
        Modifier
            .height(44.dp)
            .graphicsLayer {
                val s = 1f + 0.06f * p
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(lerp(Color.White.copy(alpha = 0.06f), Color.White, p))
            .onFocusChanged { focused = it.isFocused }
            .tvClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = lerp(Palette.TextDim, Palette.Base, p),
            ),
        )
    }
}

@Composable
private fun UpdateBadge(modifier: Modifier) {
    Box(
        modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .background(Color(0xFF2ECC71))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        androidx.compose.foundation.text.BasicText(
            tr("Update", "Update"),
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = Inter, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF06200E),
            ),
        )
    }
}
