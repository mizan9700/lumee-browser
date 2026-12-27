package com.lumee.browser.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.ui.components.AddShortcutDialog
import com.lumee.browser.ui.components.AddShortcutTile
import com.lumee.browser.ui.components.ConfirmDeleteDialog
import com.lumee.browser.ui.components.EditShortcutDialog
import com.lumee.browser.ui.components.LumeeSearchBar
import com.lumee.browser.ui.components.ShortcutActionsSheet
import com.lumee.browser.ui.components.ShortcutCard
import com.lumee.browser.ui.shortcuts.ShortcutEditorState
import com.lumee.browser.ui.theme.LumeeLogoMark
import com.lumee.browser.ui.theme.PrivateAccent

private sealed interface ShortcutGridCell {
    data class Item(val shortcut: ShortcutEntity, val index: Int) : ShortcutGridCell
    data object AddTile : ShortcutGridCell
}

@Composable
fun HomeScreen(
    isPrivate: Boolean,
    searchEngine: SearchEngine,
    shortcuts: List<ShortcutEntity>,
    editorState: ShortcutEditorState,
    isVoiceSearchAvailable: Boolean,
    onFocusSearchBar: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onVisualSearchClick: () -> Unit = {},
    onOpenUrl: (String) -> Unit,
    onOpenAddShortcut: () -> Unit,
    onOpenEditShortcut: (ShortcutEntity) -> Unit,
    onRequestDeleteShortcut: (ShortcutEntity) -> Unit,
    onSaveNewShortcut: (name: String, url: String) -> Unit,
    onSaveEditedShortcut: (id: Long, name: String, url: String) -> Unit,
    onConfirmDeleteShortcut: () -> Unit,
    onDismissShortcutDialogs: () -> Unit,
    onMoveShortcut: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var actionTarget by remember { mutableStateOf<ShortcutEntity?>(null) }
    var isReorderMode by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isPrivate) Color(0xFF140E24) else MaterialTheme.colorScheme.background
            )
    ) {
        val isWide = maxWidth >= 600.dp
        val columns = if (isWide) 6 else 4

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isWide) 32.dp else 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isPrivate) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PrivateAccent.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = PrivateAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Private Browsing",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrivateAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    Spacer(modifier = Modifier.height(if (isWide) 28.dp else 18.dp))
                }

                // Compact Lumee Welcome & Branding Area
                LumeeLogoMark(size = 48.dp, isPrivate = isPrivate)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isPrivate) "Lumee Private" else "Lumee",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isPrivate) Color.White else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isPrivate) {
                        "Your private session stays isolated and leaves no history."
                    } else {
                        "Your web, your way."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isPrivate) Color(0xFFC4B5FD)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Unified Search Input
                LumeeSearchBar(
                    searchEngine = searchEngine,
                    isPrivate = isPrivate,
                    isVoiceSearchAvailable = isVoiceSearchAvailable,
                    onSearchClick = onFocusSearchBar,
                    onVoiceSearchClick = onVoiceSearchClick,
                    onVisualSearchClick = onVisualSearchClick
                )

                Spacer(modifier = Modifier.height(30.dp))

                // Quick Shortcuts Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Shortcuts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPrivate) Color.White else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (shortcuts.size > 1) {
                        TextButton(onClick = { isReorderMode = !isReorderMode }) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isReorderMode) "Done" else "Reorder")
                        }
                    }
                }

                if (isReorderMode) {
                    Text(
                        text = "Long-press and drag any shortcut to reorder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPrivate) Color(0xFFC4B5FD) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                }

                val cells = buildList<ShortcutGridCell> {
                    shortcuts.forEachIndexed { idx, shortcut ->
                        add(ShortcutGridCell.Item(shortcut, idx))
                    }
                    add(ShortcutGridCell.AddTile)
                }
                val rows = cells.chunked(columns)

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rows.forEach { rowCells ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCells.forEach { cell ->
                                when (cell) {
                                    is ShortcutGridCell.Item -> {
                                        ShortcutCard(
                                            shortcut = cell.shortcut,
                                            isPrivate = isPrivate,
                                            isReorderMode = isReorderMode,
                                            onClick = { onOpenUrl(cell.shortcut.url) },
                                            onLongPress = { actionTarget = cell.shortcut },
                                            onDragStep = { dx, dy ->
                                                val targetIdx = (cell.index + dx + dy * columns)
                                                    .coerceIn(0, shortcuts.lastIndex)
                                                if (targetIdx != cell.index) {
                                                    onMoveShortcut(cell.index, targetIdx)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    ShortcutGridCell.AddTile -> {
                                        AddShortcutTile(
                                            isPrivate = isPrivate,
                                            onClick = onOpenAddShortcut,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            repeat(columns - rowCells.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    actionTarget?.let { target ->
        val idx = shortcuts.indexOfFirst { it.id == target.id }
        ShortcutActionsSheet(
            shortcut = target,
            canMoveLeft = idx > 0,
            canMoveRight = idx in 0 until shortcuts.lastIndex,
            onDismiss = { actionTarget = null },
            onOpen = { onOpenUrl(target.url) },
            onEdit = { onOpenEditShortcut(target) },
            onDelete = { onRequestDeleteShortcut(target) },
            onMoveLeft = { if (idx > 0) onMoveShortcut(idx, idx - 1) },
            onMoveRight = { if (idx in 0 until shortcuts.lastIndex) onMoveShortcut(idx, idx + 1) }
        )
    }

    if (editorState.isAddOpen) {
        AddShortcutDialog(
            errorMessage = editorState.errorMessage,
            onDismiss = onDismissShortcutDialogs,
            onSave = onSaveNewShortcut
        )
    }

    editorState.editingShortcut?.let { editing ->
        EditShortcutDialog(
            shortcut = editing,
            errorMessage = editorState.errorMessage,
            onDismiss = onDismissShortcutDialogs,
            onSave = onSaveEditedShortcut
        )
    }

    if (editorState.deletingShortcut != null) {
        ConfirmDeleteDialog(
            onDismiss = onDismissShortcutDialogs,
            onConfirm = onConfirmDeleteShortcut
        )
    }
}
