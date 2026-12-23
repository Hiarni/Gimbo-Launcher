package dev.hiarni.gimbo.launcher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.hiarni.gimbo.launcher.R

val Inter = FontFamily(
    Font(R.font.inter_extralight, FontWeight.ExtraLight),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

val SerifDisplay = FontFamily(Font(R.font.dm_serif_display, FontWeight.Normal))
val SerifText = FontFamily(
    Font(R.font.libre_baskerville, FontWeight.Normal),
    Font(R.font.libre_baskerville_italic, FontWeight.Normal, androidx.compose.ui.text.font.FontStyle.Italic),
)
val Grotesk = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)
val Mono = FontFamily(
    Font(R.font.jetbrains_mono_extralight, FontWeight.ExtraLight),
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
)

object Palette {
    val Base = Color(0xFF07080C)
    val Surface = Color(0xFF15171E)
    val Text = Color(0xFFF4F5F8)
    val TextDim = Color(0xA6F4F5F8)
    val TextFaint = Color(0x66F4F5F8)
}

val LocalRoundCorners = androidx.compose.runtime.compositionLocalOf { true }

// Ecken je nach Einstellung: außen gilt die für Kacheln, in den Reihen darunter die für Cover
@androidx.compose.runtime.Composable
fun coverShape(radius: androidx.compose.ui.unit.Dp): androidx.compose.ui.graphics.Shape =
    if (LocalRoundCorners.current) androidx.compose.foundation.shape.RoundedCornerShape(radius) else androidx.compose.ui.graphics.RectangleShape

// Gimbo ist immer links nach rechts aufgebaut (Reihen, Pfeile und Randprüfungen der Steuerkreuz-Navigation)
@androidx.compose.runtime.Composable
fun LeftToRight(content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
        content = content,
    )
}
