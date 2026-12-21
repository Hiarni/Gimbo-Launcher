package dev.hiarni.gimbo.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TileArt(key: String, modifier: Modifier = Modifier) {
    when (key) {
        "jellyfin" -> JellyfinTile(modifier)
        "ephyro" -> EphyroTile(modifier)
        "smarttube" -> SmartTubeTile(modifier)
        else -> Box(modifier.fillMaxSize().background(Palette.Surface))
    }
}

private val JfGround = Color(0xFF0F1020)

@Composable
private fun JellyfinTile(modifier: Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(JfGround)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF2A2140), Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.20f),
                        radius = size.width * 0.70f,
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Canvas(Modifier.size(74.dp)) {
                val u = size.width / 74f
                val gradient = Brush.linearGradient(
                    listOf(Color(0xFFB16BE3), Color(0xFF16A3E6)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val outer = Path().apply {
                    moveTo(37f * u, 8f * u); lineTo(66f * u, 62f * u); lineTo(8f * u, 62f * u); close()
                }
                drawPath(outer, gradient, style = Fill)
                drawPath(outer, gradient, style = Stroke(width = 6f * u, join = StrokeJoin.Round))
                val inner = Path().apply {
                    moveTo(37f * u, 32f * u); lineTo(48f * u, 52f * u); lineTo(26f * u, 52f * u); close()
                }
                drawPath(inner, JfGround, style = Fill)
                drawPath(inner, JfGround, style = Stroke(width = 3f * u, join = StrokeJoin.Round))
            }
            BasicText(
                text = "Jellyfin",
                style = TextStyle(
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 50.sp,
                    letterSpacing = (-1.5).sp,
                    color = Color.White,
                ),
            )
        }
    }
}

private val EpGround = Color(0xFF130A22)

// Ephyro: Qualle mit Play-Taste aus dem App-Symbol, daneben der Schriftzug (Aufbau wie die Jellyfin-Kachel)
@Composable
private fun EphyroTile(modifier: Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1E0B33), Color(0xFF0D1020))))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF3B1A5C), Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.20f),
                        radius = size.width * 0.70f,
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Die Fläche umschließt nur Schirm (ab 7,3) und Fangarme (bis 66,7), so steht die Qualle mittig neben dem Schriftzug
            Canvas(Modifier.size(width = 74.dp, height = 62.dp)) {
                val u = size.width / 72f
                fun x(v: Float) = v * u
                fun y(v: Float) = (v - 6.8f) * u
                val bell = Path().apply {
                    moveTo(x(5.4f), y(34.1f))
                    cubicTo(x(5.4f), y(-1.6f), x(66.6f), y(-1.6f), x(66.6f), y(34.1f))
                    quadraticTo(x(58.95f), y(29.85f), x(51.3f), y(34.1f))
                    quadraticTo(x(43.65f), y(29.85f), x(36f), y(34.1f))
                    quadraticTo(x(28.35f), y(29.85f), x(20.7f), y(34.1f))
                    quadraticTo(x(13.05f), y(29.85f), x(5.4f), y(34.1f))
                    close()
                }
                drawPath(
                    bell,
                    Brush.verticalGradient(listOf(Color(0xFFF9A8D4), Color(0xFFA78BFA)), startY = y(7.3f), endY = y(34.1f)),
                )
                val play = Path().apply {
                    moveTo(x(30.9f), y(13.7f)); lineTo(x(44.5f), y(21.35f)); lineTo(x(30.9f), y(29f)); close()
                }
                drawPath(play, EpGround, style = Fill)
                drawPath(play, EpGround, style = Stroke(width = 2.55f * u, join = StrokeJoin.Round))
                // Vier gewellte Fangarme (Mitte 36, ab 37,5; Maßstab 0,85)
                val k = 0.85f
                for (dx in floatArrayOf(-22f, -8f, 8f, 22f)) {
                    val sx = 36f + dx * k
                    val arm = Path().apply {
                        moveTo(x(sx), y(37.5f))
                        quadraticTo(x(sx + 5f * k), y(37.5f + 8f * k), x(sx), y(37.5f + 16f * k))
                        quadraticTo(x(sx - 5f * k), y(37.5f + 24f * k), x(sx), y(37.5f + 32f * k))
                    }
                    drawPath(arm, Color(0xFFC4B5FD), style = Stroke(width = 4f * u, cap = StrokeCap.Round))
                }
            }
            BasicText(
                text = "Ephyro",
                style = TextStyle(
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 50.sp,
                    letterSpacing = (-1.5).sp,
                    color = Color.White,
                ),
            )
        }
    }
}

private val StRed = Color(0xFFFF3B30)

@Composable
private fun SmartTubeTile(modifier: Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF1A1A1D), Color(0xFF0C0C0E)))),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Canvas(Modifier.size(width = 78.dp, height = 56.dp)) {
                val u = size.width / 78f
                drawRoundRect(StRed, cornerRadius = CornerRadius(16f * u, 16f * u))
                val play = Path().apply {
                    moveTo(31f * u, 16f * u); lineTo(31f * u, 40f * u); lineTo(51f * u, 28f * u); close()
                }
                drawPath(play, Color.White)
            }
            BasicText(
                text = buildAnnotatedString {
                    append("Smart")
                    withStyle(SpanStyle(color = StRed)) { append("Tube") }
                },
                style = TextStyle(
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize = 46.sp,
                    letterSpacing = (-1.5).sp,
                    color = Color.White,
                ),
            )
        }
    }
}
