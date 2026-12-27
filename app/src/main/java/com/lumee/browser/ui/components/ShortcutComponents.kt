package com.lumee.browser.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.PrivateAccent
import com.lumee.browser.ui.theme.lumeePressScale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortcutCard(
    shortcut: ShortcutEntity,
    isPrivate: Boolean,
    isReorderMode: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onDragStep: (dx: Int, dy: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val glass = LocalLumeeGlassPalette.current

    val baseModifier = modifier
        .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
        .lumeePressScale(pressedScale = 0.94f)
        .clip(RoundedCornerShape(18.dp))
        .background(if (isPrivate) Color(0xA622183C) else glass.cardFill)
        .border(
            width = if (isReorderMode) 1.2.dp else 0.8.dp,
            color = when {
                isReorderMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                isPrivate -> PrivateAccent.copy(alpha = 0.25f)
                else -> glass.glassBorder
            },
            shape = RoundedCornerShape(18.dp)
        )
        .let { mod ->
            if (isReorderMode) {
                mod.pointerInput(shortcut.id) {
                    detectDragGesturesAfterLongPress(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetX += dragAmount.x
                            dragOffsetY += dragAmount.y
                        },
                        onDragEnd = {
                            val stepX = (dragOffsetX / 96f).roundToInt()
                            val stepY = (dragOffsetY / 96f).roundToInt()
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                            if (stepX != 0 || stepY != 0) {
                                onDragStep(stepX, stepY)
                            }
                        },
                        onDragCancel = {
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                        }
                    )
                }
            } else {
                mod.combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongPress
                )
            }
        }
        .padding(vertical = 10.dp, horizontal = 4.dp)

    Column(
        modifier = baseModifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FaviconAvatar(
            url = shortcut.url,
            badge = shortcut.badge,
            accentHex = shortcut.accentHex,
            isPrivate = isPrivate,
            size = 48.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = shortcut.title,
            style = MaterialTheme.typography.labelMedium,
            color = if (isPrivate) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AddShortcutTile(
    isPrivate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLumeeGlassPalette.current
    Column(
        modifier = modifier
            .lumeePressScale(pressedScale = 0.94f)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isPrivate) Color(0x8C22183C) else glass.cardFill.copy(alpha = 0.72f))
            .border(
                width = 0.8.dp,
                color = if (isPrivate) PrivateAccent.copy(alpha = 0.28f) else glass.glassBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isPrivate) Color(0xFF281C48)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                )
                .border(
                    width = 1.dp,
                    color = if (isPrivate) PrivateAccent.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add Shortcut",
                tint = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add Shortcut",
            style = MaterialTheme.typography.labelMedium,
            color = if (isPrivate) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AddShortcutDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, url: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Website Name") },
                    placeholder = { Text("Wikipedia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL") },
                    placeholder = { Text("https://wikipedia.org") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, url) }) {
                Text("Save Shortcut")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditShortcutDialog(
    shortcut: ShortcutEntity,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (id: Long, name: String, url: String) -> Unit
) {
    var name by remember(shortcut.id) { mutableStateOf(shortcut.title) }
    var url by remember(shortcut.id) { mutableStateOf(shortcut.url) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Website Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(shortcut.id, name, url) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Shortcut?") },
        text = { Text("Are you sure you want to remove this shortcut?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutActionsSheet(
    shortcut: ShortcutEntity,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FaviconAvatar(
                    url = shortcut.url,
                    badge = shortcut.badge,
                    accentHex = shortcut.accentHex,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shortcut.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = shortcut.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider()
            SheetRowItem(Icons.AutoMirrored.Rounded.OpenInNew, "Open website") {
                onDismiss()
                onOpen()
            }
            SheetRowItem(Icons.Rounded.Edit, "Edit shortcut") {
                onDismiss()
                onEdit()
            }
            if (canMoveLeft) {
                SheetRowItem(Icons.AutoMirrored.Rounded.ArrowBack, "Move earlier") {
                    onDismiss()
                    onMoveLeft()
                }
            }
            if (canMoveRight) {
                SheetRowItem(Icons.AutoMirrored.Rounded.ArrowForward, "Move later") {
                    onDismiss()
                    onMoveRight()
                }
            }
            SheetRowItem(
                icon = Icons.Rounded.Delete,
                label = "Delete shortcut",
                tint = MaterialTheme.colorScheme.error
            ) {
                onDismiss()
                onDelete()
            }
        }
    }
}

@Composable
private fun SheetRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
