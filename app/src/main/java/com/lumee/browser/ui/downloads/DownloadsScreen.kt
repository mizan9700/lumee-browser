package com.lumee.browser.ui.downloads

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.browser.DownloadSpeedCalculator
import com.lumee.browser.browser.DownloadSpeedInfo
import com.lumee.browser.data.local.db.entities.DownloadEntity
import com.lumee.browser.data.model.DownloadStatus
import com.lumee.browser.ui.components.LumeeTopBar
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.LumeeAmbientBackground
import com.lumee.browser.ui.theme.LumeeLogoMark
import com.lumee.browser.ui.theme.lumeePressScale
import java.text.DateFormat
import java.util.Date

private enum class DownloadingFilter {
    ALL_ACTIVE_AND_ISSUES,
    ACTIVE_ONLY,
    FAILED_OR_CANCELLED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    downloadSpeeds: Map<Long, DownloadSpeedInfo> = emptyMap(),
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onOpen: (DownloadEntity) -> Unit,
    onShare: (DownloadEntity) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onDeleteFileAndRecord: (DownloadEntity) -> Unit = { onDeleteRecord(it.id) },
    onClearFinished: () -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Downloading, 1 = Completed
    var searchQuery by remember { mutableStateOf("") }
    var subFilter by remember { mutableStateOf(DownloadingFilter.ALL_ACTIVE_AND_ISSUES) }
    var deleteFileTarget by remember { mutableStateOf<DownloadEntity?>(null) }

    val activeItems = remember(downloads) {
        downloads.filter {
            val st = DownloadStatus.fromId(it.status)
            st == DownloadStatus.DOWNLOADING || st == DownloadStatus.PAUSED || st == DownloadStatus.QUEUED
        }
    }
    val issueItems = remember(downloads) {
        downloads.filter {
            val st = DownloadStatus.fromId(it.status)
            st == DownloadStatus.FAILED || st == DownloadStatus.CANCELLED
        }
    }
    val completedItems = remember(downloads) {
        downloads.filter { DownloadStatus.fromId(it.status) == DownloadStatus.COMPLETED }
    }
    val completedStorageBytes = remember(completedItems) {
        completedItems.sumOf {
            if (it.totalBytes > 0L) it.totalBytes else it.downloadedBytes.coerceAtLeast(0L)
        }
    }

    val query = searchQuery.trim()
    val filteredDownloadingTab = remember(activeItems, issueItems, subFilter, query) {
        val base = when (subFilter) {
            DownloadingFilter.ALL_ACTIVE_AND_ISSUES -> activeItems + issueItems
            DownloadingFilter.ACTIVE_ONLY -> activeItems
            DownloadingFilter.FAILED_OR_CANCELLED -> issueItems
        }
        if (query.isEmpty()) base
        else base.filter {
            it.fileName.contains(query, ignoreCase = true) ||
                it.url.contains(query, ignoreCase = true)
        }
    }
    val filteredCompletedTab = remember(completedItems, query) {
        if (query.isEmpty()) completedItems
        else completedItems.filter {
            it.fileName.contains(query, ignoreCase = true) ||
                it.url.contains(query, ignoreCase = true)
        }
    }

    LumeeAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                LumeeTopBar(
                    title = "Downloads",
                    onBack = onBack,
                    actions = {
                        if (completedItems.isNotEmpty() || issueItems.isNotEmpty()) {
                            IconButton(onClick = onClearFinished) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear finished")
                            }
                        }
                    }
                )
            }
        ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Download Summary Dashboard Header
            DownloadDashboardSummaryCard(
                totalCount = downloads.size,
                activeCount = activeItems.size,
                completedCount = completedItems.size,
                storageUsedBytes = completedStorageBytes,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Search Downloads Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search downloads by filename or URL") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Two Main Sections / Tabs: Downloading & Completed
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    val issueSuffix = if (issueItems.isNotEmpty()) " • ${issueItems.size} failed" else ""
                    Text("Downloading (${activeItems.size}$issueSuffix)")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Completed (${completedItems.size})")
                }
            }

            if (selectedTab == 0 && (activeItems.isNotEmpty() || issueItems.isNotEmpty())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = subFilter == DownloadingFilter.ALL_ACTIVE_AND_ISSUES,
                        onClick = { subFilter = DownloadingFilter.ALL_ACTIVE_AND_ISSUES },
                        label = { Text("All (${activeItems.size + issueItems.size})") }
                    )
                    FilterChip(
                        selected = subFilter == DownloadingFilter.ACTIVE_ONLY,
                        onClick = { subFilter = DownloadingFilter.ACTIVE_ONLY },
                        label = { Text("Active (${activeItems.size})") }
                    )
                    FilterChip(
                        selected = subFilter == DownloadingFilter.FAILED_OR_CANCELLED,
                        onClick = { subFilter = DownloadingFilter.FAILED_OR_CANCELLED },
                        label = { Text("Failed / Cancelled (${issueItems.size})") }
                    )
                }
            }

            val displayed = if (selectedTab == 0) filteredDownloadingTab else filteredCompletedTab

            if (displayed.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LumeeLogoMark(size = 56.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = when {
                                query.isNotEmpty() -> "No matching downloads"
                                selectedTab == 0 -> "No active downloads"
                                else -> "No completed downloads yet"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Files you download from websites appear here with live progress and storage details.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayed, key = { it.id }) { item ->
                        DownloadDashboardCard(
                            item = item,
                            speedInfo = downloadSpeeds[item.id],
                            onPause = { onPause(item.id) },
                            onResume = { onResume(item.id) },
                            onCancel = { onCancel(item.id) },
                            onRetry = { onRetry(item.id) },
                            onOpen = { onOpen(item) },
                            onShare = { onShare(item) },
                            onRemoveRecord = { onDeleteRecord(item.id) },
                            onRequestDeleteFile = { deleteFileTarget = item }
                        )
                    }
                }
            }
        }
    }
    }

    deleteFileTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteFileTarget = null },
            title = { Text("Delete downloaded file?") },
            text = {
                Text("This will permanently delete \"${target.fileName}\" from device storage and remove its download record.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteFileTarget = null
                        onDeleteFileAndRecord(target)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteFileTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DownloadDashboardSummaryCard(
    totalCount: Int,
    activeCount: Int,
    completedCount: Int,
    storageUsedBytes: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val storageFormatted = Formatter.formatShortFileSize(context, storageUsedBytes)
    val glass = LocalLumeeGlassPalette.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = glass.floatingFill,
        border = BorderStroke(0.9.dp, glass.glassBorder),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DashboardStatCell(label = "Total", value = totalCount.toString())
            DashboardStatCell(label = "Active", value = activeCount.toString())
            DashboardStatCell(label = "Completed", value = completedCount.toString())
            DashboardStatCell(label = "Storage", value = storageFormatted)
        }
    }
}

@Composable
private fun DashboardStatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DownloadDashboardCard(
    item: DownloadEntity,
    speedInfo: DownloadSpeedInfo?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRemoveRecord: () -> Unit,
    onRequestDeleteFile: () -> Unit
) {
    val context = LocalContext.current
    val status = DownloadStatus.fromId(item.status)
    val downloadedText = Formatter.formatShortFileSize(context, item.downloadedBytes)
    val hasKnownTotal = item.totalBytes > 0L
    val totalText = if (hasKnownTotal) Formatter.formatShortFileSize(context, item.totalBytes) else null
    val formattedDate = remember(item.createdAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.createdAt))
    }

    val progressPct = when {
        !hasKnownTotal -> null
        speedInfo?.progressPercent != null -> speedInfo.progressPercent
        else -> ((item.downloadedBytes.toDouble() / item.totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    val statusLabel = when (status) {
        DownloadStatus.DOWNLOADING -> "Downloading"
        DownloadStatus.PAUSED -> "Paused"
        DownloadStatus.COMPLETED -> "Completed"
        DownloadStatus.FAILED -> "Failed"
        DownloadStatus.CANCELLED -> "Cancelled"
        DownloadStatus.QUEUED -> "Starting"
    }

    val glass = LocalLumeeGlassPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .lumeePressScale(pressedScale = 0.985f),
        shape = RoundedCornerShape(18.dp),
        color = glass.cardFill,
        border = BorderStroke(0.9.dp, glass.glassBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fileIconFor(item.fileName, item.mimeType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (status == DownloadStatus.FAILED) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status == DownloadStatus.FAILED) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                when (status) {
                    DownloadStatus.DOWNLOADING -> {
                        if (item.supportsResume) {
                            IconButton(onClick = onPause) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause")
                            }
                        }
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel")
                        }
                    }

                    DownloadStatus.PAUSED -> {
                        if (item.supportsResume) {
                            IconButton(onClick = onResume) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume")
                            }
                        }
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel")
                        }
                    }

                    DownloadStatus.QUEUED -> {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel")
                        }
                    }

                    DownloadStatus.COMPLETED -> {
                        IconButton(onClick = onOpen) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open file")
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share file")
                        }
                        IconButton(onClick = onRemoveRecord) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove record")
                        }
                        IconButton(onClick = onRequestDeleteFile) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = "Delete file",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        IconButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Retry")
                        }
                        IconButton(onClick = onRemoveRecord) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove record")
                        }
                    }
                }
            }

            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED || status == DownloadStatus.QUEUED) {
                val downloadedLine = if (totalText != null) {
                    "Downloaded: $downloadedText / $totalText"
                } else {
                    "Downloaded: $downloadedText"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = downloadedLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (progressPct != null) {
                        Text(
                            text = "Progress: $progressPct%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (hasKnownTotal) {
                    LinearProgressIndicator(
                        progress = { (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                val speedBps = speedInfo?.speedBytesPerSec ?: 0L
                val speedText = if (status == DownloadStatus.PAUSED) {
                    "Paused"
                } else if (speedBps > 0L) {
                    "Speed: ${DownloadSpeedCalculator.formatSpeed(speedBps)}"
                } else {
                    "Speed: Waiting..."
                }
                val etaText = if (status == DownloadStatus.DOWNLOADING && speedInfo?.etaSeconds != null) {
                    "Remaining: ${DownloadSpeedCalculator.formatRemainingTime(speedInfo.etaSeconds)}"
                } else null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = speedText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (etaText != null) {
                        Text(
                            text = etaText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (status == DownloadStatus.COMPLETED) {
                val locationLabel = item.filePath?.takeIf { it.isNotBlank() } ?: "Downloads/Lumee"
                Text(
                    text = "${totalText ?: downloadedText} • $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Saved to: $locationLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "${item.errorMessage ?: "Transfer interrupted"} • $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status == DownloadStatus.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun fileIconFor(fileName: String, mimeType: String): ImageVector {
    val lowerName = fileName.lowercase()
    val lowerMime = mimeType.lowercase()
    return when {
        lowerName.endsWith(".apk") -> Icons.Rounded.Android
        lowerName.endsWith(".pdf") || lowerMime.contains("pdf") -> Icons.Rounded.PictureAsPdf
        lowerMime.startsWith("image/") || lowerName.endsWith(".png") || lowerName.endsWith(".jpg") || lowerName.endsWith(".webp") -> Icons.Rounded.Image
        lowerMime.startsWith("video/") || lowerName.endsWith(".mp4") || lowerName.endsWith(".mkv") -> Icons.Rounded.VideoFile
        lowerMime.startsWith("audio/") || lowerName.endsWith(".mp3") || lowerName.endsWith(".wav") -> Icons.Rounded.AudioFile
        lowerName.endsWith(".zip") || lowerName.endsWith(".rar") || lowerName.endsWith(".7z") -> Icons.Rounded.FolderZip
        lowerMime.startsWith("text/") || lowerName.endsWith(".txt") || lowerName.endsWith(".docx") -> Icons.Rounded.Description
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}
