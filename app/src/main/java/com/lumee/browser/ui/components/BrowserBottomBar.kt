package com.lumee.browser.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.PrivateAccent
import com.lumee.browser.ui.theme.lumeePressScale

/**
 * Floating translucent glass capsule navigation bar shown cleanly across BOTH
 * the Lumee Home Screen and active web pages: Back, Forward, Home, and Tabs Switcher.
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
    val glass = LocalLumeeGlassPalette.current
    val dockFill = if (isPrivate) glass.privateOverlayTint else glass.floatingFill
    val dockBorder = if (isPrivate) PrivateAccent.copy(alpha = 0.34f) else glass.glassBorder
    val barFg = if (isPrivate) Color.White else MaterialTheme.colorScheme.onSurface
    val barHeight = if (compact) 48.dp else 54.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = dockFill,
            contentColor = barFg,
            border = BorderStroke(1.dp, dockBorder),
            shadowElevation = 6.dp,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onBack,
                    enabled = canGoBack,
                    interactionSource = backInteraction,
                    modifier = Modifier
                        .size(44.dp)
                        .lumeePressScale(backInteraction, pressedScale = 0.90f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (canGoBack) barFg else barFg.copy(alpha = 0.30f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                val forwardInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onForward,
                    enabled = canGoForward,
                    interactionSource = forwardInteraction,
                    modifier = Modifier
                        .size(44.dp)
                        .lumeePressScale(forwardInteraction, pressedScale = 0.90f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (canGoForward) barFg else barFg.copy(alpha = 0.30f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                val homeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onHome,
                    interactionSource = homeInteraction,
                    modifier = Modifier
                        .size(44.dp)
                        .lumeePressScale(homeInteraction, pressedScale = 0.90f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Home",
                        tint = barFg,
                        modifier = Modifier.size(21.dp)
                    )
                }

                val tabsInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .lumeePressScale(tabsInteraction, pressedScale = 0.90f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = tabsInteraction,
                            indication = null,
                            onClick = onOpenTabs
                        )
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
