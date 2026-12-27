package com.lumee.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.browser.ResolvedInput
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.model.AddressSuggestion
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.SuggestionSource
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.PrivateAccent

@Composable
fun SearchSuggestionsPanel(
    query: String,
    searchEngine: SearchEngine,
    suggestions: List<AddressSuggestion>,
    isLoadingRemote: Boolean,
    highlightedIndex: Int,
    isPrivate: Boolean,
    onSelectSuggestion: (AddressSuggestion) -> Unit,
    onFillQuery: (String) -> Unit,
    onDeleteRecentSearch: (String) -> Unit = {},
    onClearAllRecentSearches: () -> Unit = {},
    onConfirmDialogVisibilityChanged: (Boolean) -> Unit = {},
    onSubmitQuery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmed = query.trim()
    val resolvedPreview = if (trimmed.isNotEmpty()) {
        UrlResolver.resolve(trimmed, searchEngine)
    } else null

    val hasRecentSearches = suggestions.any { it.source == SuggestionSource.RECENT_SEARCH }
    var confirmClearAll by remember { mutableStateOf(false) }

    fun setConfirmClearAll(show: Boolean) {
        confirmClearAll = show
        onConfirmDialogVisibilityChanged(show)
    }

    DisposableEffect(Unit) {
        onDispose { onConfirmDialogVisibilityChanged(false) }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        color = Color.Transparent
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLoadingRemote) {
                item(key = "loading_remote") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Loading ${searchEngine.displayName} suggestions...",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPrivate) Color(0xFFC4B5FD)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (trimmed.isNotEmpty()) {
                item(key = "primary_action") {
                    val isUrl = resolvedPreview is ResolvedInput.LoadUrl
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSubmitQuery(trimmed) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isPrivate) Color(0xFF22183C)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isUrl) Icons.Rounded.Public else Icons.Rounded.Search,
                                contentDescription = null,
                                tint = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (resolvedPreview is ResolvedInput.LoadUrl) {
                                        "Open ${resolvedPreview.url}"
                                    } else {
                                        "Search \"$trimmed\" with ${searchEngine.displayName}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isPrivate) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (hasRecentSearches && !isPrivate) {
                item(key = "recent_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent searches",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { setConfirmClearAll(true) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Clear All", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (suggestions.isEmpty() && trimmed.isEmpty()) {
                item(key = "empty_search_prompt") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Type a website URL or search with ${searchEngine.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isPrivate) Color(0xFFC4B5FD)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            itemsIndexed(
                items = suggestions,
                key = { _, item -> "${item.source}_${item.navigationInput}" }
            ) { idx, suggestion ->
                val isHighlighted = idx == highlightedIndex
                if (suggestion.source == SuggestionSource.RECENT_SEARCH) {
                    SwipeableRecentSearchRow(
                        suggestion = suggestion,
                        query = trimmed,
                        isHighlighted = isHighlighted,
                        isPrivate = isPrivate,
                        modifier = Modifier.animateItem(),
                        onClick = { onSelectSuggestion(suggestion) },
                        onDelete = { onDeleteRecentSearch(suggestion.navigationInput) }
                    )
                } else {
                    SuggestionRowItem(
                        suggestion = suggestion,
                        query = trimmed,
                        isHighlighted = isHighlighted,
                        isPrivate = isPrivate,
                        modifier = Modifier.animateItem(),
                        onClick = { onSelectSuggestion(suggestion) },
                        onTrailingAction = { onFillQuery(suggestion.navigationInput) },
                        isDeleteTrailing = false
                    )
                }
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { setConfirmClearAll(false) },
            title = { Text("Clear Recent Searches?") },
            text = {
                Text("This will remove all saved recent search suggestions. Your bookmarks and browsing history will remain unchanged.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        setConfirmClearAll(false)
                        onClearAllRecentSearches()
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { setConfirmClearAll(false) }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableRecentSearchRow(
    suggestion: AddressSuggestion,
    query: String,
    isHighlighted: Boolean,
    isPrivate: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.StartToEnd ||
                direction == SwipeToDismissBoxValue.EndToStart
            ) {
                onDelete()
            }
        },
        backgroundContent = {
            val align = when (dismissState.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 18.dp),
                contentAlignment = align
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Remove recent search",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    ) {
        SuggestionRowItem(
            suggestion = suggestion,
            query = query,
            isHighlighted = isHighlighted,
            isPrivate = isPrivate,
            onClick = onClick,
            onTrailingAction = onDelete,
            isDeleteTrailing = true
        )
    }
}

@Composable
private fun SuggestionRowItem(
    suggestion: AddressSuggestion,
    query: String,
    isHighlighted: Boolean,
    isPrivate: Boolean,
    onClick: () -> Unit,
    onTrailingAction: () -> Unit,
    isDeleteTrailing: Boolean,
    modifier: Modifier = Modifier
) {
    val icon = when (suggestion.source) {
        SuggestionSource.BOOKMARK -> Icons.Rounded.Bookmark
        SuggestionSource.HISTORY -> Icons.Rounded.Public
        SuggestionSource.RECENT_SEARCH -> Icons.Rounded.Schedule
        SuggestionSource.REMOTE_SUGGESTION,
        SuggestionSource.SEARCH_QUERY -> Icons.Rounded.Search
    }

    val glass = LocalLumeeGlassPalette.current
    val containerColor = when {
        isHighlighted && isPrivate -> Color(0xDC33235C)
        isHighlighted -> glass.floatingFill
        isPrivate -> Color(0xBF1F1638)
        else -> glass.cardFill
    }
    val rowBorder = when {
        isHighlighted && isPrivate -> PrivateAccent
        isHighlighted -> MaterialTheme.colorScheme.primary
        isPrivate -> PrivateAccent.copy(alpha = 0.25f)
        else -> glass.glassBorder
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (isHighlighted) 1.2.dp else 0.8.dp,
                color = rowBorder,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (suggestion.source == SuggestionSource.BOOKMARK) {
                    if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                } else {
                    if (isPrivate) Color(0xFFC4B5FD) else MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildHighlightedText(
                        text = suggestion.title,
                        query = query,
                        highlightColor = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isPrivate) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (suggestion.source == SuggestionSource.HISTORY || suggestion.source == SuggestionSource.BOOKMARK) {
                    Text(
                        text = suggestion.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPrivate) Color(0xFFC4B5FD)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onTrailingAction,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isDeleteTrailing) Icons.Rounded.Close else Icons.Rounded.NorthWest,
                    contentDescription = if (isDeleteTrailing) {
                        "Remove recent search ${suggestion.title}"
                    } else {
                        "Insert into address bar"
                    },
                    tint = if (isPrivate) Color(0xFFC4B5FD)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun buildHighlightedText(
    text: String,
    query: String,
    highlightColor: Color
): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val startIdx = text.indexOf(query, ignoreCase = true)
    if (startIdx < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        addStyle(
            style = SpanStyle(
                fontWeight = FontWeight.Bold,
                color = highlightColor
            ),
            start = startIdx,
            end = startIdx + query.length
        )
    }
}
