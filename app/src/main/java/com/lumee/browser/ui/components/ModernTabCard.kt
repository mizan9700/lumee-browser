package com.lumee.browser.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.data.model.SecurityLevel
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.LumeeLogoMark
import com.lumee.browser.ui.theme.PrivateAccent
import com.lumee.browser.ui.theme.lumeePressScale
import kotlin.math.abs

private val DomainAccentPalette = listOf(
    0xFF2563EB, // Soft Blue
    0xFF0284C7, // Sky Blue
    0xFF0F766E, // Ocean Teal
    0xFF4F46E5, // Indigo
    0xFF0369A1, // Deep Azure
    0xFF1D4ED8  // Cobalt
)

private fun fallbackAccentForDomain(domain: String, isPrivate: Boolean): Long {
    if (isPrivate) return 0xFFC084FC
    val hash = abs(domain.lowercase().hashCode())
    return DomainAccentPalette[hash % DomainAccentPalette.size]
}

@Composable
fun ModernTabCard(
    tab: BrowserTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onReload: () -> Unit,
    onDuplicate: () -> Unit,
    onOpenInNormalMode: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTabMenu by remember { mutableStateOf(false) }

    val domain = remember(tab.url, tab.isHomePage, tab.isPrivate) {
        if (tab.isHomePage) {
            if (tab.isPrivate) "Private Tab" else "Lumee Home"
        } else {
            UrlResolver.displayHostOrUrl(tab.url)
        }
    }
    val displayTitle = tab.title.ifBlank { domain }
    val badgeLetter = remember(domain) {
        domain.removePrefix("www.").firstOrNull()?.uppercaseChar()?.toString() ?: "W"
    }
    val accentHex = remember(domain, tab.isPrivate) {
        fallbackAccentForDomain(domain, tab.isPrivate)
    }

    val glass = LocalLumeeGlassPalette.current
    val borderColor = when {
        isActive && tab.isPrivate -> PrivateAccent
        isActive -> MaterialTheme.colorScheme.primary
        tab.isPrivate -> PrivateAccent.copy(alpha = 0.28f)
        else -> glass.glassBorder
    }

    val cardContainerColor = when {
        tab.isPrivate && isActive -> Color(0xE62B1F4A)
        tab.isPrivate -> Color(0xCC22183C)
        isActive -> glass.floatingFill
        else -> glass.cardFill
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .lumeePressScale(pressedScale = 0.97f)
            .semantics {
                contentDescription = if (isActive) {
                    "Active tab: $displayTitle"
                } else {
                    "Tab: $displayTitle"
                }
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (isActive) 2.2.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 1.dp)
    ) {
        Column {
            // Card Header: Favicon + Website Title + 3-Dot Context Menu + Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (tab.isHomePage) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (tab.isPrivate) Color(0xFF332458)
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (tab.isPrivate) Icons.Rounded.Shield else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (tab.isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    FaviconAvatar(
                        url = tab.url,
                        badge = badgeLetter,
                        accentHex = accentHex,
                        isPrivate = tab.isPrivate,
                        size = 22.dp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (tab.isPrivate) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = { showTabMenu = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Tab options for $displayTitle",
                            tint = if (tab.isPrivate) Color(0xFFD8CCFF)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showTabMenu,
                        onDismissRequest = { showTabMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Switch to this tab") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showTabMenu = false
                                onSelect()
                            }
                        )
                        if (!tab.isHomePage) {
                            DropdownMenuItem(
                                text = { Text("Reload") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showTabMenu = false
                                    onReload()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Duplicate tab") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showTabMenu = false
                                onDuplicate()
                            }
                        )
                        if (tab.isPrivate && onOpenInNormalMode != null) {
                            DropdownMenuItem(
                                text = { Text("Open in Normal mode") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showTabMenu = false
                                    onOpenInNormalMode()
                                }
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Close tab",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showTabMenu = false
                                onClose()
                            }
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close $displayTitle",
                        tint = if (tab.isPrivate) Color(0xFFD8CCFF)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Card Preview Area: Real Website Thumbnail OR Domain Favicon Fallback (never Lumee logo for external sites)
            val previewBrush = if (tab.isPrivate) {
                Brush.verticalGradient(
                    listOf(Color(0xFF1A1130), Color(0xFF120C22))
                )
            } else {
                val softColor = Color(accentHex)
                Brush.verticalGradient(
                    listOf(
                        softColor.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.92f)
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(previewBrush),
                contentAlignment = Alignment.Center
            ) {
                val bmp = tab.previewBitmap
                when {
                    bmp != null && !tab.isHomePage -> {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "$displayTitle preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    tab.isHomePage -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            LumeeLogoMark(size = 40.dp, isPrivate = tab.isPrivate)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (tab.isPrivate) "Private Browsing" else "Lumee Home",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (tab.isPrivate) Color(0xFFD8CCFF)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            FaviconAvatar(
                                url = tab.url,
                                badge = badgeLetter,
                                accentHex = accentHex,
                                isPrivate = tab.isPrivate,
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = domain,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (tab.isPrivate) Color(0xFFD8CCFF)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isActive) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(50),
                        color = if (tab.isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (tab.isPrivate) Color(0xFF140E24)
                                        else MaterialTheme.colorScheme.onPrimary
                                    )
                            )
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (tab.isPrivate) Color(0xFF140E24)
                                else MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Domain Name Footer Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = when {
                        tab.isPrivate -> Icons.Rounded.Shield
                        tab.securityLevel == SecurityLevel.SECURE_HTTPS -> Icons.Rounded.Lock
                        else -> Icons.Rounded.Public
                    },
                    contentDescription = null,
                    tint = when {
                        tab.isPrivate -> PrivateAccent
                        tab.securityLevel == SecurityLevel.SECURE_HTTPS -> Color(0xFF10B981)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = domain,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tab.isPrivate) Color(0xFFC4B5FD)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
