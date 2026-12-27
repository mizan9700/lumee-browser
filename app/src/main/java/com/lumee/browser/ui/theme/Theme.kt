package com.lumee.browser.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lumee.browser.data.model.AccentColorPreset
import com.lumee.browser.data.model.ThemeMode

val LocalLumeeThemeMode = staticCompositionLocalOf { ThemeMode.LIGHT }

private fun buildLightColorScheme(accent: AccentColorPreset) = lightColorScheme(
    primary = Color(accent.primaryLightHex),
    onPrimary = LumeeOnPrimaryLight,
    primaryContainer = Color(accent.containerLightHex),
    onPrimaryContainer = LumeeOnPrimaryContainerLight,
    secondary = LumeeSecondaryLight,
    onSecondary = LumeeOnSecondaryLight,
    secondaryContainer = LumeeSecondaryContainerLight,
    onSecondaryContainer = LumeeOnSecondaryContainerLight,
    tertiary = LumeeTertiaryLight,
    onTertiary = LumeeOnTertiaryLight,
    tertiaryContainer = LumeeTertiaryContainerLight,
    onTertiaryContainer = LumeeOnTertiaryContainerLight,
    background = LumeeBackgroundLight,
    onBackground = LumeeOnBackgroundLight,
    surface = LumeeSurfaceLight,
    onSurface = LumeeOnSurfaceLight,
    surfaceVariant = LumeeSurfaceVariantLight,
    onSurfaceVariant = LumeeOnSurfaceVariantLight,
    outline = LumeeOutlineLight
)

private fun buildDarkColorScheme(accent: AccentColorPreset) = darkColorScheme(
    primary = Color(accent.primaryDarkHex),
    onPrimary = LumeeOnPrimaryDark,
    primaryContainer = Color(accent.containerDarkHex),
    onPrimaryContainer = LumeeOnPrimaryContainerDark,
    secondary = LumeeSecondaryDark,
    onSecondary = LumeeOnSecondaryDark,
    secondaryContainer = LumeeSecondaryContainerDark,
    onSecondaryContainer = LumeeOnSecondaryContainerDark,
    tertiary = LumeeTertiaryDark,
    onTertiary = LumeeOnTertiaryDark,
    tertiaryContainer = LumeeTertiaryContainerDark,
    onTertiaryContainer = LumeeOnTertiaryContainerDark,
    background = LumeeBackgroundDark,
    onBackground = LumeeOnBackgroundDark,
    surface = LumeeSurfaceDark,
    onSurface = LumeeOnSurfaceDark,
    surfaceVariant = LumeeSurfaceVariantDark,
    onSurfaceVariant = LumeeOnSurfaceVariantDark,
    outline = LumeeOutlineDark
)

private fun buildDarkGreyColorScheme() = darkColorScheme(
    primary = LumeeAccentDarkGrey,
    onPrimary = Color(0xFF1A1D22),
    primaryContainer = LumeeSecondarySurfaceDarkGrey,
    onPrimaryContainer = LumeeTextPrimaryDarkGrey,
    secondary = Color(0xFF9AA6B7),
    onSecondary = Color(0xFF1A1D22),
    secondaryContainer = LumeeSecondarySurfaceDarkGrey,
    onSecondaryContainer = LumeeTextPrimaryDarkGrey,
    tertiary = Color(0xFFC8D1DE),
    onTertiary = Color(0xFF1A1D22),
    tertiaryContainer = LumeeSurfaceDarkGrey,
    onTertiaryContainer = LumeeTextPrimaryDarkGrey,
    background = LumeeBackgroundDarkGrey,
    onBackground = LumeeTextPrimaryDarkGrey,
    surface = LumeeSurfaceDarkGrey,
    onSurface = LumeeTextPrimaryDarkGrey,
    surfaceVariant = LumeeSecondarySurfaceDarkGrey,
    onSurfaceVariant = LumeeTextSecondaryDarkGrey,
    outline = LumeeBorderDarkGrey,
    outlineVariant = LumeeBorderDarkGrey
)

private fun buildOrangeColorScheme() = lightColorScheme(
    primary = LumeeAccentOrange,
    onPrimary = Color.White,
    primaryContainer = LumeeSurfaceVariantOrange,
    onPrimaryContainer = Color(0xFF5C2D05),
    secondary = LumeeAccentDarkOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFADBBF),
    onSecondaryContainer = Color(0xFF4A2304),
    tertiary = Color(0xFFF5A24E),
    onTertiary = LumeeTextPrimaryOrange,
    tertiaryContainer = Color(0xFFFFEFE0),
    onTertiaryContainer = LumeeTextPrimaryOrange,
    background = LumeeBackgroundOrange,
    onBackground = LumeeTextPrimaryOrange,
    surface = LumeeSurfaceOrange,
    onSurface = LumeeTextPrimaryOrange,
    surfaceVariant = LumeeSurfaceVariantOrange,
    onSurfaceVariant = LumeeTextSecondaryOrange,
    outline = LumeeBorderOrange
)

@Composable
fun LumeeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColorPreset: AccentColorPreset = AccentColorPreset.SOFT_BLUE,
    isPrivateSession: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveMode = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT
        else -> themeMode
    }
    val colorScheme = when (effectiveMode) {
        ThemeMode.LIGHT -> buildLightColorScheme(accentColorPreset)
        ThemeMode.DARK -> buildDarkColorScheme(accentColorPreset)
        ThemeMode.GREY -> buildDarkGreyColorScheme()
        ThemeMode.ORANGE -> buildOrangeColorScheme()
        ThemeMode.SYSTEM -> buildLightColorScheme(accentColorPreset)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val useLightSystemIcons = !isPrivateSession &&
            effectiveMode != ThemeMode.DARK &&
            effectiveMode != ThemeMode.GREY
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useLightSystemIcons
            controller.isAppearanceLightNavigationBars = useLightSystemIcons
        }
    }

    val glassPalette = buildLumeeGlassPalette(effectiveMode, accentColorPreset)

    CompositionLocalProvider(
        LocalLumeeThemeMode provides effectiveMode,
        LocalLumeeGlassPalette provides glassPalette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumeeTypography,
            content = content
        )
    }
}
