package dev.hiarni.gimbo.launcher.ui

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.hiarni.gimbo.launcher.HdmiInputs
import dev.hiarni.gimbo.launcher.HdmiInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hiarni.gimbo.launcher.AppLanguage
import dev.hiarni.gimbo.launcher.Backdrop
import dev.hiarni.gimbo.launcher.BuiltIn
import dev.hiarni.gimbo.launcher.InstalledApp
import dev.hiarni.gimbo.launcher.InstalledApps
import dev.hiarni.gimbo.launcher.LauncherConfig
import dev.hiarni.gimbo.launcher.Tile
import dev.hiarni.gimbo.launcher.TileColors
import dev.hiarni.gimbo.launcher.TileImages
import dev.hiarni.gimbo.launcher.TileSize
import dev.hiarni.gimbo.launcher.TileStore
import dev.hiarni.gimbo.launcher.TileStyle
import dev.hiarni.gimbo.launcher.UpdateState
import dev.hiarni.gimbo.launcher.Updater
import dev.hiarni.gimbo.launcher.WeatherPlace
import dev.hiarni.gimbo.launcher.WeatherRepository
import dev.hiarni.gimbo.launcher.tr
import dev.hiarni.gimbo.launcher.trf
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TileMenuSheet(
    tile: Tile,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onAppUpdates: () -> Unit = {},
) {
    val update = dev.hiarni.gimbo.launcher.AppUpdates.updates.firstOrNull { it.pkg == tile.packageName }
    SideSheet(title = tile.label, width = 460.dp) {
        if (update != null) {
            SheetRow(tr("Update installieren", "Install update"), value = update.change, autoFocus = true, onClick = onAppUpdates)
        }
        SheetRow(tr("Bearbeiten", "Edit"), autoFocus = update == null, onClick = onEdit)
        SheetRow(tr("Verschieben", "Move"), onClick = onMove)
        SheetRow(tr("App hinzufügen", "Add app"), onClick = onAdd)
        // Aus dem Appstore: kein Update, aber der Wechsel auf die GitHub-Version (erklärt in den App-Updates)
        dev.hiarni.gimbo.launcher.AppUpdates.switches.firstOrNull { it.pkg == tile.packageName }?.let { s ->
            SheetRow(tr("Zu GitHub wechseln", "Switch to GitHub"), value = s.change, onClick = onAppUpdates)
        }
        Box(Modifier.padding(top = 12.dp)) { SheetRow(tr("Entfernen", "Remove"), danger = true, onClick = onRemove) }
    }
}

@Composable
fun EditTileSheet(
    tile: Tile,
    onChange: (Tile) -> Unit,
    onPickApp: () -> Unit,
    onPickImage: () -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val appLabel = remember(tile.packageName) {
        InstalledApps.label(context.packageManager, tile.packageName) ?: tr("Nicht installiert", "Not installed")
    }
    val styles = remember(tile.packageName) { TileStore.availableStyles(context, tile.packageName) }

    SideSheet(title = tr("Kachel bearbeiten", "Edit tile")) {
        TilePreview(tile)

        SheetSection(tr("App", "App"))
        SheetRow(tr("App", "App"), value = appLabel, autoFocus = true, onClick = onPickApp)
        NameRow(tr("Name", "Name"), tile.label) { onChange(tile.copy(label = it)) }

        SheetSection(tr("Darstellung", "Appearance"))
        ChoiceRow(styles.map { it.label }, styles.indexOf(tile.style).coerceAtLeast(0)) { i ->
            val style = styles[i]
            onChange(tile.copy(style = style))
            if (style == TileStyle.Image && tile.imagePath == null) onPickImage()
        }
        if (tile.style == TileStyle.Image) {
            SheetRow(tr("Bild", "Image"), value = if (tile.imagePath == null) tr("Wählen", "Choose") else tr("Ändern", "Change"), onClick = onPickImage)
        }
        if (tile.style != TileStyle.Gimbo) {
            ToggleRow(tr("Name auf der Kachel", "Name on tile"), tile.showLabel) { onChange(tile.copy(showLabel = it)) }
            SheetSection(tr("Farbe", "Color"))
            ColorRow(TileColors, tile.color) { onChange(tile.copy(color = it)) }
        }

        Box(Modifier.padding(top = 16.dp)) { SheetRow(tr("Fertig", "Done"), onClick = onDone) }
        SheetRow(tr("Entfernen", "Remove"), danger = true, onClick = onRemove)
    }
}

@Composable
private fun TilePreview(tile: Tile) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(coverShape(TileRadius)),
    ) {
        val scale = maxWidth / 384.dp
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density * scale, d.fontScale)) {
            TileFace(tile)
        }
    }
}

@Composable
fun AppPickerSheet(title: String, current: String?, onPick: (InstalledApp) -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(Shot.apps) {
        value = withContext(Dispatchers.IO) { InstalledApps.list(context) }
    }
    SideSheet(title = title, scrollable = false) {
        val list = apps
        if (list == null) {
            BasicText(tr("Apps werden geladen …", "Loading apps…"), style = RowValue.copy(color = Palette.TextDim))
            return@SideSheet
        }
        val focusIndex = list.indexOfFirst { it.packageName == current }.coerceAtLeast(0)
        LazyColumn(
            state = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = focusIndex),
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            itemsIndexed(list, key = { _, app -> app.packageName }) { i, app ->
                SheetRow(
                    title = app.label,
                    value = if (app.packageName == current) tr("Aktuell", "Current") else null,
                    autoFocus = i == focusIndex,
                    leading = { AppIcon(app.packageName) },
                ) { onPick(app) }
            }
        }
    }
}

@Composable
private fun AppIcon(pkg: String) {
    val context = LocalContext.current
    val icon by rememberBitmap(
        pkg,
        peek = { dev.hiarni.gimbo.launcher.ImageCache.peek(InstalledApps.iconKey(pkg)) },
        load = { InstalledApps.icon(context.packageManager, pkg) },
    )
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.08f))) {
        icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
fun ImagePickerSheet(
    title: String,
    requestAccess: ((Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    onPick: (Uri) -> Unit,
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { requestAccess { granted = it } }

    val images by produceState<List<Uri>?>(null, granted) {
        if (granted == true) value = withContext(Dispatchers.IO) { TileImages.recent(context) }
    }

    SideSheet(title = title, subtitle = tr("Neueste Bilder vom Fire TV, z. B. aus dem Download-Ordner", "Recent images on the Fire TV, e.g. from the Download folder"), width = 620.dp, scrollable = false) {
        when {
            granted == false -> {
                Hint(tr("Ohne Zugriff auf Bilder geht es nicht. Bei der Abfrage „Zulassen“ wählen.", "Image access is required. Choose “Allow” when asked."))
                SheetRow(tr("Erneut erlauben", "Allow again"), autoFocus = true) {
                    granted = null
                    requestAccess { granted = it }
                }
                SheetRow(tr("Zurück", "Back"), onClick = onBack)
            }
            images == null -> {
                Hint(tr("Bilder werden geladen …", "Loading images…"))
                SheetRow(tr("Zurück", "Back"), autoFocus = true, onClick = onBack)
            }
            images!!.isEmpty() -> {
                Hint(tr("Keine Bilder gefunden. Bilder z. B. mit der Downloader-App in den Download-Ordner laden.", "No images found. Load images into the Download folder, e.g. with the Downloader app."))
                SheetRow(tr("Zurück", "Back"), autoFocus = true, onClick = onBack)
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(6.dp),
            ) {
                itemsIndexed(images!!) { i, uri -> Thumb(uri, autoFocus = i == 0) { onPick(uri) } }
            }
        }
    }
}

@Composable
fun AmbientSheet(
    config: LauncherConfig,
    onChange: (LauncherConfig) -> Unit,
    onTryNow: () -> Unit,
    onRequestImages: ((Boolean) -> Unit) -> Unit = { it(false) },
) {
    val context = LocalContext.current
    var imagesOk by remember { mutableStateOf(dev.hiarni.gimbo.launcher.AmbientPhotos.canReadDevice(context)) }
    var saverOn by remember { mutableStateOf(dev.hiarni.gimbo.launcher.Screensaver.isGimbo(context)) }
    SideSheet(
        title = tr("Ruhemodus", "Ambient mode"),
        subtitle = tr("Gimbos Bildschirmschoner, wenn eine Weile keine Taste gedrückt wird", "Gimbo's screensaver after a while without a key press"),
    ) {
        SheetSection(tr("Starten nach", "Start after"))
        val starts = listOf(0, 5, 10, 30)
        ChoiceRow(
            listOf(tr("Aus", "Off"), tr("5 Min", "5 min"), tr("10 Min", "10 min"), tr("30 Min", "30 min")),
            starts.indexOf(config.ambientMinutes).coerceAtLeast(0),
            autoFocus = true,
        ) { onChange(config.copy(ambientMinutes = starts[it])) }
        if (config.ambientMinutes > 0) {
            SheetSection(tr("Hintergrund", "Background"))
            val backgrounds = dev.hiarni.gimbo.launcher.AmbientBackground.entries
            ChoiceRow(backgrounds.map { it.label }, backgrounds.indexOf(config.ambientBackground)) {
                onChange(config.copy(ambientBackground = backgrounds[it]))
            }
            if (config.ambientBackground == dev.hiarni.gimbo.launcher.AmbientBackground.Medien) {
                Hint(tr("Zeigt nacheinander die Bilder deiner Weiterschauen-Titel", "Shows the images of your continue watching titles one after another"))
            }
            if (config.ambientBackground == dev.hiarni.gimbo.launcher.AmbientBackground.Fotos) {
                SheetSection(tr("Fotos aus", "Photos from"))
                val sources = dev.hiarni.gimbo.launcher.PhotoSource.entries
                ChoiceRow(sources.map { it.label }, config.ambientPhotoSource.ordinal) { onChange(config.copy(ambientPhotoSource = sources[it])) }
                // Wie viele Fotos die Quelle liefert (null: wird gezählt)
                val found by produceState<Int?>(null, config.ambientPhotoSource, imagesOk) {
                    value = null
                    value = dev.hiarni.gimbo.launcher.AmbientPhotos.load(context, config.ambientPhotoSource).size
                }
                found?.let { n ->
                    Hint(
                        if (n == 1) tr("1 Foto gefunden", "1 photo found")
                        else if (n > 0) trf("{0} Fotos gefunden", "{0} photos found", n)
                        else if (config.ambientPhotoSource == dev.hiarni.gimbo.launcher.PhotoSource.Jellyfin) tr(
                            "Keine Fotos gefunden. In Jellyfin eine Bibliothek vom Typ „Fotos“ anlegen. Bis dahin zeigt der Ruhemodus die Weiterschauen-Bilder.",
                            "No photos found. Create a library of type Photos in Jellyfin. Until then ambient mode shows the continue watching images.",
                        ) else tr(
                            "Keine Bilder gefunden. Bis dahin zeigt der Ruhemodus die Weiterschauen-Bilder.",
                            "No pictures found. Until then ambient mode shows the continue watching images.",
                        ),
                    )
                }
                when (config.ambientPhotoSource) {
                    // Verbunden: die Zahl der gefundenen Fotos (oben) sagt genug
                    dev.hiarni.gimbo.launcher.PhotoSource.Jellyfin -> if (!dev.hiarni.gimbo.launcher.Shelves.connected(context, dev.hiarni.gimbo.launcher.Source.Latest)) {
                        Hint(tr("Erst Jellyfin verbinden: Einstellungen › Weiterschauen › Jellyfin", "Connect Jellyfin first: Settings › Continue watching › Jellyfin"))
                    }
                    dev.hiarni.gimbo.launcher.PhotoSource.Geraet -> if (imagesOk) {
                        Hint(tr("Bilder vom Fire TV (z. B. per USB oder „Send Files to TV“ kopiert)", "Pictures on the Fire TV (e.g. copied via USB or Send Files to TV)"))
                    } else {
                        val focus = androidx.compose.ui.platform.LocalFocusManager.current
                        SheetRow(tr("Zugriff auf Bilder erlauben", "Allow access to pictures")) {
                            onRequestImages {
                                // Erlaubt: die Zeile wird zum Hinweis, der Fokus geht vorher auf die nächste
                                if (it) focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                                imagesOk = it
                            }
                        }
                    }
                }
                SheetSection(tr("Wechsel", "Change every"))
                val seconds = listOf(10, 20, 40, 60)
                ChoiceRow(
                    listOf("10 s", "20 s", "40 s", tr("1 Min", "1 min")),
                    seconds.indexOf(config.ambientPhotoSeconds).let { if (it < 0) 1 else it },
                ) { onChange(config.copy(ambientPhotoSeconds = seconds[it])) }
                ToggleRow(tr("Album und Datum zeigen", "Show album and date"), config.ambientPhotoCaption) { onChange(config.copy(ambientPhotoCaption = it)) }
            }
            SheetSection(tr("Helligkeit", "Brightness"))
            val levels = listOf(100, 75, 45)
            ChoiceRow(
                listOf(tr("Hell", "Bright"), tr("Mittel", "Medium"), tr("Dunkel", "Dark")),
                levels.indexOf(config.ambientBrightness).let { if (it < 0) 1 else it },
            ) { onChange(config.copy(ambientBrightness = levels[it])) }
            ToggleRow(tr("Nachts dunkler (22–6 Uhr)", "Darker at night (10 pm–6 am)"), config.ambientNightDim) { onChange(config.copy(ambientNightDim = it)) }
            SheetSection(tr("Anzeige", "Display"))
            ToggleRow(tr("Wetter zeigen", "Show weather"), config.ambientWeather) { onChange(config.copy(ambientWeather = it)) }
            ToggleRow(tr("Uhr wandert (Einbrennschutz)", "Clock moves (burn-in protection)"), config.ambientWander) { onChange(config.copy(ambientWander = it)) }
            SheetSection(tr("Bildschirm aus nach", "Screen off after"))
            val offs = listOf(30, 60, 120, 0)
            ChoiceRow(
                listOf(tr("30 Min", "30 min"), tr("1 Std", "1 h"), tr("2 Std", "2 h"), tr("Nie", "Never")),
                offs.indexOf(config.ambientScreenOff).coerceAtLeast(0),
            ) { onChange(config.copy(ambientScreenOff = offs[it])) }
            if (config.ambientScreenOff == 0) {
                Hint(tr("Fire OS schaltet den Bildschirm dann nicht mehr ab; Uhr wandert schützt vor Einbrennen", "Fire OS then never turns the screen off; moving clock protects against burn-in"))
            }
            Spacer(Modifier.height(8.dp))
            SheetRow(tr("Jetzt ansehen", "Try it now"), value = tr("beliebige Taste beendet", "any key ends it"), onClick = onTryNow)
        }
        // Auch über Apps (z. B. pausierter Film): als Bildschirmschoner von Fire OS
        SheetSection(tr("Bildschirmschoner von Fire OS", "Fire OS screensaver"))
        // Fire OS 5–7 starten ihren Bildschirmschoner selbst und übergehen einen eingetragenen (auf dem Stick 4K geprüft)
        if (android.os.Build.VERSION.SDK_INT < 30) {
            Hint(tr("Auf diesem Fire TV verwaltet Fire OS den Bildschirmschoner selbst.", "On this Fire TV, Fire OS manages the screensaver itself."))
        } else if (dev.hiarni.gimbo.launcher.Screensaver.canSwitch(context)) {
            ToggleRow(tr("Gimbo als Bildschirmschoner", "Gimbo as screensaver"), saverOn) {
                if (dev.hiarni.gimbo.launcher.Screensaver.set(context, it)) saverOn = it
            }
            val start = remember { dev.hiarni.gimbo.launcher.Screensaver.startMinutes(context) }
            Hint(
                if (start == null) tr(
                    "Erscheint auch über Apps, zum Beispiel bei einem pausierten Film. Fire OS startet ihn derzeit nie; die Zeit stellst du in den Fire-TV-Einstellungen ein.",
                    "Also appears over apps, for example a paused movie. Fire OS currently never starts it; set the time in the Fire TV settings.",
                ) else trf(
                    "Erscheint auch über Apps, zum Beispiel bei einem pausierten Film, nach {0} Min ohne Taste (Zeit von Fire OS).",
                    "Also appears over apps, for example a paused movie, after {0} min without a key press (Fire OS timing).",
                    start,
                ),
            )
        } else {
            Hint(tr(
                "Erscheint dann auch über Apps, zum Beispiel bei einem pausierten Film. Fire OS erlaubt das nur mit einem Recht, das das Einrichtungsskript vergibt (erneut ausführen).",
                "Then also appears over apps, for example a paused movie. Fire OS only allows this with a permission the setup script grants (run it again).",
            ))
        }
    }
}

// Einrichtung: ADB an, Handy-App oder PC, am Fernseher „Zulassen“; der Stand aktualisiert sich alle 2 s.
// Fire OS lässt ADB nicht vom Gerät selbst zu, darum braucht es einmal ein Handy oder einen PC.
@Composable
fun SetupSheet() {
    val context = LocalContext.current
    val snapshot by produceState(dev.hiarni.gimbo.launcher.Setup.items(context) to dev.hiarni.gimbo.launcher.Setup.homeReady(context)) {
        while (true) {
            kotlinx.coroutines.delay(2_000)
            value = dev.hiarni.gimbo.launcher.Setup.items(context) to dev.hiarni.gimbo.launcher.Setup.homeReady(context)
        }
    }
    val items = snapshot.first
    val adbTitle = tr("ADB-Debugging", "ADB debugging")
    val adb = items.firstOrNull { it.title == adbTitle }?.ok == true
    val status = items.filter { it.title != adbTitle }
    // Fertig, sobald die Home-Taste ihre Rechte hat; fehlende Zugaben stehen nur im Stand
    val done = snapshot.second
    val ip = remember { dev.hiarni.gimbo.launcher.Setup.ipAddress() }
    SideSheet(
        title = tr("Einrichtung", "Setup"),
        subtitle = if (done && dev.hiarni.gimbo.launcher.HomeWatchService.logBlind) tr("Gimbo einmal neu starten", "Restart Gimbo once")
        else if (done) tr("Alles eingerichtet ✓", "All set up ✓")
        else tr("Einmalig nötig, damit die Home-Taste zu Gimbo führt", "Needed once so the Home button leads to Gimbo"),
        width = 620.dp,
    ) {
        if (!done) {
            SheetSection(tr("1 · ADB-Debugging einschalten", "1 · Turn on ADB debugging"))
            SheetRow(
                title = adbTitle,
                value = if (adb) tr("✓  An", "✓  On") else tr("Aus · OK drücken", "Off · press OK"),
                autoFocus = true,
                focusKey = "setup-adb",
            ) { dev.hiarni.gimbo.launcher.Setup.openDeveloperSettings(context) }
            if (!adb) Hint(tr(
                "Fehlen die Entwickleroptionen: unter „Info“ 7× auf den Gerätenamen drücken. Dann zurück, „Entwickleroptionen“ › „ADB-Debugging“ an.",
                "If developer options are missing: under “About”, press the device name 7 times. Then go back, “Developer options” › “ADB debugging” on.",
            ))
            SheetSection(tr("2 · Mit Handy oder PC einrichten", "2 · Set up from a phone or computer"))
            SetupQrCard()
            SheetSection(tr("3 · Am Fernseher „Zulassen“", "3 · Allow it on the TV"))
            Hint(tr(
                "Fragt der Fernseher „USB-Debugging zulassen?“: Haken bei „Von diesem Computer immer zulassen“, dann OK. Gimbo startet danach neu und ist fertig.",
                "When the TV asks “Allow USB debugging?”: tick “Always allow from this computer”, then OK. Gimbo then restarts and is done.",
            ))
        }
        SheetSection(tr("Stand", "Status"))
        status.forEachIndexed { i, item ->
            SheetRow(
                title = item.title,
                value = (if (item.ok) "✓  " else "✗  ") + item.hint,
                autoFocus = done && i == 0,
                focusKey = "setup-status-$i",
            ) {}
        }
        // Gekoppelte Home-Brücke (Fernseher, siehe README): vergessen, damit sich eine neu installierte Brücke koppeln kann
        var paired by remember { mutableStateOf(dev.hiarni.gimbo.launcher.RemoteHome.paired(context)) }
        val focus = androidx.compose.ui.platform.LocalFocusManager.current
        if (paired) SheetRow(tr("Home-Brücke", "Home bridge"), value = tr("Gekoppelt · OK: vergessen", "Paired · OK: forget"), focusKey = "setup-bridge") {
            dev.hiarni.gimbo.launcher.RemoteHome.forget(context)
            // Die Zeile verschwindet: vorher auf die Nachbarzeile, sonst springt der Fokus an den Seitenanfang
            focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Up)
            paired = false
        }
        // Dieselbe Brücke schickt ihren Schlüssel nur noch auf Wunsch (sonst könnte ihn sich ein Gerät mit der Kennung des Sticks holen)
        else if (dev.hiarni.gimbo.launcher.RemoteHome.wasForgotten) Hint(
            tr("Neu koppeln: in der Home-Brücke am Fernseher „Home an den Stick schicken“ drücken",
                "To pair again: press “Send Home to the stick” in the Home bridge on the TV"),
        )
        if (!done && ip != null) Hint(trf("Adresse dieses Fire TV: {0}", "Address of this Fire TV: {0}", ip))
        StorageSection()
    }
}

// QR-Code zur Einrichtungsseite; fokussierbar, damit die Liste beim Herunterblättern mitscrollt
@Composable
private fun SetupQrCard() {
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(160), label = "qr")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f + 0.06f * p))
            .border(2.dp, Color.White.copy(alpha = 0.6f * p), RoundedCornerShape(16.dp))
            .onFocusChanged { focused = it.isFocused }
            .tvClickable {}
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(dev.hiarni.gimbo.launcher.R.drawable.setup_qr),
            contentDescription = null,
            modifier = Modifier.size(150.dp).clip(RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(tr("Mit dem Handy scannen", "Scan with your phone"), style = RowValue.copy(color = Palette.Text, fontWeight = FontWeight.SemiBold))
            Hint(tr(
                "Die App „Gimbo Einrichtung“ findet den Fernseher und erledigt den Rest. Ohne Android-Handy: dieselbe Seite am PC öffnen.",
                "The “Gimbo Setup” app finds the TV and does the rest. No Android phone: open the same page on a computer.",
            ))
            BasicText("hiarni.github.io/Gimbo-Launcher", style = RowValue.copy(color = Palette.Text))
        }
    }
}

// Speicher: frei/gesamt, bei Platzmangel die Apps, die am meisten belegen (ab Fire OS 7), OK öffnet ihre App-Info
@Composable
private fun StorageSection() {
    val context = LocalContext.current
    val storage = remember { dev.hiarni.gimbo.launcher.Storage.summary() }
    val apps by produceState(emptyList<dev.hiarni.gimbo.launcher.Storage.AppUse>()) {
        value = withContext(Dispatchers.IO) { dev.hiarni.gimbo.launcher.Storage.biggestApps(context, 5) }
    }
    // Ohne Messwerte (sollte auf Geräten nicht vorkommen) den Bereich weglassen statt Striche zu zeigen
    if (storage.totalBytes <= 0L) return
    SheetSection(tr("Speicher", "Storage"))
    val low = storage.freeBytes < dev.hiarni.gimbo.launcher.Storage.LOW_BYTES
    SheetRow(
        tr("Interner Speicher", "Internal storage"),
        value = trf("{0} frei von {1}", "{0} free of {1}", dev.hiarni.gimbo.launcher.Storage.format(storage.freeBytes), dev.hiarni.gimbo.launcher.Storage.format(storage.totalBytes)),
    ) {}
    if (low) Hint(tr("Knapp: Updates und neue Apps können fehlschlagen. Cache der großen Apps leeren hilft meist.", "Low: updates and new apps may fail. Clearing the cache of large apps usually helps."))
    if (apps.isNotEmpty()) {
        SheetSection(tr("Am meisten belegt", "Using the most"))
        apps.forEach { a ->
            SheetRow(
                a.label,
                value = if (a.cacheBytes > 50L * 1024 * 1024) trf("{0} · Cache {1}", "{0} · cache {1}", dev.hiarni.gimbo.launcher.Storage.format(a.totalBytes), dev.hiarni.gimbo.launcher.Storage.format(a.cacheBytes))
                else dev.hiarni.gimbo.launcher.Storage.format(a.totalBytes),
            ) { dev.hiarni.gimbo.launcher.Storage.openAppInfo(context, a.pkg) }
        }
    }
}

@Composable
private fun Hint(text: String) {
    BasicText(text, style = RowValue.copy(color = Palette.TextDim))
}

@Composable
private fun Thumb(uri: Uri, autoFocus: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) { TileImages.thumbnail(context, uri)?.asImageBitmap() }
    }
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(160), label = "thumb")
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .focusRequester(rememberAutoFocus(autoFocus))
            .graphicsLayer { val s = 1f + 0.05f * p; scaleX = s; scaleY = s }
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(3.dp, Color.White.copy(alpha = 0.95f * p), RoundedCornerShape(14.dp))
            .onFocusChanged { focused = it.isFocused }
            .tvClickable(onClick = onClick),
    ) {
        bmp?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
fun SettingsSheet(
    config: LauncherConfig,
    onChange: (LauncherConfig) -> Unit,
    onAddApp: () -> Unit,
    onPickBackdropImage: () -> Unit,
    onPickBackdrop: () -> Unit,
    onPickWeatherPlace: () -> Unit,
    onPickClockStyle: () -> Unit,
    onPickSizes: () -> Unit,
    onPickWeatherStyle: () -> Unit,
    onFireTvSettings: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onSource: (dev.hiarni.gimbo.launcher.Source) -> Unit,
    onLicenses: () -> Unit,
    onGitHub: () -> Unit,
    onSetup: () -> Unit = {},
    onAmbient: () -> Unit = {},
    onPickLanguage: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdate: () -> Unit,
    onInputs: () -> Unit = {},
    onAppUpdates: () -> Unit = {},
) {
    val context = LocalContext.current
    val inputs by produceState(HdmiInputs.lastKnown()) { value = withContext(Dispatchers.IO) { HdmiInputs.list(context) } }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    SideSheet(title = "Launcher") {
        // Reihenfolge nach Häufigkeit: Kacheln und Reihen zuerst, Sicherung und Info am Ende
        SheetSection(tr("Kacheln", "Tiles"))
        SheetRow(tr("App hinzufügen", "Add app"), autoFocus = true, onClick = onAddApp)
        SheetRow(
            tr("Größen", "Sizes"),
            value = trf("Kacheln {0} %", "Tiles {0}%", (config.tileScale * 100).roundToInt()),
            onClick = onPickSizes,
        )
        ToggleRow(tr("Kacheln mit runden Ecken", "Tiles with round corners"), config.roundTiles) { onChange(config.copy(roundTiles = it)) }

        SheetSection(tr("Weiterschauen", "Continue watching"))
        dev.hiarni.gimbo.launcher.Shelves.revision
        // Je Dienst eine Gruppe; „Neu hinzugefügt“ ist keine eigene Quelle und steht eingerückt unter seinem Server (Jellyfin, sonst Emby)
        val latest = dev.hiarni.gimbo.launcher.Source.Latest
        val latestParent = dev.hiarni.gimbo.launcher.Shelves.latestFrom(context)
        config.rowOrder.filter { it != latest }.forEachIndexed { i, source ->
            if (i > 0) SheetDivider()
            SheetRow(source.label, value = sourceStatus(context, config, source)) { onSource(source) }
            if (source == latestParent) {
                SheetRow(
                    latest.label,
                    value = sourceStatus(context, config, latest),
                    leading = { BasicText("↳", style = RowValue.copy(color = Palette.TextDim)) },
                ) { onSource(latest) }
            }
        }
        SheetSection(tr("Einträge je Reihe", "Titles per row"))
        CountSlider(tr("Weiterschauen", "Continue watching"), config.shelfCount, dev.hiarni.gimbo.launcher.Shelves.CountRange) {
            onChange(config.copy(shelfCount = it))
        }
        if (config.rowOn(dev.hiarni.gimbo.launcher.Source.Latest) &&
            dev.hiarni.gimbo.launcher.Shelves.connected(context, dev.hiarni.gimbo.launcher.Source.Latest)
        ) {
            CountSlider(tr("Neu hinzugefügt", "Recently added"), config.latestCount, dev.hiarni.gimbo.launcher.Shelves.CountRange) {
                onChange(config.copy(latestCount = it))
            }
        }
        ToggleRow(tr("Cover mit runden Ecken", "Covers with round corners"), config.roundCovers) { onChange(config.copy(roundCovers = it)) }
        ToggleRow(tr("Hintergrund zeigt den Titel", "Background shows the title"), config.jellyfinBackdrop) { onChange(config.copy(jellyfinBackdrop = it)) }
        if (config.jellyfinBackdrop) {
            SheetSection(tr("Unschärfe", "Blur"))
            ChoiceRow(
                listOf(tr("Aus", "Off"), tr("Leicht", "Light"), tr("Mittel", "Medium"), tr("Stark", "Strong")),
                config.mediaBlur.coerceIn(0, 3),
            ) { onChange(config.copy(mediaBlur = it)) }
        }
        SheetSection(tr("Fläche hinter den Reihen", "Panel behind the rows"))
        ChoiceRow(
            listOf(tr("Aus", "Off"), tr("Leicht", "Light"), tr("Mittel", "Medium"), tr("Kräftig", "Strong")),
            config.shelfPanel.coerceIn(0, 3),
            // Gleiche Stufen wie „Unschärfe“: eigener Schlüssel, damit der Fokus in der richtigen Reihe landet
            focusKey = "shelfPanel",
        ) { onChange(config.copy(shelfPanel = it)) }

        SheetSection(tr("Hintergrund", "Background"))
        SheetRow(
            tr("Hintergrund", "Background"),
            value = config.backdrop.label,
            leading = { BackdropSwatch(config.backdrop, false) },
            onClick = onPickBackdrop,
        )
        if (config.backdrop == Backdrop.Bild) {
            SheetRow(tr("Bild", "Image"), value = if (config.backdropImage == null) tr("Wählen", "Choose") else tr("Ändern", "Change"), onClick = onPickBackdropImage)
            ToggleRow(tr("Weichzeichnen", "Blur"), config.backdropBlur) { onChange(config.copy(backdropBlur = it)) }
        }

        SheetSection(tr("Uhr", "Clock"))
        SheetRow(tr("Uhr-Stil", "Clock style"), value = config.clockStyle.label, onClick = onPickClockStyle)
        PanelChoice(config.panelStyle) { onChange(config.copy(panelStyle = it)) }

        SheetSection(tr("Wetter", "Weather"))
        ToggleRow(tr("Wetter anzeigen", "Show weather"), config.weatherEnabled) { onChange(config.copy(weatherEnabled = it)) }
        if (config.weatherEnabled) {
            SheetRow(tr("Wetter-Stil", "Weather style"), value = config.weatherStyle.label, onClick = onPickWeatherStyle)
            SheetRow(tr("Ort", "Location"), value = config.weatherPlace.name, onClick = onPickWeatherPlace)
            ChoiceRow(listOf("°C", "°F"), if (config.fahrenheit) 1 else 0) {
                onChange(config.copy(fahrenheit = it == 1))
            }
        }

        SheetSection(tr("Ruhemodus", "Ambient mode"))
        SheetRow(
            tr("Ruhemodus", "Ambient mode"),
            value = if (config.ambientMinutes <= 0) tr("Aus", "Off")
            else trf("nach {0} Min · {1}", "after {0} min · {1}", config.ambientMinutes, config.ambientBackground.label),
            onClick = onAmbient,
        )

        if (inputs.isNotEmpty()) {
            SheetSection(tr("HDMI-Eingänge", "HDMI inputs"))
            SheetRow(
                tr("Eingänge einstellen", "Set up inputs"),
                value = trf("{0} sichtbar", "{0} visible", inputs.count { !it.hidden }),
                onClick = onInputs,
            )
        }

        SheetSection(tr("Updates", "Updates"))
        SheetRow("Gimbo Launcher", value = updateStatus(Updater.state)) {
            if (Updater.available != null) onOpenUpdate() else if (!Updater.busy) onCheckUpdates()
        }
        ToggleRow(tr("Automatisch nach Updates suchen", "Check for updates automatically"), config.autoUpdate) {
            onChange(config.copy(autoUpdate = it))
        }
        SheetRow(
            tr("App-Updates", "App updates"),
            value = dev.hiarni.gimbo.launcher.AppUpdates.updates.size.let { n ->
                when {
                    n > 0 -> trf("{0} verfügbar", "{0} available", n)
                    dev.hiarni.gimbo.launcher.AppUpdates.checking -> tr("Suche …", "Checking …")
                    else -> dev.hiarni.gimbo.launcher.AppUpdates.run { checkText(lastError, lastChecked(context), 0) }
                }
            },
            onClick = onAppUpdates,
        )

        SheetSection(tr("System", "System"))
        SheetRow(tr("Sprache", "Language"), value = config.language.label, focusKey = "language", onClick = onPickLanguage)
        ToggleRow(tr("Nach Home zur ersten Kachel", "Go to the first tile after Home"), config.homeToFirst) { onChange(config.copy(homeToFirst = it)) }
        ToggleRow(tr("Töne", "Sounds"), config.sounds) { onChange(config.copy(sounds = it)) }
        SheetRow(
            tr("Einrichtung prüfen", "Check setup"),
            value = when {
                remember { dev.hiarni.gimbo.launcher.Storage.summary().freeBytes < dev.hiarni.gimbo.launcher.Storage.LOW_BYTES } -> tr("Speicher knapp", "Storage low")
                remember { dev.hiarni.gimbo.launcher.Setup.homeReady(context) } -> tr("Vollständig", "Complete")
                else -> tr("Unvollständig", "Incomplete")
            },
            onClick = onSetup,
        )
        SheetRow(tr("Fire-TV-Einstellungen", "Fire TV settings"), onClick = onFireTvSettings)

        SheetSection(tr("Sicherung", "Backup"))
        SheetRow(tr("Einstellungen sichern", "Back up settings"), value = tr("Download-Ordner", "Download folder"), onClick = onExport)
        SheetRow(tr("Sicherung wiederherstellen", "Restore backup"), onClick = onImport)

        SheetSection(tr("Info", "Info"))
        SheetRow(tr("Version", "Version"), value = version) {}
        SheetRow(tr("Gimbo auf GitHub", "Gimbo on GitHub"), value = tr("Neues, Fehler melden", "News, report a problem"), onClick = onGitHub)
        SheetRow(tr("Wetterdaten", "Weather data"), value = "Open-Meteo.com · CC BY 4.0") {}
        SheetRow(tr("Lizenzen", "Licenses"), value = "MIT", onClick = onLicenses)
    }
}

private fun updateStatus(state: UpdateState): String = when (state) {
    UpdateState.Idle -> tr("Jetzt suchen", "Check now")
    is UpdateState.Checking -> tr("Suche …", "Checking …")
    UpdateState.UpToDate -> tr("Aktuell", "Up to date")
    is UpdateState.Available -> trf("{0} verfügbar", "{0} available", state.info.version)
    is UpdateState.Downloading -> trf("Lädt … {0} %", "Downloading … {0}%", (state.progress * 100).roundToInt())
    is UpdateState.Installing -> tr("Wird installiert …", "Installing …")
    is UpdateState.Failed -> state.message
}

@Composable
fun UpdateSheet(onInstall: () -> Unit, onLater: () -> Unit) {
    val context = LocalContext.current
    val state = Updater.state
    val info = Updater.available
    val current = remember { Updater.currentVersion(context) }
    SideSheet(
        title = info?.let { trf("Version {0}", "Version {0}", it.version) } ?: tr("Updates", "Updates"),
        subtitle = trf("Installiert: {0}", "Installed: {0}", current),
    ) {
        val notes = info?.let(Updater::notesFor).orEmpty()
        if (notes.isNotEmpty()) {
            SheetSection(tr("Neu in dieser Version", "What's new"))
            notes.forEach { Hint("·  $it") }
            Spacer(Modifier.height(12.dp))
        }
        when (state) {
            is UpdateState.Downloading -> SheetRow(updateStatus(state), autoFocus = true) {}
            is UpdateState.Installing -> SheetRow(updateStatus(state), autoFocus = true) {}
            is UpdateState.Failed -> {
                Hint(state.message)
                SheetRow(tr("Erneut versuchen", "Try again"), autoFocus = true, onClick = onInstall)
            }
            else -> if (info != null) SheetRow(
                tr("Jetzt installieren", "Install now"),
                value = if (state is UpdateState.Checking) updateStatus(state) else null,
                autoFocus = true,
                onClick = onInstall,
            )
        }
        SheetRow(tr("Später", "Later"), onClick = onLater)
        Spacer(Modifier.height(12.dp))
        Hint(tr("Nach dem Update startet der Launcher von selbst neu.", "The launcher restarts by itself after the update."))
        Hint(
            tr(
                "Blockiert Fire OS die Installation: Einstellungen › Mein Fire TV › Entwickleroptionen › Unbekannte Apps installieren › Gimbo Launcher erlauben.",
                "If Fire OS blocks the installation: Settings › My Fire TV › Developer options › Install unknown apps › allow Gimbo Launcher.",
            ),
        )
    }
}

@Composable
fun LanguageSheet(selected: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    SideSheet(title = tr("Sprache", "Language")) {
        AppLanguage.entries.forEach { language ->
            SheetRow(
                language.label,
                value = if (language == selected) "✓" else null,
                autoFocus = language == selected,
                onClick = { onSelect(language) },
            )
        }
    }
}

@Composable
fun InputsSheet(onOpen: (HdmiInput) -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val inputs by produceState(HdmiInputs.lastKnown()) {
        value = withContext(Dispatchers.IO) { HdmiInputs.list(context) }
    }
    SideSheet(title = tr("Eingänge", "Inputs")) {
        inputs.filterNot { it.hidden }.forEachIndexed { i, input ->
            SheetRow(input.fullTitle, value = input.stateLabel, autoFocus = i == 0, onClick = { onOpen(input) })
        }
        SheetRow(tr("Eingänge einstellen", "Set up inputs"), onClick = onSettings)
        Hint(tr("Zurück führt wieder zum Launcher.", "Back returns to the launcher."))
    }
}

// Alle Eingänge zum Einstellen, auch ausgeblendete
@Composable
fun InputSettingsSheet(config: LauncherConfig, onChange: (LauncherConfig) -> Unit, onEdit: (HdmiInput) -> Unit) {
    val context = LocalContext.current
    val inputs by produceState(HdmiInputs.lastKnown(), config.hdmiNames, config.hdmiHidden, config.hdmiShowPort) {
        value = withContext(Dispatchers.IO) { HdmiInputs.list(context) }
    }
    SideSheet(title = tr("Eingänge einstellen", "Set up inputs")) {
        inputs.forEachIndexed { i, input ->
            SheetRow(
                input.fullTitle,
                value = if (input.hidden) tr("Ausgeblendet", "Hidden") else input.stateLabel,
                autoFocus = i == 0,
                focusKey = "input:${input.id}",
                onClick = { onEdit(input) },
            )
        }
        SheetSection(tr("Anzeige", "Display"))
        ToggleRow(tr("HDMI-Knopf oben rechts", "HDMI button at the top right"), config.hdmiButton) { onChange(config.copy(hdmiButton = it)) }
        ToggleRow(tr("Anschluss beim Namen zeigen", "Show the port next to the name"), config.hdmiShowPort) { onChange(config.copy(hdmiShowPort = it)) }
        Hint(
            tr(
                "Eigene Namen gelten nur im Launcher. Gerätenamen wie „PlayStation 5“ meldet das Gerät selbst über HDMI-CEC.",
                "Custom names apply only in the launcher. Device names like “PlayStation 5” come from the device itself via HDMI-CEC.",
            ),
        )
    }
}

@Composable
fun InputEditSheet(id: String, config: LauncherConfig, onChange: (LauncherConfig) -> Unit, onAddTile: (HdmiInput) -> Unit, onGone: () -> Unit) {
    val context = LocalContext.current
    val input by produceState(HdmiInputs.lastKnown().firstOrNull { it.id == id }, config.hdmiNames, config.hdmiHidden, config.hdmiShowPort) {
        value = withContext(Dispatchers.IO) { HdmiInputs.list(context).firstOrNull { it.id == id } }
        // Eingang meldet der Fernseher nicht mehr: Seite schließen, sonst bliebe ein leerer Bildschirm ohne Fokus
        if (value == null) onGone()
    }
    val current = input ?: return
    var added by remember { mutableStateOf(false) }
    val key = dev.hiarni.gimbo.launcher.Shortcuts.hdmiKey(id)
    val scope = rememberCoroutineScope()
    val nameRequester = remember { FocusRequester() }
    SideSheet(title = current.fullTitle) {
        NameRow(tr("Name", "Name"), value = current.title, requester = nameRequester) { text ->
            onChange(config.renamed(key, text, current.original, current.title))
        }
        if (id in config.hdmiNames) {
            SheetRow(tr("Namen zurücksetzen", "Reset name"), value = current.original) {
                onChange(config.renamed(key, current.original, current.original, current.title))
                scope.launch { withFrameNanos { }; runCatching { nameRequester.requestFocus() } }
            }
        }
        ToggleRow(tr("In der Liste zeigen", "Show in the list"), id !in config.hdmiHidden) { show ->
            onChange(config.copy(hdmiHidden = if (show) config.hdmiHidden - id else config.hdmiHidden + id))
        }
        SheetRow(tr("Als Kachel auf die Startseite", "Add as tile to the home screen"), value = if (added) "✓" else null) {
            if (!added) {
                added = true
                onAddTile(current)
            }
        }
        SheetRow(tr("Jetzt öffnen", "Open now"), value = current.stateLabel) { HdmiInputs.open(context, id) }
        Hint(trf("Anschluss: {0}", "Port: {0}", current.portLabel))
    }
}

@Composable
fun LicensesSheet() {
    SideSheet(title = tr("Lizenzen", "Licenses")) {
        SheetSection("Gimbo Launcher")
        SheetRow("© 2026 Hiarni", value = "MIT", autoFocus = true) {}
        SheetSection(tr("Bibliotheken", "Libraries"))
        listOf("Jetpack Compose", "AndroidX", "Kotlin", "kotlinx.coroutines").forEach { SheetRow(it, value = "Apache 2.0") {} }
        SheetSection(tr("Schriften", "Fonts"))
        listOf("Inter", "DM Serif Display", "JetBrains Mono", "Libre Baskerville", "Space Grotesk").forEach { SheetRow(it, value = "OFL 1.1") {} }
        SheetSection(tr("Daten", "Data"))
        SheetRow(tr("Wetter: Open-Meteo.com", "Weather: Open-Meteo.com"), value = "CC BY 4.0") {}
        SheetRow(tr("Ortssuche: GeoNames", "Place search: GeoNames"), value = "CC BY 4.0") {}
        SheetSection(tr("Marken", "Trademarks"))
        Hint(
            tr(
                "Amazon, Fire TV und Fire OS sind Marken von Amazon.com, Inc. Jellyfin, SmartTube und andere Namen gehören ihren Inhabern. Der Gimbo Launcher ist ein unabhängiges Projekt.",
                "Amazon, Fire TV and Fire OS are trademarks of Amazon.com, Inc. Jellyfin, SmartTube and other names belong to their owners. Gimbo Launcher is an independent project.",
            ),
        )
    }
}

@Composable
internal fun BackdropSwatch(b: Backdrop, active: Boolean) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(7.dp)
    val modifier = Modifier
        .size(width = 56.dp, height = 32.dp)
        .clip(shape)
        .border(if (active) 2.dp else 1.dp, Color.White.copy(alpha = if (active) 0.9f else 0.12f), shape)
    val scene = androidx.compose.runtime.remember(b) { when (b) {
        Backdrop.Follow -> Scenes.accent(Color(0xFF8E4FD6), Color(0xFF0A8FD8))
        Backdrop.Tageszeit -> Daytime.scene(null, java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 17); set(java.util.Calendar.MINUTE, 55) })
        Backdrop.Wetter -> SkyWeather.scene(null, java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 15); set(java.util.Calendar.MINUTE, 0) }, code = 63)
        Backdrop.Schlicht -> null
        Backdrop.Bild -> null
        else -> Scenes.of(b)
    } }
    if (scene != null) {
        SceneSwatch(scene, modifier)
    } else {
        val fill = if (b == Backdrop.Bild) {
            androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF596079), Color(0xFF2C3142)))
        } else {
            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1B2A6B), Palette.Base))
        }
        Box(modifier.background(fill))
    }
}

@Composable
fun WeatherPlaceSheet(current: WeatherPlace, onPick: (WeatherPlace) -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var search by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var results by remember { mutableStateOf<List<WeatherPlace>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    SideSheet(title = tr("Wetter-Ort", "Weather location"), subtitle = trf("Aktuell: {0}", "Current: {0}", current.name)) {
        NameRow(
            title = tr("Ort suchen", "Search location"),
            value = query.ifEmpty { tr("Name eingeben", "Enter name") },
            startEditing = true,
            initialText = query,
        ) { q ->
            if (q.isBlank() || q == tr("Name eingeben", "Enter name")) return@NameRow
            query = q
            loading = true
            failed = false
            // Eine noch laufende ältere Suche abbrechen: ihre spätere Antwort stünde sonst unter dem neuen Suchwort
            search?.cancel()
            search = scope.launch {
                val found = WeatherRepository.search(q)
                failed = found == null
                results = found.orEmpty()
                loading = false
            }
        }
        when {
            loading -> Hint(tr("Suche …", "Searching…"))
            failed -> Hint(tr("Keine Verbindung zum Wetterdienst. Später noch einmal versuchen.", "Can't reach the weather service. Try again later."))
            results?.isEmpty() == true -> Hint(tr("Kein Ort gefunden.", "No location found."))
            else -> results?.forEachIndexed { i, place ->
                SheetRow(title = place.name, value = place.region, autoFocus = i == 0) { onPick(place) }
            }
        }
    }
}

@Composable
fun AllAppsSheet(
    order: List<String>,
    onOrderChange: (List<String>) -> Unit,
    hidden: List<String> = emptyList(),
    onHiddenChange: (List<String>) -> Unit = {},
    onLaunch: (InstalledApp) -> Unit,
    onAddTile: (InstalledApp) -> Unit,
    onRename: (InstalledApp, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val saveOrder by rememberUpdatedState(onOrderChange)
    val saveName by rememberUpdatedState(onRename)
    val scope = rememberCoroutineScope()
    val nameRequester = remember { FocusRequester() }
    val saveHidden by rememberUpdatedState(onHiddenChange)
    var hiddenSet by remember { mutableStateOf(hidden.toSet()) }
    var showHidden by remember { mutableStateOf(false) }
    val loaded by produceState<List<InstalledApp>?>(Shot.apps) {
        value = withContext(Dispatchers.IO) { InstalledApps.list(context) }
    }
    var apps by remember { mutableStateOf<List<InstalledApp>?>(Shot.apps?.let { InstalledApps.ordered(it, order) }) }
    LaunchedEffect(loaded) { loaded?.let { apps = InstalledApps.ordered(it, order) } }

    var moving by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<InstalledApp?>(Shot.appMenu?.let { m -> Shot.apps?.firstOrNull { it.packageName == m } }) }
    var focusPkg by remember { mutableStateOf<String?>(null) }
    var focusTick by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()
    val requesters = remember { HashMap<String, FocusRequester>() }
    // Reihenfolge im Raster: sichtbare, darunter (wenn gezeigt) die ausgeblendeten; Fokus und Scrollen rechnen damit
    fun shown(all: List<InstalledApp>) = all.filter { it.packageName !in hiddenSet } +
        (if (showHidden) all.filter { it.packageName in hiddenSet } else emptyList())

    DisposableEffect(Unit) {
        val back: () -> Boolean = {
            when {
                moving != null -> { moving = null; focusTick++; true }
                menuFor != null -> { menuFor = null; focusTick++; true }
                else -> false
            }
        }
        BackDispatch.sheetBack = back
        onDispose { if (BackDispatch.sheetBack === back) BackDispatch.sheetBack = null }
    }

    LaunchedEffect(focusTick) {
        if (focusTick == 0) return@LaunchedEffect
        val all = apps ?: return@LaunchedEffect
        val list = shown(all)
        val pkg = focusPkg ?: return@LaunchedEffect
        val index = list.indexOfFirst { it.packageName == pkg }
        if (index < 0) return@LaunchedEffect
        withFrameNanos { }
        if (gridState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            runCatching { gridState.scrollToItem(index) }
            withFrameNanos { }
        }
        runCatching { requesters[pkg]?.requestFocus() }
    }

    // Nach der Nachfrage des Systems zurück: war die App weg, verschwindet sie aus der Liste
    var uninstalling by remember { mutableStateOf<String?>(null) }
    fun removeGone(pkg: String) {
        val all = apps.orEmpty()
        // Fokus auf den Nachbarn in der gerade sichtbaren Liste (mit oder ohne ausgeblendete Apps)
        val shownList = shown(all)
        val i = shownList.indexOfFirst { it.packageName == pkg }
        focusPkg = (shownList.getOrNull(i + 1) ?: shownList.getOrNull(i - 1))?.packageName
        apps = all.filterNot { it.packageName == pkg }
        if (pkg in hiddenSet) {
            hiddenSet = hiddenSet - pkg
            saveHidden(hiddenSet.toList())
        }
        if (menuFor?.packageName == pkg) menuFor = null
        focusTick++
    }
    @Suppress("DEPRECATION") // die neue Stelle braucht lifecycle-runtime-compose
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            val pkg = uninstalling
            if (event != androidx.lifecycle.Lifecycle.Event.ON_RESUME || pkg == null) return@LifecycleEventObserver
            uninstalling = null
            scope.launch {
                // Manche Geräte entfernen die App erst kurz nach dem Schließen der Nachfrage
                repeat(4) { attempt ->
                    if (!InstalledApps.installed(context, pkg)) return@launch removeGone(pkg)
                    if (attempt < 3) kotlinx.coroutines.delay(700)
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun setHidden(app: InstalledApp, hide: Boolean) {
        hiddenSet = if (hide) hiddenSet + app.packageName else hiddenSet - app.packageName
        saveHidden(hiddenSet.toList())
    }

    // Neuer Name sofort in der Liste, gespeichert wird über die Einstellungen
    fun rename(app: InstalledApp, text: String) {
        val clean = text.trim()
        val shown = if (clean.isEmpty() || clean == app.original) app.original else clean
        if (shown == app.label) return
        saveName(app, clean)
        val renamed = app.copy(label = shown)
        val list = apps?.map { if (it.packageName == app.packageName) renamed else it }
        // Ohne eigene Reihenfolge bleibt die Liste alphabetisch (eigene Einträge vorne)
        apps = if (list != null && order.isEmpty()) {
            val (own, rest) = list.partition { dev.hiarni.gimbo.launcher.Shortcuts.isShortcut(it.packageName) }
            own + rest.sortedBy { it.label.lowercase() }
        } else {
            list
        }
        if (menuFor?.packageName == app.packageName) menuFor = renamed
    }

    fun move(delta: Int) {
        val list = apps?.filter { it.packageName !in hiddenSet } ?: return
        val pkg = moving ?: return
        val from = list.indexOfFirst { it.packageName == pkg }
        if (from < 0) return
        if (kotlin.math.abs(delta) > 1 && from + delta !in list.indices) return
        val to = (from + delta).coerceIn(0, list.size - 1)
        if (to == from) return
        val next = list.toMutableList().apply { add(to, removeAt(from)) }
        val rest = apps.orEmpty().filter { it.packageName in hiddenSet }
        apps = next + rest
        saveOrder((next + rest).map { it.packageName })
        focusPkg = pkg
        focusTick++
    }

    val menu = menuFor
    SideSheet(
        title = menu?.label ?: tr("Alle Apps", "All apps"),
        subtitle = when {
            menu != null -> null
            moving != null -> tr("◀ ▶ ▲ ▼  verschieben   ·   OK  fertig", "◀ ▶ ▲ ▼  move   ·   OK  done")
            else -> tr("☰ oder OK lang halten: umbenennen, verschieben, ausblenden, zur Startseite oder deinstallieren", "☰ or hold OK: rename, move, hide, add to home screen or uninstall")
        },
        width = 800.dp,
        scrollable = false,
    ) {
        val all = apps
        if (all == null) {
            Hint(tr("Apps werden geladen …", "Loading apps…"))
            return@SideSheet
        }
        val hiddenApps = all.filter { it.packageName in hiddenSet }
        LaunchedEffect(hiddenApps.isEmpty()) { if (hiddenApps.isEmpty()) showHidden = false }
        val list = shown(all)
        if (menu != null) {
            val isHidden = menu.packageName in hiddenSet
            SheetRow(title = tr("Öffnen", "Open"), autoFocus = true) {
                menuFor = null
                focusPkg = menu.packageName
                focusTick++
                onLaunch(menu)
            }
            NameRow(tr("Umbenennen", "Rename"), value = menu.label, requester = nameRequester) { rename(menu, it) }
            if (menu.label != menu.original) {
                SheetRow(tr("Namen zurücksetzen", "Reset name"), value = menu.original) {
                    rename(menu, menu.original)
                    // Die Zeile verschwindet: Fokus zurück auf „Umbenennen“
                    scope.launch { withFrameNanos { }; runCatching { nameRequester.requestFocus() } }
                }
            }
            if (!isHidden) {
                SheetRow(title = tr("Verschieben", "Move"), value = tr("Reihenfolge in Alle Apps", "Order in All apps")) {
                    focusPkg = menu.packageName
                    moving = menu.packageName
                    menuFor = null
                    focusTick++
                }
            }
            SheetRow(
                title = if (isHidden) tr("Wieder einblenden", "Show again") else tr("Ausblenden", "Hide"),
                value = if (isHidden) null else tr("aus Alle Apps", "from All apps"),
            ) {
                setHidden(menu, !isHidden)
                // Ausgeblendete nicht gezeigt: list sind genau die sichtbaren
                focusPkg = if (!isHidden && !showHidden) {
                    val i = list.indexOfFirst { it.packageName == menu.packageName }
                    (list.getOrNull(i + 1) ?: list.getOrNull(i - 1))?.packageName
                } else {
                    menu.packageName
                }
                menuFor = null
                focusTick++
            }
            SheetRow(title = tr("Zur Startseite hinzufügen", "Add to home screen"), value = tr("als Kachel", "as tile")) { onAddTile(menu) }
            if (order.isNotEmpty()) {
                SheetRow(title = tr("Alphabetisch sortieren", "Sort alphabetically"), value = tr("eigene Reihenfolge verwerfen", "discard custom order")) {
                    // wie die Standardliste: eigene Einträge (Einstellungen, HDMI) vorne, dann alphabetisch
                    val (own, rest) = all.partition { dev.hiarni.gimbo.launcher.Shortcuts.isShortcut(it.packageName) }
                    apps = own + rest.sortedBy { it.label.lowercase() }
                    saveOrder(emptyList())
                    focusPkg = menu.packageName
                    menuFor = null
                    focusTick++
                }
            }
            val removable = remember(menu.packageName) { InstalledApps.removable(context, menu.packageName) }
            if (removable) {
                SheetRow(title = tr("Deinstallieren", "Uninstall"), value = tr("fragt noch einmal nach", "asks to confirm"), danger = true) {
                    uninstalling = menu.packageName
                    InstalledApps.uninstall(context, menu.packageName)
                }
            }
            return@SideSheet
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(AppColumns),
            state = gridState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(6.dp),
        ) {
            itemsIndexed(list, key = { _, app -> app.packageName }) { i, app ->
                val requester = requesters.getOrPut(app.packageName) { FocusRequester() }
                AppCell(
                    app = app,
                    autoFocus = i == 0 && focusTick == 0,
                    requester = requester,
                    moving = moving == app.packageName,
                    modifier = Modifier.animateItem()
                        .graphicsLayer { alpha = if (app.packageName in hiddenSet) 0.45f else 1f },
                    onMove = ::move,
                    onMoveDone = { moving = null; focusPkg = app.packageName; focusTick++ },
                    onClick = { onLaunch(app) },
                    onLongClick = {
                        focusPkg = app.packageName
                        menuFor = app
                    },
                )
            }
            if (hiddenApps.isNotEmpty() && moving == null) {
                item(key = "hidden-toggle") {
                    HiddenToggleCell(
                        count = hiddenApps.size,
                        showing = showHidden,
                        modifier = Modifier.animateItem(),
                    ) {
                        showHidden = !showHidden
                        if (showHidden) {
                            focusPkg = hiddenApps.first().packageName
                            focusTick++
                        }
                    }
                }
            }
        }
    }
}

private const val AppColumns = 4

@Composable
private fun HiddenToggleCell(count: Int, showing: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused) 1f else 0f, tween(160), label = "hiddenCell")
    androidx.compose.foundation.layout.Column(
        modifier
            .fillMaxWidth()
            .height(150.dp)
            .graphicsLayer { val s = 1f + 0.05f * p; scaleX = s; scaleY = s }
            .clip(RoundedCornerShape(18.dp))
            .background(androidx.compose.ui.graphics.lerp(Color.White.copy(alpha = 0.02f), Color.White, p))
            .border(1.dp, Color.White.copy(alpha = 0.12f * (1f - p)), RoundedCornerShape(18.dp))
            .onFocusChanged { focused = it.isFocused }
            .tvClickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            if (showing) tr("Ausgeblendete verbergen", "Hide hidden apps") else tr("Ausgeblendete zeigen", "Show hidden apps"),
            style = RowValue.copy(
                fontSize = 16.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                color = androidx.compose.ui.graphics.lerp(Palette.TextDim, Palette.Base, p),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            ),
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(6.dp))
        BasicText(
            if (count == 1) trf("{0} App", "{0} app", count) else trf("{0} Apps", "{0} apps", count),
            style = RowValue.copy(fontSize = 14.sp, color = androidx.compose.ui.graphics.lerp(Palette.TextFaint, Palette.Base, p)),
        )
    }
}

@Composable
private fun AppCell(
    app: InstalledApp,
    autoFocus: Boolean,
    requester: FocusRequester,
    moving: Boolean,
    modifier: Modifier = Modifier,
    onMove: (Int) -> Unit,
    onMoveDone: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val icon by rememberBitmap(
        app.packageName,
        peek = { dev.hiarni.gimbo.launcher.ImageCache.peek(InstalledApps.iconKey(app.packageName)) },
        load = { InstalledApps.icon(context.packageManager, app.packageName) },
    )
    var focused by remember { mutableStateOf(false) }
    val p by animateFloatAsState(if (focused && !moving) 1f else 0f, tween(160), label = "cell")
    val lift by animateFloatAsState(if (moving) 1f else 0f, tween(180), label = "cellLift")
    val auto = rememberAutoFocus(autoFocus)
    val move by rememberUpdatedState(onMove)
    val done by rememberUpdatedState(onMoveDone)
    androidx.compose.foundation.layout.Column(
        modifier
            .fillMaxWidth()
            .height(150.dp)
            .focusRequester(auto)
            .focusRequester(requester)
            .graphicsLayer { val s = 1f + 0.05f * p + 0.08f * lift; scaleX = s; scaleY = s }
            .clip(RoundedCornerShape(18.dp))
            .background(androidx.compose.ui.graphics.lerp(Color.White.copy(alpha = 0.045f), Color.White, p))
            .border(3.dp, Palette.Text.copy(alpha = lift), RoundedCornerShape(18.dp))
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { e ->
                if (!moving) return@onPreviewKeyEvent false
                val delta = when (e.key) {
                    Key.DirectionLeft -> -1
                    Key.DirectionRight -> 1
                    Key.DirectionUp -> -AppColumns
                    Key.DirectionDown -> AppColumns
                    else -> 0
                }
                when {
                    delta != 0 -> { if (e.type == KeyEventType.KeyDown) move(delta); true }
                    e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter || e.key == Key.Menu -> {
                        if (e.type == KeyEventType.KeyUp) done()
                        true
                    }
                    else -> false
                }
            }
            .tvClickable(onLongClick = onLongClick, onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(15.dp))) {
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
        BasicText(
            app.label,
            style = RowValue.copy(
                fontSize = 16.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                color = androidx.compose.ui.graphics.lerp(Palette.Text, Palette.Base, p),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            ),
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StylePickerSheet(
    title: String,
    options: List<String>,
    selected: Int,
    onPreview: (Int) -> Unit,
    onDone: () -> Unit,
    onDiscard: () -> Unit,
    leading: (@Composable (Int) -> Unit)? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    val preview by rememberUpdatedState(onPreview)
    val discard by rememberUpdatedState(onDiscard)
    val initial = rememberSaveable { selected }
    // Jedes Öffnen beginnt beim eingestellten Eintrag: ein gemerkter Fokus würde sofort als Vorschau erscheinen
    val opening = remember { System.nanoTime() }
    val initialRow = remember { FocusRequester() }
    DisposableEffect(Unit) {
        val back: () -> Boolean = {
            discard()
            false
        }
        BackDispatch.sheetBack = back
        onDispose { if (BackDispatch.sheetBack === back) BackDispatch.sheetBack = null }
    }
    SideSheet(
        title = title,
        subtitle = tr("Wird sofort links gezeigt · OK übernehmen · Zurück verwerfen", "Previewed on the left · OK to apply · Back to discard"),
        width = StylePickerWidth,
        scrim = 0.12f,
    ) {
        if (extra != null) {
            androidx.compose.foundation.layout.Column(
                Modifier
                    .onFocusChanged { if (it.hasFocus) preview(initial) }
                    .focusProperties {
                        @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
                        exit = { if (it == androidx.compose.ui.focus.FocusDirection.Down) initialRow else FocusRequester.Default }
                    }
                    .focusGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { extra() }
        }
        options.forEachIndexed { i, label ->
            SheetRow(
                title = if (leading != null) label else "${i + 1}   $label",
                value = if (i == selected) "✓" else null,
                autoFocus = i == initial,
                requester = if (i == initial) initialRow else null,
                focusKey = "pick:$opening:$i",
                leading = leading?.let { l -> { l(i) } },
                onFocus = { preview(i) },
                onClick = onDone,
            )
        }
    }
}

@Composable
fun PanelChoice(current: dev.hiarni.gimbo.launcher.PanelStyle, onSelect: (dev.hiarni.gimbo.launcher.PanelStyle) -> Unit) {
    SheetSection(tr("Flächen hinter Uhr und Wetter", "Panels behind clock and weather"))
    val styles = dev.hiarni.gimbo.launcher.PanelStyle.entries
    ChoiceRow(styles.map { it.label }, styles.indexOf(current)) { onSelect(styles[it]) }
}

@Composable
fun SizeSheet(config: LauncherConfig, onChange: (LauncherConfig) -> Unit) {
    val latest by rememberUpdatedState(config)
    val change by rememberUpdatedState(onChange)
    SideSheet(
        title = tr("Größe", "Size"),
        subtitle = tr("◀ ▶ verstellt · wirkt sofort", "◀ ▶ adjusts · applies instantly"),
        width = StylePickerWidth,
        scrim = 0.12f,
    ) {
        SheetSection(tr("Kacheln", "Tiles"))
        SliderRow(tr("Kacheln", "Tiles"), config.tileScale, dev.hiarni.gimbo.launcher.TileScaleRange, autoFocus = true) {
            change(latest.copy(tileScale = it))
        }
        val presets = dev.hiarni.gimbo.launcher.TilePresets
        val nearest = presets.indexOfFirst { kotlin.math.abs(it.second - config.tileScale) < 0.026f }
        ChoiceRow(presets.map { it.first }, nearest) { change(latest.copy(tileScale = presets[it].second)) }

        SheetSection(tr("Uhr und Wetter", "Clock and weather"))
        SliderRow(tr("Uhr", "Clock"), config.clockScale, dev.hiarni.gimbo.launcher.HeaderScaleRange) {
            change(latest.copy(clockScale = it))
        }
        SliderRow(tr("Wetter", "Weather"), config.weatherScale, dev.hiarni.gimbo.launcher.HeaderScaleRange) {
            change(latest.copy(weatherScale = it))
        }
        val context = androidx.compose.ui.platform.LocalContext.current
        if (dev.hiarni.gimbo.launcher.Source.entries.any { config.rowOn(it) && dev.hiarni.gimbo.launcher.Shelves.connected(context, it) }) {
            SheetSection(tr("Weiterschauen", "Continue watching"))
            SliderRow(tr("Weiterschauen", "Continue watching"), config.shelfScale, dev.hiarni.gimbo.launcher.ShelfScaleRange) {
                change(latest.copy(shelfScale = it))
            }
        }

        val factor = HomeFit.factor.floatValue
        if (factor < 0.995f) {
            androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
            Hint(trf("Damit alles auf eine Seite passt, zeigt die Startseite Uhr, Wetter und Kacheln gerade mit {0} %.", "To fit everything on one screen, the home screen currently shows clock, weather and tiles at {0}%.", (factor * 100).roundToInt()))
        }
        SheetRow(tr("Alles zurücksetzen", "Reset all")) {
            change(latest.copy(tileScale = 0.9f, clockScale = 1f, weatherScale = 1f, shelfScale = 1f))
        }
    }
}

// Stand einer Installation oder eines Wechsels für die Zeile
private fun appUpdateValue(state: dev.hiarni.gimbo.launcher.AppUpdateState, u: dev.hiarni.gimbo.launcher.AppUpdate): String = when (state) {
    is dev.hiarni.gimbo.launcher.AppUpdateState.Downloading -> trf("Lädt … {0} %", "Downloading … {0}%", (state.progress * 100).roundToInt())
    dev.hiarni.gimbo.launcher.AppUpdateState.Removing -> tr("Alte Version wird entfernt …", "Removing the old version …")
    dev.hiarni.gimbo.launcher.AppUpdateState.Installing -> tr("Wird installiert …", "Installing …")
    is dev.hiarni.gimbo.launcher.AppUpdateState.Failed -> state.message
    dev.hiarni.gimbo.launcher.AppUpdateState.Idle -> u.change
}

// Updates anderer Apps (AppUpdates.known) aus ihren GitHub-Releases, per Klick installieren
@Composable
fun AppUpdatesSheet(config: LauncherConfig, onChange: (LauncherConfig) -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val updates = dev.hiarni.gimbo.launcher.AppUpdates.updates
    val switches = dev.hiarni.gimbo.launcher.AppUpdates.switches
    val checking = dev.hiarni.gimbo.launcher.AppUpdates.checking
    val last = remember(checking) { dev.hiarni.gimbo.launcher.AppUpdates.lastChecked(context) }
    SideSheet(
        title = tr("App-Updates", "App updates"),
        subtitle = tr("Neue Versionen von GitHub, direkt installieren", "New versions from GitHub, install directly"),
    ) {
        if (updates.isNotEmpty()) {
            SheetSection(tr("Verfügbar", "Available"))
            updates.forEachIndexed { i, u ->
                SheetRow(u.label, value = appUpdateValue(dev.hiarni.gimbo.launcher.AppUpdates.stateOf(u.pkg), u), autoFocus = i == 0) {
                    if (!dev.hiarni.gimbo.launcher.AppUpdates.busy) scope.launch { dev.hiarni.gimbo.launcher.AppUpdates.install(context, u) }
                }
            }
        }
        // Aus dem Appstore installiert (anders signiert): Android überschreibt sie nicht, nur Entfernen und neu Installieren geht
        if (switches.isNotEmpty()) {
            SheetSection(tr("Zur GitHub-Version wechseln", "Switch to the GitHub version"))
            switches.forEachIndexed { i, u ->
                SheetRow(u.label, value = appUpdateValue(dev.hiarni.gimbo.launcher.AppUpdates.stateOf(u.pkg), u), autoFocus = updates.isEmpty() && i == 0) {
                    if (!dev.hiarni.gimbo.launcher.AppUpdates.busy) scope.launch { dev.hiarni.gimbo.launcher.AppUpdates.install(context, u) }
                }
            }
            val store = remember(switches) { switches.firstNotNullOfOrNull { dev.hiarni.gimbo.launcher.AppUpdates.storeName(context, it.pkg) } }
            Hint(
                (if (store != null) trf("Aus dem {0} installiert", "Installed from {0}", store) else tr("Anders installiert", "Installed elsewhere")) + tr(
                    " und anders signiert als auf GitHub: Ein Update darüber lässt Android nicht zu, der Store aktualisiert selbst. Wechseln entfernt erst die bisherige Version (Fire OS fragt nach) und installiert dann die von GitHub; Anmeldung und Einstellungen der App gehen dabei verloren. Danach kommen die Updates über Gimbo.",
                    " and signed differently than on GitHub: Android won't install an update over it, the store keeps it up to date. Switching first removes the current version (Fire OS asks), then installs the one from GitHub; the app's sign-in and settings are lost. After that, updates come through Gimbo.",
                ),
            )
        }
        SheetSection(tr("Suche", "Check"))
        SheetRow(
            if (checking) tr("Suche …", "Checking …") else tr("Jetzt suchen", "Check now"),
            value = if (checking) null else dev.hiarni.gimbo.launcher.AppUpdates.run { checkText(lastError, last, updates.size) },
            autoFocus = updates.isEmpty() && switches.isEmpty(),
        ) {
            if (!checking) scope.launch { dev.hiarni.gimbo.launcher.AppUpdates.check(context) }
        }
        ToggleRow(tr("Täglich automatisch suchen", "Check daily"), config.appUpdatesAuto) { onChange(config.copy(appUpdatesAuto = it)) }
        Hint(trf("Unterstützt: {0}", "Supported: {0}", dev.hiarni.gimbo.launcher.AppUpdates.supported))
        Hint(tr(
            "Installiert wird nur, wenn die Datei von denselben Entwicklern signiert ist wie die installierte App. Fire OS fragt vor dem Installieren nach.",
            "Only installed if the file is signed by the same developers as the installed app. Fire OS asks before installing.",
        ))
    }
}

@Composable
private fun SheetDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp).height(1.dp).background(Color.White.copy(alpha = 0.08f)))
}
