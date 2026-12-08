package dev.hiarni.gimbo.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Farben wie der Gimbo Launcher: dunkles Nachtblau, Lila und Türkis
private val Night = Color(0xFF0C0F27)
private val Night2 = Color(0xFF1B1A45)
private val Purple = Color(0xFF8B6CFF)
private val Teal = Color(0xFF2DD4BF)
private val Green = Color(0xFF4ADE80)
private val Red = Color(0xFFFB7185)
private val TextMain = Color(0xFFF1F5F9)
private val TextDim = Color(0xFFA5B0C4)
private val CardBg = Color(0x14FFFFFF)
private val CardLine = Color(0x24FFFFFF)

@Composable
fun SetupTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple, onPrimary = Color.White, secondary = Teal, background = Night, surface = Night2,
            onBackground = TextMain, onSurface = TextMain, onSurfaceVariant = TextDim, outline = CardLine,
        ),
        content = content,
    )
}

@Composable
fun SetupScreen(
    state: UiState,
    onSearch: () -> Unit,
    onConnect: (String) -> Unit,
    onContinue: () -> Unit,
    onRestart: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Night, Night2, Color(0xFF261B52)))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                Header()
                Spacer(Modifier.height(22.dp))
                AnimatedContent(state.phase, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "phase") { phase ->
                    Column {
                        when (phase) {
                            Phase.Start -> StartPage(onSearch)
                            Phase.NoWifi -> Problem(Str.noWifi, Str.noWifiText, Str.again, onSearch)
                            Phase.Searching -> Busy(Str.searching)
                            Phase.NotFound -> NotFoundPage(state.message, state.ip, onSearch, onConnect)
                            Phase.Allow -> AllowPage(state, onContinue, onRestart)
                            Phase.Working -> WorkingPage(state)
                            Phase.Done -> DonePage(state, onRestart, onClose)
                            Phase.Failed -> Problem(Str.failed, state.message ?: "", Str.again, onRestart)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(48.dp)
                .background(Brush.linearGradient(listOf(Color(0xFF1E2152), Color(0xFF3A2A78))), RoundedCornerShape(14.dp))
                .border(1.dp, CardLine, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("G", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Text(Str.title, color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(CardBg, RoundedCornerShape(20.dp))
            .border(1.dp, CardLine, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) { content() }
}

@Composable
private fun Title(text: String) = Text(text, color = TextMain, fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 27.sp)

@Composable
private fun Body(text: String, color: Color = TextMain) = Text(text, color = color, fontSize = 16.sp, lineHeight = 23.sp)

@Composable
private fun Small(text: String) = Text(text, color = TextDim, fontSize = 14.sp, lineHeight = 20.sp)

@Composable
private fun Label(text: String) = Text(text.uppercase(), color = Teal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)

@Composable
private fun BigButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Purple),
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun SecondButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) {
        Text(text, fontSize = 16.sp, color = TextMain)
    }
}

@Composable
private fun Numbered(n: Int, text: String) {
    Row(Modifier.padding(vertical = 5.dp)) {
        Box(Modifier.size(26.dp).background(Purple.copy(alpha = 0.25f), CircleShape), contentAlignment = Alignment.Center) {
            Text("$n", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Body(text)
    }
}

@Composable
private fun Bullet(text: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Text("•", color = Teal, fontSize = 16.sp)
        Spacer(Modifier.width(10.dp))
        Body(text)
    }
}

// --- Seiten ---

@Composable
private fun StartPage(onSearch: () -> Unit) {
    Body(Str.lead, TextDim)
    Spacer(Modifier.height(20.dp))
    Card {
        Label(Str.before)
        Spacer(Modifier.height(8.dp))
        Title(Str.adbOn)
        Spacer(Modifier.height(10.dp))
        Numbered(1, Str.step1)
        Numbered(2, Str.step2)
        Numbered(3, Str.step3)
        Spacer(Modifier.height(8.dp))
        Small(Str.olderHint)
        Spacer(Modifier.height(4.dp))
        Small(Str.androidTvHint)
    }
    Spacer(Modifier.height(14.dp))
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📶", fontSize = 20.sp)
            Spacer(Modifier.width(12.dp))
            Body(Str.sameWifi)
        }
    }
    Spacer(Modifier.height(24.dp))
    BigButton(Str.search, onSearch)
}

@Composable
private fun Busy(text: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Teal, strokeWidth = 4.dp, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(20.dp))
        Body(text, TextDim)
    }
}

@Composable
private fun Problem(title: String, text: String, button: String, onClick: () -> Unit) {
    Card {
        Title(title)
        if (text.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Body(text, TextDim)
        }
    }
    Spacer(Modifier.height(20.dp))
    BigButton(button, onClick)
}

@Composable
private fun NotFoundPage(message: String?, lastIp: String, onSearch: () -> Unit, onConnect: (String) -> Unit) {
    Card {
        Title(Str.notFound)
        // Nach einer eingetippten IP: sagen, dass dort nichts antwortet
        if (message != null) {
            Spacer(Modifier.height(6.dp))
            Text(message, color = Color(0xFFFFB4A9), fontSize = 15.sp)
        }
        Spacer(Modifier.height(10.dp))
        Bullet(Str.check1)
        Bullet(Str.check2)
        Bullet(Str.check3)
        Bullet(Str.check4)
        Bullet(Str.check5)
    }
    Spacer(Modifier.height(18.dp))
    BigButton(Str.searchAgain, onSearch)
    Spacer(Modifier.height(26.dp))
    Card {
        Label(Str.orIp)
        Spacer(Modifier.height(10.dp))
        var ip by remember { mutableStateOf(lastIp) }
        OutlinedTextField(
            value = ip,
            onValueChange = { v -> ip = v.filter { it.isDigit() || it == '.' }.take(15) },
            label = { Text(Str.ipLabel) },
            placeholder = { Text("192.168.0.20") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onConnect(ip) }),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Small(Str.ipWhere)
        Spacer(Modifier.height(12.dp))
        SecondButton(Str.connect) { onConnect(ip) }
    }
}

// So sieht die Frage am Fernseher aus: zum Wiedererkennen nachgezeichnet
@Composable
private fun TvDialog() {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF232634), RoundedCornerShape(12.dp))
            .border(1.dp, CardLine, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Text(if (Str.german) "USB-Debugging zulassen?" else "Allow USB debugging?", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(20.dp).background(Teal, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                Text("✓", color = Night, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Text(if (Str.german) "Von diesem Computer immer zulassen" else "Always allow from this computer", color = TextMain, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.background(Teal.copy(alpha = 0.9f), RoundedCornerShape(6.dp)).border(2.dp, Color.White, RoundedCornerShape(6.dp)).padding(horizontal = 18.dp, vertical = 6.dp)) {
                Text("OK", color = Night, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.background(Color(0x22FFFFFF), RoundedCornerShape(6.dp)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text(if (Str.german) "Abbrechen" else "Cancel", color = TextDim, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun AllowPage(state: UiState, onContinue: () -> Unit, onCancel: () -> Unit) {
    Card {
        Label(Str.nowOnTv)
        Spacer(Modifier.height(8.dp))
        Title(Str.allowText)
        Spacer(Modifier.height(12.dp))
        Numbered(1, Str.allowStep1)
        Numbered(2, Str.allowStep2)
        Spacer(Modifier.height(14.dp))
        TvDialog()
    }
    Spacer(Modifier.height(16.dp))
    state.devices.forEach { d -> DeviceRow(d) }
    val waiting = state.devices.any { !it.ready && it.status == Str.waitingAllow }
    if (waiting && state.devices.any { it.ready }) {
        Spacer(Modifier.height(10.dp))
        SecondButton(Str.continueWithout, onContinue)
    } else if (waiting) {
        Spacer(Modifier.height(10.dp))
        SecondButton(Str.cancel, onCancel)
    }
}

@Composable
private fun DeviceRow(d: Device) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .background(CardBg, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(d.name ?: d.ip, color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Small(if (d.name != null) "${d.ip} · ${d.status}" else d.status)
        }
        when {
            d.ready -> StateIcon(StepState.Done)
            d.status == Str.waitingAllow -> StateIcon(StepState.Running)
            else -> StateIcon(StepState.Failed)
        }
    }
}

@Composable
private fun StateIcon(s: StepState) {
    Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
        when (s) {
            StepState.Running -> CircularProgressIndicator(color = Teal, strokeWidth = 3.dp, modifier = Modifier.size(22.dp))
            StepState.Done -> Box(Modifier.size(24.dp).background(Green, CircleShape), contentAlignment = Alignment.Center) {
                Text("✓", color = Night, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            StepState.Failed -> Box(Modifier.size(24.dp).background(Red, CircleShape), contentAlignment = Alignment.Center) {
                Text("✕", color = Night, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            StepState.Waiting -> Box(Modifier.size(20.dp).border(2.dp, CardLine, CircleShape))
        }
    }
}

@Composable
private fun StepRow(step: Step) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        StateIcon(step.state)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(step.label, color = if (step.state == StepState.Waiting) TextDim else TextMain, fontSize = 15.sp, lineHeight = 20.sp)
            step.detail?.let { Small(it) }
        }
    }
}

@Composable
private fun WorkingPage(state: UiState) {
    state.download?.let {
        Card { StepRow(it) }
        Spacer(Modifier.height(12.dp))
    }
    state.devices.filter { it.steps.isNotEmpty() }.forEach { d ->
        Card {
            Text(d.name ?: d.ip, color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Small(d.ip)
            Spacer(Modifier.height(8.dp))
            d.steps.forEach { StepRow(it) }
        }
        Spacer(Modifier.height(12.dp))
    }
    Spacer(Modifier.height(6.dp))
    Small(Str.keepOpen)
}

@Composable
private fun DonePage(state: UiState, onRestart: () -> Unit, onClose: () -> Unit) {
    val set = state.devices.filter { it.ok != null }
    val allOk = set.isNotEmpty() && set.all { it.ok == true }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(84.dp).background((if (allOk) Green else Color(0xFFFBBF24)).copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (allOk) "✓" else "!", color = if (allOk) Green else Color(0xFFFBBF24), fontSize = 40.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        Text(if (allOk) Str.done else Str.partly, color = TextMain, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        val text = when {
            !allOk -> Str.partlyText
            set.any { !it.bridge } -> Str.doneText
            else -> Str.doneBridge
        }
        Text(text, color = TextMain, fontSize = 18.sp, lineHeight = 25.sp, textAlign = TextAlign.Center)
    }
    Spacer(Modifier.height(22.dp))
    set.forEach { d ->
        Card {
            Text(d.name ?: d.ip, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            d.steps.filter { it.state == StepState.Failed }.forEach { StepRow(it) }
            d.checks.forEach { c -> StepRow(Step(c.label, if (c.ok) StepState.Done else StepState.Failed)) }
        }
        Spacer(Modifier.height(12.dp))
    }
    Spacer(Modifier.height(6.dp))
    Small(Str.keepApp)
    Spacer(Modifier.height(20.dp))
    if (allOk) BigButton(Str.close, onClose) else {
        BigButton(Str.again, onRestart)
        Spacer(Modifier.height(10.dp))
        SecondButton(Str.close, onClose)
    }
}
