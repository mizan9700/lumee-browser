package com.lumee.browser.ui.bookmarks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import com.lumee.browser.ui.components.LumeeTopBar
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.LumeeAmbientBackground
import com.lumee.browser.ui.theme.LumeeLogoMark
import com.lumee.browser.ui.theme.lumeePressScale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.local.db.entities.BookmarkEntity
import com.lumee.browser.data.local.db.entities.BookmarkFolderEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    folders: List<BookmarkFolderEntity>,
    currentPageTitle: String?,
    currentPageUrl: String?,
    onOpenInCurrentTab: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onSaveBookmark: (title: String, url: String, folderId: Long?, existingId: Long?) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolderFilter by remember { mutableStateOf<Long?>(-1L) } // -1L = All, null = Unfiled
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }

    val filteredBookmarks = remember(bookmarks, searchQuery, selectedFolderFilter) {
        bookmarks.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.url.contains(searchQuery, ignoreCase = true)
            val matchesFolder = when (selectedFolderFilter) {
                -1L -> true
                null -> item.folderId == null
                else -> item.folderId == selectedFolderFilter
            }
            matchesQuery && matchesFolder
        }
    }

    LumeeAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                LumeeTopBar(
                    title = "Bookmarks",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { showNewFolderDialog = true }) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    editingBookmark = null
                    showAddDialog = true
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add bookmark")
                }
            }
        ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search bookmarks") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFolderFilter == -1L,
                    onClick = { selectedFolderFilter = -1L },
                    label = { Text("All (${bookmarks.size})") }
                )
                FilterChip(
                    selected = selectedFolderFilter == null,
                    onClick = { selectedFolderFilter = null },
                    label = { Text("General") }
                )
                folders.forEach { folder ->
                    FilterChip(
                        selected = selectedFolderFilter == folder.id,
                        onClick = { selectedFolderFilter = folder.id },
                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                        label = { Text(folder.name) }
                    )
                }
            }

            if (filteredBookmarks.isEmpty()) {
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
                            text = if (searchQuery.isBlank()) "No bookmarks yet" else "No matching bookmarks",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Save your favorite websites to reach them in one tap.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredBookmarks, key = { it.id }) { bookmark ->
                        val folderName = folders.firstOrNull { it.id == bookmark.folderId }?.name
                        BookmarkRowCard(
                            bookmark = bookmark,
                            folderName = folderName,
                            onOpenCurrent = {
                                onOpenInCurrentTab(bookmark.url)
                                onBack()
                            },
                            onOpenNewTab = {
                                onOpenInNewTab(bookmark.url)
                                onBack()
                            },
                            onEdit = {
                                editingBookmark = bookmark
                                showAddDialog = true
                            },
                            onDelete = { onDeleteBookmark(bookmark.id) }
                        )
                    }
                }
            }
        }
    }
    }

    if (showAddDialog) {
        val initialTitle = editingBookmark?.title ?: currentPageTitle.orEmpty()
        val initialUrl = editingBookmark?.url ?: currentPageUrl.orEmpty()
        val initialFolder = editingBookmark?.folderId
        BookmarkEditorDialog(
            initialTitle = initialTitle,
            initialUrl = initialUrl,
            initialFolderId = initialFolder,
            folders = folders,
            isEditing = editingBookmark != null,
            onDismiss = { showAddDialog = false },
            onSave = { title, url, folderId ->
                onSaveBookmark(title, url, folderId, editingBookmark?.id)
                showAddDialog = false
            }
        )
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New bookmark folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = folderName.isNotBlank(),
                    onClick = {
                        onCreateFolder(folderName.trim())
                        showNewFolderDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BookmarkRowCard(
    bookmark: BookmarkEntity,
    folderName: String?,
    onOpenCurrent: () -> Unit,
    onOpenNewTab: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val glass = LocalLumeeGlassPalette.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .lumeePressScale(pressedScale = 0.985f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenCurrent),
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
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bookmark.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bookmark.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!folderName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = folderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Bookmark options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Open in new tab") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenNewTab()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookmarkEditorDialog(
    initialTitle: String,
    initialUrl: String,
    initialFolderId: Long?,
    folders: List<BookmarkFolderEntity>,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, folderId: Long?) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    var folderId by remember { mutableStateOf(initialFolderId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit bookmark" else "Add bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (folders.isNotEmpty()) {
                    Text(
                        text = "Folder",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = folderId == null,
                            onClick = { folderId = null },
                            label = { Text("General") }
                        )
                        folders.forEach { folder ->
                            FilterChip(
                                selected = folderId == folder.id,
                                onClick = { folderId = folder.id },
                                label = { Text(folder.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = {
                    val normalizedUrl = if (url.contains("://")) url.trim() else "https://${url.trim()}"
                    onSave(title.ifBlank { normalizedUrl }, normalizedUrl, folderId)
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
