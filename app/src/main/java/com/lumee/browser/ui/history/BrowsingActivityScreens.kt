package com.lumee.browser.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.LumeeAmbientBackground
import com.lumee.browser.ui.theme.LumeeLogoMark
import com.lumee.browser.ui.theme.lumeePressScale
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.repository.ShortcutRepository
import com.lumee.browser.ui.components.FaviconAvatar
import com.lumee.browser.ui.components.LumeeTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FrequentlyVisitedScreen(
    entries: List<HistoryEntity>,
    onOpenInCurrentTab: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onBack: () -> Unit
) {
    ActivityListScreen(
        title = "Frequently Visited",
        emptyTitle = "No frequently visited sites yet",
        emptySubtitle = "Sites you visit most often will appear here.",
        emptyIcon = Icons.Rounded.TrendingUp,
        entries = entries,
        subtitleFormatter = { entry -> "${entry.visitCount} visit(s) • ${entry.url}" },
        onOpenInCurrentTab = onOpenInCurrentTab,
        onOpenInNewTab = onOpenInNewTab,
        onBack = onBack
    )
}

@Composable
fun RecentlyVisitedScreen(
    entries: List<HistoryEntity>,
    onOpenInCurrentTab: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onBack: () -> Unit
) {
    val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    ActivityListScreen(
        title = "Recently Visited",
        emptyTitle = "No recently visited sites",
        emptySubtitle = "Websites opened in normal sessions appear here.",
        emptyIcon = Icons.Rounded.Schedule,
        entries = entries,
        subtitleFormatter = { entry -> "${fmt.format(Date(entry.visitedAt))} • ${entry.url}" },
        onOpenInCurrentTab = onOpenInCurrentTab,
        onOpenInNewTab = onOpenInNewTab,
        onBack = onBack
    )
}

@Composable
private fun ActivityListScreen(
    title: String,
    emptyTitle: String,
    emptySubtitle: String,
    @Suppress("UNUSED_PARAMETER") emptyIcon: androidx.compose.ui.graphics.vector.ImageVector,
    entries: List<HistoryEntity>,
    subtitleFormatter: (HistoryEntity) -> String,
    onOpenInCurrentTab: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onBack: () -> Unit
) {
    val glass = LocalLumeeGlassPalette.current
    LumeeAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                LumeeTopBar(title = title, onBack = onBack)
            }
        ) { padding ->
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LumeeLogoMark(size = 56.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(text = emptyTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = emptySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(entries, key = { "${it.id}_${it.url}" }) { entry ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .lumeePressScale(pressedScale = 0.985f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onOpenInCurrentTab(entry.url)
                                onBack()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = glass.cardFill,
                        border = BorderStroke(0.8.dp, glass.glassBorder),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FaviconAvatar(
                                url = entry.url,
                                badge = ShortcutRepository.generateBadge(
                                    entry.title.ifBlank { UrlResolver.displayHostOrUrl(entry.url) },
                                    entry.url
                                ),
                                accentHex = ShortcutRepository.pickAccentHex(entry.url),
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title.ifBlank { UrlResolver.displayHostOrUrl(entry.url) },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleFormatter(entry),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    onOpenInNewTab(entry.url)
                                    onBack()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open in new tab"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
