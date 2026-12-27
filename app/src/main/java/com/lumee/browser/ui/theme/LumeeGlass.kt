package com.lumee.browser.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.model.AccentColorPreset
import com.lumee.browser.data.model.ThemeMode

/**
 * Lightweight glassmorphism tokens tuned per theme + Private Mode.
 * Uses cached static translucent layers and hairline specular borders instead of
 * expensive real-time RenderEffect blur passes so 2 GB - 4 GB devices stay smooth.
 */
@Immutable
data class LumeeGlassPalette(
    val barFill: Color,
    val floatingFill: Color,
    val cardFill: Color,
    val tileFill: Color,
    val glassBorder: Color,
    val specularHighlight: Color,
    val sheetFill: Color,
    val ambientTopGlow: Color,
    val ambientBottomGlow: Color,
    val privateOverlayTint: Color
)

val LocalLumeeGlassPalette = staticCompositionLocalOf {
    buildLumeeGlassPalette(ThemeMode.LIGHT, AccentColorPreset.SOFT_BLUE)
}

fun buildLumeeGlassPalette(
    effectiveMode: ThemeMode,
    accent: AccentColorPreset
): LumeeGlassPalette {
    val accentColor = Color(accent.primaryLightHex)
    val darkAccentColor = Color(accent.primaryDarkHex)
    return when (effectiveMode) {
        ThemeMode.DARK -> LumeeGlassPalette(
            barFill = Color(0xD9101A2E),
            floatingFill = Color(0xE8131F36),
            cardFill = Color(0xBF15223B),
            tileFill = Color(0xB31B2A48),
            glassBorder = Color(0xFF3E5278).copy(alpha = 0.52f),
            specularHighlight = Color.White.copy(alpha = 0.14f),
            sheetFill = Color(0xF2121D33),
            ambientTopGlow = darkAccentColor.copy(alpha = 0.18f),
            ambientBottomGlow = Color(0xFF2CD4FF).copy(alpha = 0.11f),
            privateOverlayTint = Color(0xE01F1638)
        )
        ThemeMode.GREY -> LumeeGlassPalette(
            barFill = Color(0xDE343940),
            floatingFill = Color(0xEB373D45),
            cardFill = Color(0xCC3A4048),
            tileFill = Color(0xC2434A54),
            glassBorder = LumeeBorderDarkGrey.copy(alpha = 0.72f),
            specularHighlight = Color.White.copy(alpha = 0.15f),
            sheetFill = Color(0xF231363D),
            ambientTopGlow = LumeeAccentDarkGrey.copy(alpha = 0.18f),
            ambientBottomGlow = Color(0xFF6B7788).copy(alpha = 0.14f),
            privateOverlayTint = Color(0xE01F1638)
        )
        ThemeMode.ORANGE -> LumeeGlassPalette(
            barFill = Color(0xE0FFFFFF),
            floatingFill = Color(0xEBFFF3E7),
            cardFill = Color(0xD6FFFFFF),
            tileFill = Color(0xCCFCE8D5),
            glassBorder = LumeeBorderOrange.copy(alpha = 0.85f),
            specularHighlight = Color.White.copy(alpha = 0.72f),
            sheetFill = Color(0xF5FFF9F2),
            ambientTopGlow = LumeeAccentOrange.copy(alpha = 0.15f),
            ambientBottomGlow = Color(0xFFFADBBF).copy(alpha = 0.28f),
            privateOverlayTint = Color(0xE01F1638)
        )
        ThemeMode.LIGHT, ThemeMode.SYSTEM -> LumeeGlassPalette(
            barFill = Color(0xDEFFFFFF),
            floatingFill = Color(0xEBEDF5FF),
            cardFill = Color(0xD1FFFFFF),
            tileFill = Color(0xC4EBF3FE),
            glassBorder = Color.White.copy(alpha = 0.85f),
            specularHighlight = accentColor.copy(alpha = 0.20f),
            sheetFill = Color(0xF5F8FBFF),
            ambientTopGlow = accentColor.copy(alpha = 0.13f),
            ambientBottomGlow = Color(0xFF00B8F4).copy(alpha = 0.10f),
            privateOverlayTint = Color(0xE01F1638)
        )
    }
}

/**
 * Lightweight ambient backdrop using two radial gradients (zero offscreen RenderEffect blur)
 * used strictly behind Lumee's own native UI (Home, Settings, Tabs, Downloads, Bookmarks, History).
 * Never applied over GeckoView website rendering.
 */
@Composable
fun LumeeAmbientBackground(
    isPrivate: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLumeeGlassPalette.current
    val baseColor = if (isPrivate) Color(0xFF140E24) else MaterialTheme.colorScheme.background
    val topGlow = if (isPrivate) PrivateAccent.copy(alpha = 0.16f) else glass.ambientTopGlow
    val bottomGlow = if (isPrivate) Color(0xFF4C1D95).copy(alpha = 0.22f) else glass.ambientBottomGlow

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawWithCache {
                val topBrush = Brush.radialGradient(
                    colors = listOf(topGlow, Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.08f),
                    radius = (size.maxDimension * 0.58f).coerceAtLeast(1f)
                )
                val bottomBrush = Brush.radialGradient(
                    colors = listOf(bottomGlow, Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.78f),
                    radius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawRect(topBrush)
                    drawRect(bottomBrush)
                }
            },
        content = content
    )
}

@Composable
fun LumeeGlassCard(
    shape: Shape,
    modifier: Modifier = Modifier,
    isPrivate: Boolean = false,
    isHighlighted: Boolean = false,
    elevation: Dp = 2.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalLumeeGlassPalette.current
    val resolvedFill = containerColor ?: when {
        isPrivate && isHighlighted -> Color(0xDC2C1F4D)
        isPrivate -> Color(0xCC22183C)
        isHighlighted -> glass.floatingFill
        else -> glass.cardFill
    }
    val resolvedBorder = borderColor ?: when {
        isPrivate && isHighlighted -> PrivateAccent.copy(alpha = 0.75f)
        isPrivate -> PrivateAccent.copy(alpha = 0.28f)
        isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> glass.glassBorder
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = resolvedFill,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 0.9.dp, resolvedBorder),
        shadowElevation = elevation,
        tonalElevation = 1.dp,
        content = content
    )
}

fun Modifier.lumeeGlassBorder(
    shape: Shape,
    color: Color,
    width: Dp = 0.9.dp
): Modifier = this.border(width = width, color = color, shape = shape)

/**
 * Subtle tactile press-scale animation that respects Android animator duration scaling.
 */
fun Modifier.lumeePressScale(
    interactionSource: MutableInteractionSource? = null,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val animEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val scale by animateFloatAsState(
        targetValue = if (pressed && animEnabled) pressedScale else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "lumeePressScale"
    )
    if (!animEnabled) this else this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
