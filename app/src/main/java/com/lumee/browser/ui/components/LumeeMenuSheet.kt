package com.lumee.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.lumeePressScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumeeMenuSheet(
    activeTab: BrowserTab,
    currentEngine: SearchEngine,
    isBookmarked: Boolean,
    pageZoomPercent: Int,
    isSearchPickerExpanded: Boolean,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onToggleSearchPicker: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onOpenFrequentlyVisited: () -> Unit,
    onOpenRecentlyVisited: () -> Unit,
    onGoForward: () -> Unit,
    onReload: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSharePage: () -> Unit,
    onCopyUrl: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onChangeZoom: (Int) -> Unit
) {
    val glass = LocalLumeeGlassPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetFill
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Page action strip when viewing a website
            if (!activeTab.isHomePage) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = glass.cardFill,
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, glass.glassBorder)
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(onClick = { onDismiss(); onGoForward() }, enabled = activeTab.canGoForward) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward")
                            }
                            IconButton(onClick = { onDismiss(); onReload() }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                            }
                            IconButton(onClick = { onDismiss(); onToggleBookmark() }) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Bookmark page",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { onDismiss(); onSharePage() }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share")
                            }
                            IconButton(onClick = { onDismiss(); onCopyUrl() }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy URL")
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onDismiss()
                                        onToggleDesktopMode()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DesktopWindows,
                                    contentDescription = null,
                                    tint = if (activeTab.isDesktopMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeTab.isDesktopMode) "Desktop: ON" else "Desktop site",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (activeTab.isDesktopMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onChangeZoom((pageZoomPercent - 10).coerceAtLeast(50)) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "$pageZoomPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clickable { onChangeZoom(100) }
                                        .padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { onChangeZoom((pageZoomPercent + 10).coerceAtMost(200)) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // SECTION A — QUICK ACTIONS (3-column icon grid)
            MenuSectionLabel("QUICK ACTIONS")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuActionTile(
                        icon = Icons.Rounded.Add,
                        label = "New Tab",
                        onClick = { onDismiss(); onNewTab() },
                        modifier = Modifier.weight(1f)
                    )
                    MenuActionTile(
                        icon = Icons.Rounded.Bookmarks,
                        label = "Bookmarks",
                        onClick = { onDismiss(); onOpenBookmarks() },
                        modifier = Modifier.weight(1f)
                    )
                    MenuActionTile(
                        icon = Icons.Rounded.History,
                        label = "History",
                        onClick = { onDismiss(); onOpenHistory() },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuActionTile(
                        icon = Icons.Rounded.Download,
                        label = "Downloads",
                        onClick = { onDismiss(); onOpenDownloads() },
                        modifier = Modifier.weight(1f)
                    )
                    MenuActionTile(
                        icon = Icons.Rounded.Settings,
                        label = "Settings",
                        onClick = { onDismiss(); onOpenSettings() },
                        modifier = Modifier.weight(1f)
                    )
                    MenuActionTile(
                        icon = Icons.Rounded.PrivacyTip,
                        label = "New Private Tab",
                        onClick = { onDismiss(); onNewPrivateTab() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // SECTION B — SEARCH
            MenuSectionLabel("SEARCH")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = glass.cardFill,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, glass.glassBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleSearchPicker)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(currentEngine.accentHex).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentEngine.shortBadge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(currentEngine.accentHex)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Default Search Engine",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = currentEngine.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onToggleSearchPicker) {
                            Text(if (isSearchPickerExpanded) "Hide" else "Change")
                        }
                    }

                    AnimatedVisibility(visible = isSearchPickerExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))
                            SearchEngine.entries.forEach { engine ->
                                val selected = engine == currentEngine
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            else Color.Transparent
                                        )
                                        .clickable { onSelectSearchEngine(engine) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = Color(engine.accentHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = engine.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECTION C — BROWSING ACTIVITY
            MenuSectionLabel("BROWSING ACTIVITY")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = glass.cardFill,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, glass.glassBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BrowsingActivityRow(
                        icon = Icons.Rounded.TrendingUp,
                        title = "Frequently Visited",
                        subtitle = "Websites you visit most often",
                        onClick = { onDismiss(); onOpenFrequentlyVisited() }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    BrowsingActivityRow(
                        icon = Icons.Rounded.Schedule,
                        title = "Recently Visited",
                        subtitle = "Pages opened in recent sessions",
                        onClick = { onDismiss(); onOpenRecentlyVisited() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun MenuActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLumeeGlassPalette.current
    Surface(
        modifier = modifier
            .height(84.dp)
            .lumeePressScale(pressedScale = 0.95f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(
                width = 0.8.dp,
                color = glass.glassBorder,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        color = glass.cardFill
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BrowsingActivityRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
