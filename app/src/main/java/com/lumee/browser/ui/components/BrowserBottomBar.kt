package com.lumee.browser.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.ui.theme.LocalLumeeThemeMode
import com.lumee.browser.ui.theme.PrivateAccent
import com.lumee.browser.ui.theme.PrivateBarDark

/**
 * Consistent 4-action bottom navigation bar shown across BOTH the Lumee Home Screen
 * and active web pages: Back, Forward, Home, and Tabs Switcher.
 */
@Composable
fun BrowserBottomBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    isPrivate: Boolean,
    compact: Boolean = true,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalLumeeThemeMode.current
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val barBg = when {
        isPrivate -> PrivateBarDark
        themeMode == ThemeMode.GREY -> MaterialTheme.colorScheme.surface
        isDarkSurface -> MaterialTheme.colorScheme.surface
        themeMode == ThemeMode.ORANGE -> Color(0xFFFCE8D5)
        else -> Color(0xFFF1F7FF) // Light theme soft-blue bar consistent across Home & Web
    }
    val barFg = if (isPrivate) Color.White else MaterialTheme.colorScheme.onSurface
    val barHeight = if (compact) 48.dp else 54.dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barBg,
        contentColor = barFg,
        tonalElevation = 2.dp
    ) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = if (isPrivate) PrivateAccent.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = canGoBack,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (canGoBack) barFg else barFg.copy(alpha = 0.32f),
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onForward,
                    enabled = canGoForward,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (canGoForward) barFg else barFg.copy(alpha = 0.32f),
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Home",
                        tint = barFg,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenTabs)
                        .semantics { contentDescription = "Tabs ($tabCount)" }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.7.dp,
                                color = if (isPrivate) PrivateAccent else barFg,
                                shape = RoundedCornerShape(7.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tabCount > 99) "99+" else tabCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPrivate) PrivateAccent else barFg
                        )
                    }
                }
            }
        }
    }
}
