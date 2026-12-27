package com.lumee.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreInterceptKeyBeforeSoftKeyboard
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.model.AiAssistantProvider
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.SecurityLevel
import com.lumee.browser.ui.theme.PrivateAccent

/**
 * Compact responsive toolbar arranged strictly as:
 * [ AI Assistant Icon ] [ Address / Search Bar ] [ Three-Dot Menu ]
 *
 * Displays centered website URL/domain when a page is open and unfocused,
 * and standard editable alignment when focused/typing.
 */
@Composable
fun LumeeAddressBar(
    activeTab: BrowserTab,
    searchEngine: SearchEngine,
    aiAssistantEnabled: Boolean,
    aiAssistantProvider: AiAssistantProvider,
    compactToolbar: Boolean,
    isEditing: Boolean,
    urlInput: TextFieldValue,
    focusRequester: FocusRequester,
    containerColor: Color,
    contentColor: Color,
    onAiAssistantClick: () -> Unit,
    onBeginEdit: () -> Unit,
    onInputChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    onClearInput: () -> Unit,
    onCancelEdit: () -> Unit,
    onArrowDown: () -> Unit,
    onArrowUp: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSecurityClick: () -> Unit,
    onVisualSearchClick: () -> Unit = {},
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barHeight = if (compactToolbar) 42.dp else 46.dp
    val cornerRadius = barHeight / 2
    val verticalPad = if (compactToolbar) 4.dp else 7.dp
    val horizontalPad = if (compactToolbar) 6.dp else 10.dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Compact AI Assistant Icon OUTSIDE & to the LEFT of the address bar
                if (aiAssistantEnabled) {
                    AiAssistantLauncherButton(
                        provider = aiAssistantProvider,
                        isPrivate = activeTab.isPrivate,
                        compact = compactToolbar,
                        onClick = onAiAssistantClick
                    )
                    Spacer(modifier = Modifier.width(if (compactToolbar) 4.dp else 8.dp))
                }

                // 2. Slim Rounded Address / Search Bar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(
                            if (activeTab.isPrivate) Color(0xFF2D214F)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        )
                        .border(
                            width = if (isEditing) 1.4.dp else 0.5.dp,
                            color = if (isEditing) {
                                if (activeTab.isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                            },
                            shape = RoundedCornerShape(cornerRadius)
                        )
                        .clickable(enabled = !isEditing, onClick = onBeginEdit)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isEditing) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onCancelEdit,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Exit search mode",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            var pendingPreImeBack by remember(isEditing) { mutableStateOf(false) }
                            @OptIn(ExperimentalComposeUiApi::class)
                            @Suppress("DEPRECATION")
                            BasicTextField(
                                value = urlInput,
                                onValueChange = onInputChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = contentColor,
                                    fontSize = 14.5.sp,
                                    textAlign = TextAlign.Start
                                ),
                                cursorBrush = SolidColor(
                                    if (activeTab.isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = { onSubmit() }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .onPreInterceptKeyBeforeSoftKeyboard { event ->
                                        if (event.key == Key.Back) {
                                            when (event.type) {
                                                KeyEventType.KeyDown -> {
                                                    pendingPreImeBack = true
                                                    true
                                                }
                                                KeyEventType.KeyUp -> {
                                                    val shouldCancel = pendingPreImeBack && !event.nativeKeyEvent.isCanceled
                                                    pendingPreImeBack = false
                                                    if (shouldCancel) {
                                                        onCancelEdit()
                                                    }
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown) {
                                            when (event.key) {
                                                Key.DirectionDown -> {
                                                    onArrowDown()
                                                    true
                                                }
                                                Key.DirectionUp -> {
                                                    onArrowUp()
                                                    true
                                                }
                                                Key.Enter -> {
                                                    onSubmit()
                                                    true
                                                }
                                                Key.Escape, Key.Back -> {
                                                    onCancelEdit()
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else false
                                    },
                                decorationBox = { inner ->
                                    if (urlInput.text.isEmpty()) {
                                        Text(
                                            text = "Search ${searchEngine.displayName} or enter URL",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = contentColor.copy(alpha = 0.55f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (urlInput.text.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearInput,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear query",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onVisualSearchClick,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = "Visual Search",
                                    tint = if (activeTab.isPrivate) PrivateAccent
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    } else if (activeTab.isHomePage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBeginEdit,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = contentColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Search ${searchEngine.displayName} or enter URL",
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onVisualSearchClick,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = "Visual Search",
                                    tint = if (activeTab.isPrivate) PrivateAccent
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    } else {
                        // Centered website URL / domain with balanced left Security and right Reload actions
                        Box(modifier = Modifier.fillMaxSize()) {
                            IconButton(
                                onClick = onSecurityClick,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .size(34.dp)
                            ) {
                                val (secIcon, secTint) = when (activeTab.securityLevel) {
                                    SecurityLevel.SECURE_HTTPS -> Icons.Rounded.Lock to Color(0xFF10B981)
                                    SecurityLevel.INSECURE_HTTP -> Icons.Rounded.WarningAmber to Color(0xFFF59E0B)
                                    SecurityLevel.ERROR -> Icons.Rounded.GppBad to MaterialTheme.colorScheme.error
                                    SecurityLevel.LOCAL_OR_ABOUT -> Icons.Rounded.Shield to MaterialTheme.colorScheme.primary
                                    SecurityLevel.HOME -> Icons.Rounded.Search to contentColor.copy(alpha = 0.7f)
                                }
                                Icon(
                                    imageVector = secIcon,
                                    contentDescription = "Connection security",
                                    tint = secTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Text(
                                text = UrlResolver.displayHostOrUrl(activeTab.url).ifBlank { activeTab.url },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = contentColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .fillMaxWidth()
                                    .padding(horizontal = 36.dp)
                            )

                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                    contentDescription = if (activeTab.isLoading) "Stop loading" else "Reload page",
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                // 3. Top-right Three-Dot Menu button
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Open Lumee menu",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = activeTab.isLoading && !activeTab.isHomePage && !isEditing) {
                LinearProgressIndicator(
                    progress = { (activeTab.progress.coerceIn(5, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = if (activeTab.isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
