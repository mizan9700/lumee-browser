package com.lumee.browser.ui.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.ui.components.LumeeTopBar
import com.lumee.browser.ui.components.ModernTabCard
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.LumeeAmbientBackground
import com.lumee.browser.ui.theme.LumeeLogoMark
import com.lumee.browser.ui.theme.PrivateAccent
import com.lumee.browser.ui.theme.PrivateBarDark
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabSwitcherScreen(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onUndoCloseTab: (tabId: String) -> Unit,
    onDiscardUndo: (tabId: String) -> Unit,
    onReloadTab: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onOpenInNormalMode: (String) -> Unit,
    onCloseAllTabs: (privateOnly: Boolean) -> Unit,
    onNewTab: (isPrivate: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val activeTab = tabs.firstOrNull { it.id == activeTabId }
    var showPrivate by rememberSaveable { mutableStateOf(activeTab?.isPrivate == true) }
    var confirmClearModePrivate by remember { mutableStateOf<Boolean?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val normalTabs = remember(tabs) { tabs.filter { !it.isPrivate } }
    val privateTabs = remember(tabs) { tabs.filter { it.isPrivate } }
    val visibleTabs = if (showPrivate) privateTabs else normalTabs

    fun closeWithUndo(tab: BrowserTab) {
        onCloseTab(tab.id)
        val label = tab.title.ifBlank { UrlResolver.displayHostOrUrl(tab.url) }
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Closed \"$label\"",
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndoCloseTab(tab.id)
                showPrivate = tab.isPrivate
            } else {
                onDiscardUndo(tab.id)
            }
        }
    }

    val glass = LocalLumeeGlassPalette.current
    LumeeAmbientBackground(isPrivate = showPrivate) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                LumeeTopBar(
                    title = if (showPrivate) "Private Tabs (${privateTabs.size})" else "Tabs (${normalTabs.size})",
                    onBack = onBack,
                    containerColor = if (showPrivate) glass.privateOverlayTint else glass.barFill,
                    contentColor = if (showPrivate) Color.White else MaterialTheme.colorScheme.onSurface,
                    actions = {
                        if (visibleTabs.isNotEmpty()) {
                            IconButton(onClick = { confirmClearModePrivate = showPrivate }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = if (showPrivate) "Clear all private tabs" else "Clear all normal tabs"
                                )
                            }
                        }
                    }
                )
            },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    onNewTab(showPrivate)
                    onBack()
                },
                icon = {
                    Icon(
                        imageVector = if (showPrivate) Icons.Rounded.Shield else Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = { Text(if (showPrivate) "New private tab" else "New tab") },
                containerColor = if (showPrivate) PrivateAccent else MaterialTheme.colorScheme.primary,
                contentColor = if (showPrivate) Color(0xFF140E24) else MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Segmented Normal / Private Switcher with dynamic counts
            val segmentedColors = SegmentedButtonDefaults.colors(
                activeContainerColor = if (showPrivate) {
                    PrivateAccent.copy(alpha = 0.24f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                activeContentColor = if (showPrivate) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                inactiveContainerColor = if (showPrivate) Color(0x9922183C) else glass.cardFill,
                inactiveContentColor = if (showPrivate) Color(0xFFD8CCFF) else MaterialTheme.colorScheme.onSurface
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SegmentedButton(
                    selected = !showPrivate,
                    onClick = { showPrivate = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = segmentedColors
                ) {
                    Text("Normal (${normalTabs.size})")
                }
                SegmentedButton(
                    selected = showPrivate,
                    onClick = { showPrivate = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = segmentedColors
                ) {
                    Text("Private (${privateTabs.size})")
                }
            }

            AnimatedContent(
                targetState = showPrivate,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "TabModeTransition",
                modifier = Modifier.weight(1f)
            ) { privateMode ->
                val modeTabs = if (privateMode) privateTabs else normalTabs
                if (modeTabs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LumeeLogoMark(size = 64.dp, isPrivate = privateMode)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (privateMode) "No private tabs open" else "No normal tabs open",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (privateMode) Color.White else MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (privateMode) {
                                    "Private sessions are isolated and won't save history, cookies, or restore after restart."
                                } else {
                                    "Tap New tab below to open a website or Lumee Home."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (privateMode) Color(0xFFC4B5FD) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val gridColumns = if (maxWidth < 600.dp) {
                            GridCells.Fixed(2)
                        } else {
                            GridCells.Adaptive(minSize = 200.dp)
                        }
                        LazyVerticalGrid(
                            columns = gridColumns,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 96.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(modeTabs, key = { it.id }) { tab ->
                                SwipeableTabGridItem(
                                    tab = tab,
                                    isActive = tab.id == activeTabId,
                                    modifier = Modifier.animateItem(),
                                    onSelect = {
                                        onSelectTab(tab.id)
                                        onBack()
                                    },
                                    onReload = {
                                        onReloadTab(tab.id)
                                        onSelectTab(tab.id)
                                        onBack()
                                    },
                                    onDuplicate = { onDuplicateTab(tab.id) },
                                    onOpenInNormalMode = if (tab.isPrivate) {
                                        {
                                            onOpenInNormalMode(tab.id)
                                            showPrivate = false
                                        }
                                    } else null,
                                    onSwipeOrClickClose = { closeWithUndo(tab) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    confirmClearModePrivate?.let { clearingPrivate ->
        AlertDialog(
            onDismissRequest = { confirmClearModePrivate = null },
            title = {
                Text(
                    if (clearingPrivate) "Close all private tabs?" else "Close all normal tabs?"
                )
            },
            text = {
                Text(
                    if (clearingPrivate) {
                        "All ${privateTabs.size} private tabs and their temporary sessions, cookies, and browsing data will be destroyed. Normal tabs will not be affected."
                    } else {
                        val privateSuffix = if (privateTabs.isNotEmpty()) {
                            " Your ${privateTabs.size} private tabs will remain open."
                        } else ""
                        "All ${normalTabs.size} normal tabs will be closed.$privateSuffix"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearModePrivate = null
                    onCloseAllTabs(clearingPrivate)
                }) {
                    Text(
                        text = if (clearingPrivate) "Clear private tabs" else "Clear normal tabs",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearModePrivate = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTabGridItem(
    tab: BrowserTab,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onReload: () -> Unit,
    onDuplicate: () -> Unit,
    onOpenInNormalMode: (() -> Unit)?,
    onSwipeOrClickClose: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.semantics {
            contentDescription = "Swipe left or right to close ${tab.title}"
        },
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.StartToEnd ||
                direction == SwipeToDismissBoxValue.EndToStart
            ) {
                onSwipeOrClickClose()
            }
        },
        backgroundContent = {
            val alignment = when (dismissState.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                else -> Alignment.Center
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f))
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close tab",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) {
        ModernTabCard(
            tab = tab,
            isActive = isActive,
            onSelect = onSelect,
            onReload = onReload,
            onDuplicate = onDuplicate,
            onOpenInNormalMode = onOpenInNormalMode,
            onClose = onSwipeOrClickClose
        )
    }
}
