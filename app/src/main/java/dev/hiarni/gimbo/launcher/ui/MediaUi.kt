package dev.hiarni.gimbo.launcher.ui

import androidx.compose.ui.draw.drawWithContent

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hiarni.gimbo.launcher.JellyfinServer
import dev.hiarni.gimbo.launcher.Kodi
import dev.hiarni.gimbo.launcher.KodiAccount
import dev.hiarni.gimbo.launcher.LauncherConfig
import dev.hiarni.gimbo.launcher.MediaImages
import dev.hiarni.gimbo.launcher.MediaItem
import dev.hiarni.gimbo.launcher.MediaRow
import dev.hiarni.gimbo.launcher.MediaServerClient
import dev.hiarni.gimbo.launcher.Plex
import dev.hiarni.gimbo.launcher.PlexPin
import dev.hiarni.gimbo.launcher.PlexServer
import dev.hiarni.gimbo.launcher.QuickConnectCode
import dev.hiarni.gimbo.launcher.RecentApps
import dev.hiarni.gimbo.launcher.Shelves
import dev.hiarni.gimbo.launcher.Source
import dev.hiarni.gimbo.launcher.tr
import dev.hiarni.gimbo.launcher.trf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CardWidth = 212.dp
private val CardHeight = 119.dp
// Plakate (Neu hinzugefügt): so hoch wie eine Querformat-Karte samt Text, damit beide nebeneinander passen
private val PosterWidth = 109.dp
private val PosterHeight = 163.dp

@Composable
fun ShelfStack(
    rows: List<MediaRow>,
    scrollable: Boolean,
    focusEnabled: Boolean,
    stateFor: (Source) -> LazyListState,
    firstRequesterFor: (Source) -> FocusRequester,
    requesterFor: (String) -> FocusRequester,
    onUp: () -> Unit,
    onFocused: (MediaItem) -> Unit,
    onClick: (MediaItem) -> Unit,
    onFirstRowHeight: (Int) -> Unit = {},
    // „Neu hinzugefügt“ neben bzw. umschaltbar mit der ersten Reihe (null: als eigene Reihe in rows)
    companion: MediaRow? = null,
    layout: dev.hiarni.gimbo.launcher.LatestLayout = dev.hiarni.gimbo.launcher.LatestLayout.Daneben,
    posters: Boolean = true,
    panel: Int = 0,
    // Umschalter: gezeigte Reihe (0 die erste, 1 „Neu hinzugefügt“)
    tab: Int = 0,
    onTab: (Int) -> Unit = {},
) {
    val scroll = rememberScrollState()
    var hasFocus by remember { mutableStateOf(false) }
    val lastKey = remember { arrayOfNulls<String>(1) }
    val shape = if (companion == null) null else layout
    // Zählt die Umbauten; [1]: bei welchem der Fokus die Reihen zuletzt verlassen hat
    val builds = remember { intArrayOf(0, 0) }
    remember(shape) { builds[0]++ }
    // „Neu hinzugefügt“ kommt dazu oder fällt weg: die erste Reihe wird dabei neu aufgebaut, der Fokus soll auf seiner Karte bleiben
    LaunchedEffect(shape) {
        val key = lastKey[0] ?: return@LaunchedEffect
        // Schon vor dem Umbau verlassen (Hoch, Home): der Fokus steht gewollt auf einer Kachel
        if (!hasFocus && builds[1] != builds[0]) return@LaunchedEffect
        val row = (rows + listOfNotNull(companion)).firstOrNull { r -> r.items.any { it.key == key } }
        androidx.compose.runtime.withFrameNanos { }
        if (row != null) {
            runCatching { stateFor(row.source).alignTo(row.items.indexOfFirst { it.key == key }) }
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { requesterFor(key).requestFocus() }.isSuccess) return@LaunchedEffect
        }
        rows.firstOrNull()?.let { runCatching { firstRequesterFor(it.source).requestFocus() } }
    }
    val cardFocused: (MediaItem) -> Unit = { lastKey[0] = it.key; onFocused(it) }
    LaunchedEffect(hasFocus, scrollable) {
        if (!hasFocus && scroll.value != 0) scroll.animateScrollTo(0)
    }
    // Wählbare dunkle Fläche hinter den Reihen (oben weich auslaufend)
    val panelAlpha = when (panel) { 1 -> 0.35f; 2 -> 0.55f; 3 -> 0.78f; else -> 0f }
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (panelAlpha > 0f) Modifier.background(
                    Brush.verticalGradient(0f to Color.Transparent, 0.12f to Palette.Base.copy(alpha = panelAlpha), 1f to Palette.Base.copy(alpha = panelAlpha)),
                ) else Modifier,
            )
            .onFocusChanged {
                if (!it.hasFocus && hasFocus) builds[1] = builds[0]
                hasFocus = it.hasFocus
            }
            .then(if (scrollable) Modifier.fillMaxHeight().verticalScroll(scroll) else Modifier),
        verticalArrangement = Arrangement.spacedBy(if (scrollable) 6.dp else 0.dp),
    ) {
        rows.forEachIndexed { index, row ->
            key(row.source) {
                val sized = if (index == 0) Modifier.onSizeChanged { onFirstRowHeight(it.height) } else Modifier
                if (index == 0 && companion != null && layout == dev.hiarni.gimbo.launcher.LatestLayout.Daneben) {
                    // Nebeneinander: links die erste Reihe, rechts „Neu hinzugefügt“. Die linke Hälfte fasst genau ganze Karten (bis 62 % der Breite),
                    // damit sie mit gleichem Abstand wie rechts vor der Trennlinie endet.
                    var pairFocus by remember { mutableStateOf(false) }
                    androidx.compose.foundation.layout.BoxWithConstraints(sized.fillMaxWidth().onFocusChanged { pairFocus = it.hasFocus }) {
                        val step = CardWidth + 18.dp
                        val leftPad = 64.dp
                        val rightPad = 41.dp
                        val fit = (((maxWidth * 0.62f) - leftPad - rightPad + 18.dp) / step).toInt().coerceAtLeast(1)
                        val leftWidth = leftPad + step * fit - 18.dp + rightPad
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            MediaShelf(
                                row = row, first = true, focusEnabled = focusEnabled, listState = stateFor(row.source),
                                firstRequester = firstRequesterFor(row.source), requesterFor = requesterFor, onUp = onUp,
                                onFocused = cardFocused, onClick = onClick, modifier = Modifier.width(leftWidth),
                                // Die gewählte Karte wächst um 10 % (~11 dp je Seite); der Abstand zur Linie bleibt trotzdem wie rechts
                                startPad = leftPad, endPad = rightPad, passRight = true, groupFocus = pairFocus,
                            )
                            // Trennlinie, oben und unten weich auslaufend
                            Box(
                                Modifier.padding(top = 44.dp).width(1.dp).height(140.dp).background(
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent)),
                                ),
                            )
                            MediaShelf(
                                row = companion, first = true, focusEnabled = focusEnabled, listState = stateFor(companion.source),
                                firstRequester = firstRequesterFor(companion.source), requesterFor = requesterFor, onUp = onUp,
                                onFocused = cardFocused, onClick = onClick, modifier = Modifier.weight(1f),
                                startPad = 30.dp, endPad = 64.dp, passLeft = true, poster = posters, groupFocus = pairFocus,
                            )
                        }
                    }
                } else if (index == 0 && companion != null) {
                    // Umschalter: eine Reihe, oben zwischen beiden wechseln; die Überschriften bleiben bestehen, sonst ginge ihr Fokus verloren
                    val shown = if (tab == 0) row else companion
                    val tabRequesters = remember { listOf(FocusRequester(), FocusRequester()) }
                    Column(sized) {
                        ShelfTabs(listOf(row.source.heading, companion.source.heading), tab, focusEnabled, onUp, tabRequesters, onTab)
                        key(shown.source) {
                            MediaShelf(
                                row = shown, first = true, focusEnabled = focusEnabled, listState = stateFor(shown.source),
                                firstRequester = firstRequesterFor(row.source), requesterFor = requesterFor, onUp = onUp,
                                onFocused = cardFocused, onClick = onClick,
                                poster = tab == 1 && posters,
                                header = {},
                                // Nach oben von jeder Karte aus zur gerade gezeigten Überschrift
                                onUpToHeader = { runCatching { tabRequesters[tab].requestFocus() }.isSuccess },
                            )
                        }
                    }
                } else {
                    MediaShelf(
                        row = row,
                        first = index == 0,
                        focusEnabled = focusEnabled,
                        listState = stateFor(row.source),
                        firstRequester = firstRequesterFor(row.source),
                        requesterFor = requesterFor,
                        onUp = onUp,
                        onFocused = cardFocused,
                        onClick = onClick,
                        modifier = sized,
                        poster = row.source == Source.Latest && posters,
                    )
                }
            }
        }
    }
}

// Umschalter über der Reihe: zwei Überschriften als Knöpfe; nach oben geht es weiter zu den Kacheln
@Composable
private fun ShelfTabs(
    titles: List<String>,
    selected: Int,
    focusEnabled: Boolean,
    onUp: () -> Unit,
    requesters: List<FocusRequester>,
    onSelect: (Int) -> Unit,
) {
    Row(
        Modifier.padding(start = 60.dp, bottom = 2.dp).onPreviewKeyEvent { e ->
            if (e.key != Key.DirectionUp) return@onPreviewKeyEvent false
            if (e.type == KeyEventType.KeyDown) onUp()
            true
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        titles.forEachIndexed { i, t ->
            var focused by remember { mutableStateOf(false) }
            val active = i == selected
            Box(
                Modifier
                    .focusRequester(requesters[i])
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        when {
                            focused -> Color.White
                            active -> Color.White.copy(alpha = 0.18f)
                            else -> Color.Transparent
                        },
                    )
                    .onFocusChanged {
                        focused = it.isFocused
                        // Wer mit dem Steuerkreuz auf die andere Überschrift geht, sieht gleich deren Reihe
                        if (it.isFocused && !active) onSelect(i)
                    }
                    .focusProperties { canFocus = focusEnabled }
                    .tvClickable(enabled = focusEnabled) { onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                BasicText(
                    t,
                    style = RowHeading.copy(
                        color = if (focused) Palette.Base else if (active) Palette.Text else Palette.TextDim,
                        shadow = if (focused) null else TextShade,
                    ),
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MediaShelf(
    row: MediaRow,
    first: Boolean,
    focusEnabled: Boolean,
    listState: LazyListState,
    firstRequester: FocusRequester,
    requesterFor: (String) -> FocusRequester,
    onUp: () -> Unit,
    onFocused: (MediaItem) -> Unit,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    poster: Boolean = false,
    startPad: androidx.compose.ui.unit.Dp = 64.dp,
    endPad: androidx.compose.ui.unit.Dp = 64.dp,
    // Am Rand nicht festhalten, sondern zur Reihe daneben wechseln lassen
    passLeft: Boolean = false,
    passRight: Boolean = false,
    header: (@Composable () -> Unit)? = null,
    // Nach oben zur eigenen Überschrift (Umschalter) statt gleich zu den Kacheln; true: Fokus dorthin gesetzt
    onUpToHeader: (() -> Boolean)? = null,
    // Zwei Reihen nebeneinander: Fokus irgendwo im Paar (die Reihe bleibt dann, wo sie war); null: nur diese Reihe zählt
    groupFocus: Boolean? = null,
) {
    val items = row.items
    var focusedKey by remember { mutableStateOf<String?>(null) }
    var focusedIndex by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var hasFocus by remember { mutableStateOf(false) }
    var lostAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val relocation = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val order = items.map { it.key }
    val active = groupFocus ?: hasFocus
    val pairActive by androidx.compose.runtime.rememberUpdatedState(groupFocus == true && !hasFocus)
    LaunchedEffect(order, active) {
        // Die gewählte Karte ist beim Aktualisieren weggefallen (fertig gesehen): Fokus auf die Nachbarkarte statt zu den Kacheln
        val key = focusedKey
        if (focusEnabled && key != null && key !in order && order.isNotEmpty() && android.os.SystemClock.uptimeMillis() - lostAt < 400) {
            val i = minOf(focusedIndex, order.lastIndex)
            runCatching { listState.alignTo(i) }
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { requesterFor(order[i]).requestFocus() }.isSuccess) {
                focusedKey = order[i]
                return@LaunchedEffect
            }
        }
        val index = order.indexOf(focusedKey)
        runCatching { listState.alignTo(if (active && index >= 0) index else 0) }
    }
    Column(
        modifier
            .fillMaxWidth()
            .bringIntoViewRequester(relocation)
            .onFocusChanged {
                if (it.hasFocus && !hasFocus) scope.launch { runCatching { relocation.bringIntoView() } }
                if (!it.hasFocus && hasFocus) lostAt = android.os.SystemClock.uptimeMillis()
                hasFocus = it.hasFocus
            }
            // Nur links: aus „Neu hinzugefügt“ zurück auf die Karte, von der man kam (falls noch sichtbar); nach rechts geht es immer zum Anfang
            .focusProperties {
                @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
                enter = {
                    val key = focusedKey
                    val visible = key != null && listState.layoutInfo.visibleItemsInfo.any { it.key == key }
                    if (passRight && pairActive && visible) requesterFor(key!!) else FocusRequester.Default
                }
            }
            .focusGroup()
            .onPreviewKeyEvent { e ->
                if (e.key == Key.DirectionLeft || e.key == Key.DirectionRight) {
                    val index = items.indexOfFirst { it.key == focusedKey }
                    return@onPreviewKeyEvent if (e.key == Key.DirectionLeft) index == 0 && !passLeft else index == items.lastIndex && !passRight
                }
                if (e.key != Key.DirectionUp || !first) return@onPreviewKeyEvent false
                if (e.type == KeyEventType.KeyDown) {
                    if (onUpToHeader == null || !onUpToHeader()) onUp()
                }
                true
            },
    ) {
        if (header != null) header() else Row(Modifier.padding(start = startPad + 4.dp, bottom = 4.dp)) {
            BasicText(row.source.heading, style = RowHeading, modifier = Modifier.alignByBaseline(), maxLines = 1)
            // Bei „Neu hinzugefügt“ steht der Server (Jellyfin oder Emby) an den Einträgen
            (if (row.source == Source.Latest) (items.firstOrNull()?.server ?: Source.Jellyfin).title else row.source.tag)?.let {
                Spacer(Modifier.width(12.dp))
                BasicText(it.uppercase(), style = RowTag, modifier = Modifier.alignByBaseline(), maxLines = 1)
            }
        }
        KeepInsideEdges(maxOf(minOf(startPad, endPad), 30.dp)) {
            LazyRow(
                state = listState,
                // Nebeneinander: zur Trennlinie hin weich ausblenden, damit dort keine angeschnittene Karte hervorblitzt
                modifier = Modifier.fillMaxWidth().then(if (passLeft || passRight) Modifier.fadeEdge(passLeft, passRight) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(if (poster) 14.dp else 18.dp),
                contentPadding = PaddingValues(start = startPad, end = endPad, top = 12.dp, bottom = 12.dp),
            ) {
                itemsIndexed(items, key = { _, entry -> entry.key }) { i, item ->
                    ShelfCard(
                        item,
                        focusEnabled,
                        poster = poster,
                        modifier = Modifier
                            .focusRequester(requesterFor(item.key))
                            .then(if (i == 0) Modifier.focusRequester(firstRequester) else Modifier),
                        onFocused = {
                            focusedKey = item.key
                            focusedIndex = i
                            onFocused(item)
                        },
                        onClick = { onClick(item) },
                    )
                }
            }
        }
    }
}

// Rand an der Trennlinie: äußerster Streifen ganz durchsichtig, davor kurz weich. Maße zu den Karten: links endet die letzte ganze Karte
// 41 dp vor der Linie (gewählt +11 dp), die nächste beginnt 23 dp davor; rechts beginnen die Plakate 30 dp danach, das vorige endet 16 dp danach.
private fun Modifier.fadeEdge(start: Boolean, end: Boolean): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (start) {
            val clear = 16.dp.toPx()
            val soft = 8.dp.toPx()
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = clear, endX = clear + soft),
                size = androidx.compose.ui.geometry.Size(clear + soft, size.height),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
        if (end) {
            val clear = 25.dp.toPx()
            val soft = 5.dp.toPx()
            drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - clear - soft, endX = size.width - clear),
                topLeft = androidx.compose.ui.geometry.Offset(size.width - clear - soft, 0f),
                size = androidx.compose.ui.geometry.Size(clear + soft, size.height),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
    }

private suspend fun LazyListState.alignTo(index: Int) {
    val info = layoutInfo
    val first = info.visibleItemsInfo.firstOrNull()
    val end = info.viewportEndOffset - info.afterContentPadding
    val shown = info.visibleItemsInfo.firstOrNull { it.index == index }
    if (firstVisibleItemScrollOffset == 0 && shown != null && shown.offset >= 0 && shown.offset + shown.size <= end) return
    val target = if (first == null || index == 0) 0 else {
        val space = info.viewportSize.width - info.beforeContentPadding - info.afterContentPadding
        val step = first.size + info.mainAxisItemSpacing
        val fit = ((space + info.mainAxisItemSpacing) / step).coerceAtLeast(1)
        (index - fit + 1).coerceAtLeast(0)
    }
    if (firstVisibleItemIndex != target || firstVisibleItemScrollOffset != 0) scrollToItem(target)
}

@Composable
private fun ShelfCard(
    item: MediaItem,
    focusEnabled: Boolean,
    modifier: Modifier = Modifier,
    poster: Boolean = false,
    onFocused: () -> Unit,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val imageUrl = if (poster) item.posterUrl ?: item.thumbUrl else item.thumbUrl
    // Fehlt das Bild (z. B. Server kurz weg), lädt die Karte es neu, sobald Netz oder Server wieder da sind
    val loadedFor = remember { arrayOfNulls<String>(1) }
    // Zuletzt genutzt zeigt App-Banner: nach einem Update der App das neue holen, wie die Kacheln
    val appImages = if (item.source == Source.Recent) dev.hiarni.gimbo.launcher.ImageCache.generation.intValue else 0
    val thumb by produceState(imageUrl?.let(MediaImages::peek)?.asImageBitmap(), imageUrl, MediaImages.generation, appImages) {
        val url = imageUrl
        val bmp = url?.let { MediaImages.peek(it) ?: MediaImages.image(context, it, maxWidth = if (poster) 320 else 520) }
        if (bmp != null) {
            if (value?.asAndroidBitmap() !== bmp) value = bmp.asImageBitmap()
            loadedFor[0] = url
        } else if (loadedFor[0] != url) {
            value = null
        }
    }
    var focused by remember { mutableStateOf(Shot.focusItem == item.key) }
    // Nur beim Zeichnen lesen (Rahmen, Abdunkeln, Größe): sonst baut sich die Karte in jedem Bild der Animation neu auf
    val anim = animateFloatAsState(if (focused) 1f else 0f, tween(200), label = "card")
    val p by anim
    val shape = coverShape(12.dp)
    if (poster) {
        PosterCard(item, thumb, { anim.value }, focused, shape, modifier, focusEnabled, onClick) { focused = it; if (it) onFocused() }
        return
    }
    Column(
        modifier
            .width(CardWidth)
            .graphicsLayer {
                val s = 1f + 0.1f * p
                scaleX = s
                scaleY = s
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.3f)
            }
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusProperties { canFocus = focusEnabled }
            .tvClickable(enabled = focusEnabled, onClick = onClick),
    ) {
        Box(
            Modifier
                .size(CardWidth, CardHeight)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.06f))
                .focusFrame(shape) { Color.White.copy(alpha = 0.95f * p) },
        ) {
            thumb?.let { Image(it, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.25f * (1f - p))) })
            if (item.progress > 0f) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(Modifier.fillMaxWidth(item.progress).height(4.dp).background(Color.White))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            item.title,
            style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.Text, shadow = TextShade),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BasicText(
            item.subtitle,
            style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = if (focused) Palette.TextDim else Palette.TextFaint, shadow = TextShade),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Plakat hochkant: Titel erscheint beim Auswählen unten im Bild (so bleibt die Reihe gleich hoch wie Querformat-Karten)
@Composable
private fun PosterCard(
    item: MediaItem,
    image: androidx.compose.ui.graphics.ImageBitmap?,
    p: () -> Float,
    focused: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier,
    focusEnabled: Boolean,
    onClick: () -> Unit,
    onFocus: (Boolean) -> Unit,
) {
    Box(
        modifier
            .size(PosterWidth, PosterHeight)
            .graphicsLayer {
                val s = 1f + 0.08f * p()
                scaleX = s
                scaleY = s
            }
            .onFocusChanged { onFocus(it.isFocused) }
            .focusProperties { canFocus = focusEnabled }
            .tvClickable(enabled = focusEnabled, onClick = onClick)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .focusFrame(shape) { Color.White.copy(alpha = 0.95f * p()) },
    ) {
        if (image != null) {
            Image(image, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            // Ohne Bild wenigstens den Titel zeigen
            BasicText(
                item.title,
                style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Palette.Text),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(8.dp),
            )
        }
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.22f * (1f - p()))) })
        if (focused) {
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    .padding(start = 8.dp, end = 8.dp, top = 22.dp, bottom = 8.dp),
            ) {
                BasicText(
                    item.title,
                    style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Palette.Text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    item.subtitle,
                    style = TextStyle(fontFamily = Inter, fontSize = 10.sp, color = Palette.TextDim),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun MediaBackdrop(item: MediaItem?, blur: Int = 1, onCover: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    val url = item?.takeIf { it.source != Source.Recent }?.let { it.backdropUrl ?: it.thumbUrl }
    // Titel, dessen Bild nicht lädt: ausblenden statt das Bild des vorigen Titels stehen zu lassen
    var missing by remember { mutableStateOf<String?>(null) }
    // Altes Bild bleibt, bis das neue da ist (sonst blitzt der Hintergrund auf); beim schnellen Durchscrollen lädt nur die Karte, auf der man stehen bleibt
    val image by produceState(url?.let { MediaImages.peekBackdrop(it, blur) }?.asImageBitmap(), url, blur, MediaImages.generation) {
        if (url == null) {
            // Nach dem Ausblenden loslassen: das scharfe Bild (bis 8 MB) liegt außerhalb des Zwischenspeichers
            kotlinx.coroutines.delay(800)
            value = null
            return@produceState
        }
        MediaImages.peekBackdrop(url, blur)?.let { missing = null; if (value?.asAndroidBitmap() !== it) value = it.asImageBitmap(); return@produceState }
        kotlinx.coroutines.delay(200)
        val loaded = MediaImages.backdrop(context, url, blur)
        if (loaded != null) {
            missing = null
            if (value?.asAndroidBitmap() !== loaded) value = loaded.asImageBitmap()
        } else {
            missing = url
            kotlinx.coroutines.delay(800)
            value = null
        }
    }
    val alpha by animateFloatAsState(if (url != null && image != null && missing != url) 1f else 0f, tween(700), label = "mediaBackdrop")
    // Voll sichtbar deckt das Bild den Hintergrund ganz zu: dessen Animation darf dann ruhen
    val covers = alpha >= 1f && image != null
    val cover by rememberUpdatedState(onCover)
    DisposableEffect(covers) {
        cover(covers)
        onDispose { cover(false) }
    }
    val shown = image ?: return
    if (alpha <= 0f) return
    Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }) {
        Crossfade(targetState = shown, animationSpec = tween(600), label = "mediaImage") { img ->
            Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Palette.Base.copy(alpha = 0.62f), Palette.Base.copy(alpha = 0.42f), Palette.Base.copy(alpha = 0.88f)),
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.Transparent, Palette.Base.copy(alpha = 0.6f)),
                        center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.7f,
                    ),
                )
            },
        )
    }
}

fun sourceStatus(context: android.content.Context, config: LauncherConfig, source: Source): String = when {
    source == Source.Recent && !RecentApps.granted(context) -> tr("Freigabe fehlt", "Access missing")
    source == Source.Latest && !Shelves.connected(context, source) -> tr("Braucht Jellyfin", "Needs Jellyfin")
    !Shelves.connected(context, source) -> tr("Nicht verbunden", "Not connected")
    source == Source.Latest && config.rowOn(source) -> config.latestLayout.label
    !config.rowOn(source) -> tr("Aus", "Off")
    source == Source.Recent -> tr("An", "On")
    else -> Shelves.serverName(context, source).orEmpty()
}

@Composable
fun SourceSheet(
    source: Source,
    config: LauncherConfig,
    onChange: (LauncherConfig) -> Unit,
    onConnect: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    Shelves.revision
    var recheck by remember { mutableStateOf(0) }
    val connected = remember(recheck, Shelves.revision) { Shelves.connected(context, source) }
    val position = config.rowOrder.indexOf(source)
    SideSheet(title = source.label, subtitle = sourceStatus(context, config, source)) {
        when {
            source == Source.Recent && !connected -> {
                Note(tr(
                    "Zeigt die zuletzt geöffneten Apps, zum Beispiel Netflix, Disney+ oder Prime Video. Dafür braucht der Launcher einmalig Zugriff auf die Nutzungsstatistik:",
                    "Shows the apps you opened last, for example Netflix, Disney+ or Prime Video. For this the launcher needs one-time access to usage statistics:",
                ))
                Note("adb shell appops set dev.hiarni.gimbo.launcher GET_USAGE_STATS allow", mono = true)
                SheetRow(tr("Erneut prüfen", "Check again"), autoFocus = true) {
                    recheck++
                    Shelves.changed()
                }
                SheetRow(tr("Systemeinstellung öffnen", "Open system setting")) { RecentApps.openAccessSettings(context) }
            }
            !connected -> {
                SheetRow(
                    if (source == Source.Latest) tr("Mit Jellyfin verbinden", "Connect to Jellyfin") else tr("Verbinden", "Connect"),
                    autoFocus = true,
                    onClick = onConnect,
                )
                Note(sourceHint(source))
            }
            source == Source.Latest -> {
                ToggleRow(tr("Zeigen", "Show"), config.rowOn(source)) { onChange(config.withRowOn(source, it)) }
                if (config.rowOn(source)) {
                    SheetSection(tr("Anordnung", "Layout"))
                    ChoiceRow(dev.hiarni.gimbo.launcher.LatestLayout.entries.map { it.label }, config.latestLayout.ordinal) {
                        onChange(config.copy(latestLayout = dev.hiarni.gimbo.launcher.LatestLayout.entries[it]))
                    }
                    Note(when (config.latestLayout) {
                        dev.hiarni.gimbo.launcher.LatestLayout.Daneben -> tr("Rechts neben der ersten Reihe; mit dem Steuerkreuz am Rand hinüber.", "To the right of the first row; move across at the edge with the D-pad.")
                        dev.hiarni.gimbo.launcher.LatestLayout.Darunter -> tr("Als eigene Reihe; die Position bestimmt die Reihenfolge unten.", "As its own row; its position follows the order below.")
                        dev.hiarni.gimbo.launcher.LatestLayout.Umschalter -> tr("In der ersten Reihe; nach oben zu den Überschriften und dort wechseln.", "In the first row; go up to the headings and switch there.")
                    })
                    ToggleRow(tr("Plakate statt Querformat", "Posters instead of landscape"), config.latestPosters) { onChange(config.copy(latestPosters = it)) }
                    // Die Anzahl steht in den Einstellungen unter „Einträge je Reihe“ (neben der für Weiterschauen)
                }
            }
            else -> {
                ToggleRow(tr("In Weiterschauen zeigen", "Show in Continue watching"), config.rowOn(source)) {
                    onChange(config.withRowOn(source, it))
                }
            }
        }
        SheetSection(tr("Reihenfolge", "Order"))
        SheetRow(tr("Nach oben", "Move up"), value = "${position + 1} / ${config.rowOrder.size}") { onChange(config.moveRow(source, -1)) }
        SheetRow(tr("Nach unten", "Move down")) { onChange(config.moveRow(source, 1)) }
        if (connected && source != Source.Recent && source != Source.Latest) {
            SheetSection(tr("Verbindung", "Connection"))
            SheetRow(tr("Server", "Server"), value = Shelves.serverName(context, source), onClick = onConnect)
            SheetRow(tr("Abmelden", "Sign out"), danger = true, onClick = onSignOut)
            Note(sourceHint(source))
        }
    }
}

private fun sourceHint(source: Source): String = when (source) {
    Source.Jellyfin -> tr("Öffnet Titel direkt in der Jellyfin-App.", "Opens titles directly in the Jellyfin app.")
    Source.Ephyro -> tr(
        "Öffnet Titel direkt in Ephyro. Eigene Anmeldung am Jellyfin-Server, unabhängig von Jellyfin.",
        "Opens titles directly in Ephyro. Signs in to the Jellyfin server on its own, independent of Jellyfin.",
    )
    Source.Latest -> tr(
        "Neue, noch nicht gesehene Filme und Folgen von deinem Jellyfin- oder Emby-Server.",
        "New, unwatched movies and episodes from your Jellyfin or Emby server.",
    )
    Source.Emby -> tr("Öffnet die Emby-App. Die Liste kommt vom eigenen Emby-Server.", "Opens the Emby app. The list comes from your own Emby server.")
    Source.Plex -> tr("Anmeldung über plex.tv/link. Öffnet Titel in der Plex-App.", "Sign in via plex.tv/link. Opens titles in the Plex app.")
    Source.Kodi -> tr(
        "Kodi muss die Fernsteuerung erlauben: Einstellungen › Dienste › Steuerung › Fernsteuerung über HTTP. Die Liste aktualisiert sich, solange Kodi läuft.",
        "Kodi must allow remote control: Settings › Services › Control › Allow remote control via HTTP. The list updates while Kodi is running.",
    )
    Source.Recent -> ""
}

@Composable
private fun Note(text: String, mono: Boolean = false) {
    if (text.isEmpty()) return
    BasicText(text, style = RowValue.copy(color = Palette.TextDim, fontFamily = if (mono) Mono else Inter, fontSize = if (mono) 15.sp else RowValue.fontSize))
}

@Composable
fun ServerSetupSheet(client: MediaServerClient, onConnected: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val name = client.source.title

    var servers by remember { mutableStateOf<List<JellyfinServer>?>(null) }
    var server by remember { mutableStateOf<String?>(null) }
    var serverName by remember { mutableStateOf("") }
    var code by remember { mutableStateOf<QuickConnectCode?>(null) }
    var usePassword by remember { mutableStateOf(false) }
    var expired by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var typedAddress by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { servers = client.discover(context) }

    LaunchedEffect(code) {
        val qc = code ?: return@LaunchedEffect
        val address = server ?: return@LaunchedEffect
        val deadline = System.currentTimeMillis() + 9 * 60_000L
        while (System.currentTimeMillis() < deadline) {
            delay(2_000)
            if (client.quickConnectApproved(address, qc.secret)) {
                // Nicht abbrechbar: das Konto wird beim Anmelden gespeichert, dann soll auch die Reihe angehen
                val done = withContext(NonCancellable) {
                    (client.quickConnectFinish(context, address, serverName, qc.secret) != null).also { if (it) onConnected() }
                }
                if (!done) {
                    error = tr("Anmeldung fehlgeschlagen. Bitte noch einmal versuchen.", "Sign-in failed. Please try again.")
                    // verbrauchten Code nicht weiter als „wartet“ zeigen, sondern einen neuen anbieten
                    code = null
                    expired = true
                }
                return@LaunchedEffect
            }
        }
        code = null
        expired = true
    }

    fun newCode() {
        val address = server ?: return
        scope.launch {
            busy = true
            error = null
            expired = false
            code = client.quickConnectStart(context, address)
            // Kein Code: ausgeschaltet (dann mit Passwort) oder Server gerade nicht erreichbar (dann später noch einmal)
            if (code == null) {
                if (client.check(address) != null) usePassword = true
                else {
                    error = trf("{0} ist gerade nicht erreichbar.", "{0} can't be reached right now.", serverName)
                    expired = true
                }
            }
            busy = false
        }
    }

    fun select(address: String, label: String?) {
        scope.launch {
            busy = true
            error = null
            val found = label ?: client.check(address)
            if (found == null) {
                error = trf("Unter {0} antwortet kein {1}-Server.", "No {1} server responds at {0}.", address, client.serverTitle)
            } else {
                val qc = client.quickConnectStart(context, address)
                if (qc == null && client.check(address) == null) {
                    error = trf("{0} ist gerade nicht erreichbar.", "{0} can't be reached right now.", found)
                } else {
                    server = address
                    serverName = found
                    code = qc
                    usePassword = qc == null
                }
            }
            busy = false
        }
    }

    val subtitle = when {
        server == null -> tr("Server im Heimnetz wählen", "Choose a server on your home network")
        usePassword -> trf("{0} · mit Benutzer und Passwort", "{0} · with username and password", serverName)
        else -> serverName
    }

    SideSheet(title = trf("{0} verbinden", "Connect {0}", name), subtitle = subtitle) {
        error?.let { BasicText(it, style = RowValue.copy(color = Color(0xFFFF8A80))) }

        when {
            busy -> BasicText(tr("Einen Moment …", "One moment …"), style = RowValue.copy(color = Palette.TextDim))

            server == null -> {
                val list = servers
                if (list == null) {
                    BasicText(trf("Suche {0} im Heimnetz …", "Searching for {0} on your home network …", client.serverTitle), style = RowValue.copy(color = Palette.TextDim))
                } else {
                    list.forEachIndexed { i, s ->
                        SheetRow(s.name, value = s.address.substringAfter("://"), autoFocus = i == 0 && !TextEditing.active) { select(s.address, s.name) }
                    }
                    if (list.isEmpty()) {
                        BasicText(tr("Kein Server gefunden. Adresse selbst eingeben:", "No server found. Enter the address manually:"), style = RowValue.copy(color = Palette.TextDim))
                    }
                }
                NameRow(tr("Adresse eingeben", "Enter address"), value = typedAddress.ifEmpty { tr("z. B. 192.168.178.20", "e.g. 192.168.178.20") }, initialText = typedAddress) { input ->
                    if (input.isNotBlank() && !input.startsWith(tr("z. B.", "e.g."))) {
                        typedAddress = input.trim()
                        select(client.normalize(input), null)
                    }
                }
            }

            expired && !usePassword -> {
                // Nach fehlgeschlagener Anmeldung steht oben schon der Grund; der Code ist dann nicht abgelaufen
                if (error == null) BasicText(tr("Der Code ist abgelaufen.", "The code has expired."), style = RowValue.copy(color = Palette.TextDim))
                SheetRow(tr("Neuen Code anzeigen", "Show new code"), autoFocus = true) { newCode() }
                SheetRow(tr("Mit Passwort anmelden", "Sign in with password")) {
                    expired = false
                    usePassword = true
                }
            }

            !usePassword && code != null -> {
                BasicText(
                    tr("Code in Jellyfin am Handy oder PC eingeben: Einstellungen › Quick Connect", "Enter the code in Jellyfin on your phone or PC: Settings › Quick Connect"),
                    style = RowValue.copy(color = Palette.TextDim),
                )
                BigCode(code!!.code.chunked(3).joinToString(" "))
                BasicText(tr("Wartet auf Bestätigung …", "Waiting for confirmation …"), style = RowValue.copy(color = Palette.TextFaint, textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                SheetRow(tr("Stattdessen mit Passwort anmelden", "Sign in with password instead"), autoFocus = true) {
                    code = null
                    usePassword = true
                }
            }

            else -> {
                NameRow(tr("Benutzer", "Username"), value = user.ifEmpty { tr("Name eingeben", "Enter name") }, initialText = user, startEditing = user.isEmpty()) { user = it.takeUnless { v -> v == tr("Name eingeben", "Enter name") } ?: "" }
                NameRow(tr("Passwort", "Password"), value = password, initialText = password, secret = true) { password = it }
                SheetRow(tr("Anmelden", "Sign in"), autoFocus = remember { user.isNotEmpty() }) {
                    val address = server ?: return@SheetRow
                    // Nicht abbrechbar: Zurück während der Anfrage ließe ein gespeichertes Konto ohne eingeschaltete Reihe zurück
                    scope.launch(NonCancellable) {
                        busy = true
                        error = null
                        val ok = client.passwordLogin(context, address, serverName, user, password) != null
                        busy = false
                        error = when {
                            ok -> null
                            client.lastLoginCode == 401 || client.lastLoginCode == 403 ->
                                tr("Benutzer oder Passwort stimmt nicht.", "Username or password is incorrect.")
                            else -> tr("Server antwortet nicht. Bitte später erneut versuchen.", "The server isn't responding. Please try again later.")
                        }
                        if (ok) onConnected()
                    }
                }
            }
        }
    }
}

@Composable
private fun BigCode(text: String) {
    BasicText(
        text,
        style = TextStyle(
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 64.sp,
            letterSpacing = 6.sp,
            color = Palette.Text,
            textAlign = TextAlign.Center,
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
    )
}

@Composable
fun PlexSetupSheet(onConnected: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf<PlexPin?>(null) }
    var token by remember { mutableStateOf<String?>(null) }
    var servers by remember { mutableStateOf<List<PlexServer>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }

    fun choose(server: PlexServer) {
        val t = token ?: return
        busy = true
        scope.launch(NonCancellable) {
            error = null
            if (Plex.connect(context, t, server)) onConnected()
            else error = trf("{0} ist gerade nicht erreichbar.", "{0} can't be reached right now.", server.name)
            busy = false
        }
    }

    LaunchedEffect(attempt) {
        error = null
        // Schon bestätigt (nur Server schlief oder plex.tv hakte): beim Wiederholen keinen neuen Code verlangen
        val t = token ?: run {
            pin = Plex.startPin(context)
            val p = pin ?: run {
                error = tr("Keine Verbindung zu plex.tv", "Can't reach plex.tv")
                return@LaunchedEffect
            }
            val deadline = System.currentTimeMillis() + 15 * 60_000L
            var got: String? = null
            while (got == null && System.currentTimeMillis() < deadline) {
                delay(2_000)
                got = Plex.pinToken(context, p)
            }
            got ?: run {
                pin = null
                error = tr("Der Code ist abgelaufen.", "The code has expired.")
                return@LaunchedEffect
            }
        }
        token = t
        busy = true
        val found = Plex.servers(context, t)
        busy = false
        val list = found.orEmpty()
        servers = list
        when {
            found == null -> error = tr("Keine Verbindung zu plex.tv", "Can't reach plex.tv")
            list.isEmpty() -> {
                // Auch ein von plex.tv nicht mehr angenommener Zugang landet hier: neu anmelden lassen, den verbrauchten Code nicht mehr zeigen
                token = null
                pin = null
                error = tr("Kein Plex-Server in diesem Konto gefunden.", "No Plex server found in this account.")
            }
            list.size == 1 -> choose(list.first())
        }
    }

    SideSheet(title = trf("{0} verbinden", "Connect {0}", "Plex"), subtitle = tr("Anmeldung mit dem Plex-Konto", "Sign in with your Plex account")) {
        error?.let { BasicText(it, style = RowValue.copy(color = Color(0xFFFF8A80))) }
        val list = servers
        when {
            busy -> BasicText(tr("Einen Moment …", "One moment …"), style = RowValue.copy(color = Palette.TextDim))
            // Auch ein einzelner Server bleibt nach einem Fehlschlag wählbar
            list != null && list.isNotEmpty() -> {
                BasicText(tr("Server wählen:", "Choose a server:"), style = RowValue.copy(color = Palette.TextDim))
                list.forEachIndexed { i, s -> SheetRow(s.name, autoFocus = i == 0) { choose(s) } }
            }
            pin != null && token == null -> {
                BasicText(
                    tr("Am Handy oder PC plex.tv/link öffnen, anmelden und diesen Code eingeben:", "On your phone or PC, open plex.tv/link, sign in and enter this code:"),
                    style = RowValue.copy(color = Palette.TextDim),
                )
                BigCode(pin!!.code)
                BasicText(tr("Wartet auf Bestätigung …", "Waiting for confirmation …"), style = RowValue.copy(color = Palette.TextFaint, textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
            }
            pin == null && error == null -> BasicText(tr("Einen Moment …", "One moment …"), style = RowValue.copy(color = Palette.TextDim))
        }
        if (error != null) SheetRow(tr("Erneut versuchen", "Try again"), autoFocus = true) {
            servers = null
            attempt++
        }
    }
}

@Composable
fun KodiSetupSheet(onConnected: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val start = remember { Kodi.draft(context) }
    var host by remember { mutableStateOf(start.host) }
    var port by remember { mutableStateOf(start.port.toString()) }
    var user by remember { mutableStateOf(start.user) }
    var password by remember { mutableStateOf(start.password) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    SideSheet(title = trf("{0} verbinden", "Connect {0}", "Kodi"), subtitle = tr("Kodi auf diesem Fire TV oder im Heimnetz", "Kodi on this Fire TV or on your home network")) {
        error?.let { BasicText(it, style = RowValue.copy(color = Color(0xFFFF8A80))) }
        NameRow(tr("Adresse", "Address"), value = host, initialText = host) { host = it.trim().ifEmpty { "127.0.0.1" } }
        NameRow(tr("Port", "Port"), value = port, initialText = port) { port = it.filter(Char::isDigit).ifEmpty { "8080" } }
        NameRow(tr("Benutzer", "Username"), value = user, initialText = user) { user = it.trim() }
        NameRow(tr("Passwort", "Password"), value = password, initialText = password, secret = true) { password = it }
        SheetRow(if (busy) tr("Einen Moment …", "One moment …") else tr("Verbinden", "Connect"), autoFocus = true) {
            if (busy) return@SheetRow
            val (h, p) = Kodi.parseHost(host)
            val account = KodiAccount(h, p ?: port.toIntOrNull()?.takeIf { it in 1..65535 } ?: 8080, user, password)
            scope.launch {
                busy = true
                error = null
                val result = Kodi.check(account)
                busy = false
                when (result) {
                    200 -> {
                        Kodi.save(context, account)
                        onConnected()
                    }
                    401 -> error = tr("Benutzer oder Passwort stimmt nicht.", "Username or password is incorrect.")
                    else -> error = tr("Kodi antwortet nicht. Läuft Kodi, und ist die Fernsteuerung über HTTP erlaubt?", "Kodi isn't responding. Is Kodi running, and is remote control via HTTP allowed?")
                }
            }
        }
        Note(sourceHint(Source.Kodi))
    }
}

// Leiser Schatten unter Texten, damit sie auf jedem Hintergrund (auch hellen Bildern) lesbar bleiben
internal val TextShade = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 10f)
private val RowHeading = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Palette.Text, shadow = TextShade)
private val RowTag = TextStyle(
    fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 1.4.sp,
    color = Palette.Text.copy(alpha = 0.5f), shadow = TextShade,
)
