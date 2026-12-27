package com.lumee.browser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.model.AiAssistantProvider
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.lumeePressScale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AiAssistantLauncherButton(
    provider: AiAssistantProvider,
    isPrivate: Boolean,
    compact: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visualSize = if (compact) 31.dp else 38.dp
    val iconSize = if (compact) 17.dp else 21.dp
    val hitSize = if (compact) 40.dp else 44.dp
    val interactionSource = remember { MutableInteractionSource() }
    val glass = LocalLumeeGlassPalette.current
    Box(
        modifier = modifier
            .size(hitSize)
            .lumeePressScale(interactionSource = interactionSource, pressedScale = 0.92f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "Open ${provider.displayName}" },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(
                    if (isPrivate) Color(0xCC2D214F)
                    else glass.floatingFill
                )
                .border(
                    width = 0.9.dp,
                    color = if (isPrivate) Color(0xFFC084FC).copy(alpha = 0.45f)
                    else Color(provider.accentHex).copy(alpha = 0.42f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AiAssistantIcon(provider = provider, size = iconSize)
        }
    }
}

@Composable
fun AiAssistantIcon(
    provider: AiAssistantProvider,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when (provider) {
            AiAssistantProvider.CHATGPT -> {
                // Interlocking geometric hex-petals in ChatGPT Emerald (#10A37F)
                val accent = Color(0xFF10A37F)
                val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
                val r = w * 0.23f
                for (i in 0 until 6) {
                    val angle = Math.toRadians((i * 60).toDouble())
                    val px = cx + (r * 0.72f * cos(angle)).toFloat()
                    val py = cy + (r * 0.72f * sin(angle)).toFloat()
                    drawCircle(
                        color = accent,
                        radius = r * 0.72f,
                        center = Offset(px, py),
                        style = stroke
                    )
                }
            }

            AiAssistantProvider.COPILOT -> {
                // Dual-ribbon swirl motif in Copilot Sky-Blue/Teal
                val brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2563EB), Color(0xFF06B6D4), Color(0xFF10B981)),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
                drawArc(
                    brush = brush,
                    startAngle = 210f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.56f, h * 0.56f),
                    style = Stroke(width = w * 0.16f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = brush,
                    startAngle = 30f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.32f, h * 0.28f),
                    size = Size(w * 0.56f, h * 0.56f),
                    style = Stroke(width = w * 0.16f, cap = StrokeCap.Round)
                )
            }

            AiAssistantProvider.CLAUDE -> {
                // Warm Terracotta (#D97757) 8-ray starburst spark
                val terracotta = Color(0xFFD97757)
                val outerR = w * 0.42f
                val strokeWidth = w * 0.12f
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45 + 12).toDouble())
                    val ex = cx + (outerR * cos(angle)).toFloat()
                    val ey = cy + (outerR * sin(angle)).toFloat()
                    drawLine(
                        color = terracotta,
                        start = Offset(cx, cy),
                        end = Offset(ex, ey),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = terracotta, radius = w * 0.12f, center = Offset(cx, cy))
            }

            AiAssistantProvider.PERPLEXITY -> {
                // Deep Cyan (#20808D) geometric prism / star-compass
                val teal = Color(0xFF20808D)
                val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
                val pad = w * 0.16f
                drawLine(color = teal, start = Offset(cx, pad), end = Offset(cx, h - pad), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
                drawLine(color = teal, start = Offset(pad, cy), end = Offset(w - pad, cy), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
                val diamond = Path().apply {
                    moveTo(cx, pad)
                    lineTo(w - pad, cy)
                    lineTo(cx, h - pad)
                    lineTo(pad, cy)
                    close()
                }
                drawPath(path = diamond, color = teal, style = stroke)
            }
        }
    }
}
