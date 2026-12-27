package com.lumee.browser.ui.browser

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.browser.VisualSearchUploadSession
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.LumeeAmbientBackground
import com.lumee.browser.ui.theme.PrivateAccent
import com.lumee.browser.data.model.AddressSuggestion
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.SecurityLevel
import com.lumee.browser.data.model.ToolbarPosition
import com.lumee.browser.ui.components.BrowserBottomBar
import com.lumee.browser.ui.components.LumeeAddressBar
import com.lumee.browser.ui.components.LumeeMenuSheet
import com.lumee.browser.ui.components.SearchSuggestionsPanel
import com.lumee.browser.ui.components.VisualSearchGuidanceBanner
import com.lumee.browser.ui.home.HomeScreen
import com.lumee.browser.ui.shortcuts.ShortcutEditorState
import com.lumee.browser.ui.theme.PrivateBarDark
import org.mozilla.geckoview.GeckoSession

@Composable
fun BrowserScreen(
    settings: BrowserSettings,
    tabs: List<BrowserTab>,
    activeTab: BrowserTab,
    isBookmarked: Boolean,
    shortcuts: List<ShortcutEntity>,
    shortcutEditorState: ShortcutEditorState,
    isSearchMode: Boolean,
    addressQuery: String,
    suggestions: List<AddressSuggestion>,
    isLoadingRemoteSuggestions: Boolean,
    isVoiceSearchAvailable: Boolean,
    isMenuOpen: Boolean,
    hasActivePrompt: Boolean,
    isScrollToolbarVisible: Boolean,
    isSearchPickerExpanded: Boolean,
    sessionProvider: (String) -> GeckoSession?,
    currentScrollYProvider: () -> Float = { 0f },
    onCapturePreview: (String, Bitmap) -> Unit,
    onEnsureToolbarVisible: () -> Unit,
    onEnterSearchMode: (initialText: String?) -> Unit,
    onExitSearchMode: () -> Unit,
    onAddressQueryChanged: (String) -> Unit,
    onClearAddressQuery: () -> Unit,
    onDeleteRecentSearch: (String) -> Unit = {},
    onClearAllRecentSearches: () -> Unit = {},
    onSubmitAddress: (String) -> Unit,
    onAiAssistantClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onVisualSearchClick: () -> Unit = {},
    activeVisualSearch: VisualSearchUploadSession? = null,
    onShareVisualSearchImage: () -> Unit = {},
    onDismissVisualSearchBanner: () -> Unit = {},
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReload: () -> Unit,
    onStopLoading: () -> Unit,
    onGoHome: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenNewTab: () -> Unit,
    onOpenPrivateTab: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onChangeZoom: (Int) -> Unit,
    onShareUrl: (String, String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onOpenTabs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFrequentlyVisited: () -> Unit,
    onOpenRecentlyVisited: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onToggleMenuSearchPicker: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onOpenAddShortcut: () -> Unit,
    onOpenEditShortcut: (ShortcutEntity) -> Unit,
    onRequestDeleteShortcut: (ShortcutEntity) -> Unit,
    onSaveNewShortcut: (String, String) -> Unit,
    onSaveEditedShortcut: (Long, String, String) -> Unit,
    onConfirmDeleteShortcut: () -> Unit,
    onDismissShortcutDialogs: () -> Unit,
    onMoveShortcut: (Int, Int) -> Unit,
    onLocalOverlayVisibilityChanged: (Boolean) -> Unit = {},
    frequentHistory: List<HistoryEntity> = emptyList(),
    recentHistory: List<HistoryEntity> = emptyList()
) {
    var urlSelection by remember { mutableStateOf(TextRange(0)) }
    val urlTextFieldValue = remember(addressQuery, urlSelection) {
        val safeStart = urlSelection.start.coerceIn(0, addressQuery.length)
        val safeEnd = urlSelection.end.coerceIn(0, addressQuery.length)
        TextFieldValue(addressQuery, TextRange(safeStart, safeEnd))
    }

    var highlightedSuggestionIndex by remember(suggestions) { mutableIntStateOf(-1) }
    var showSecuritySheet by remember { mutableStateOf(false) }
    var isSuggestionDialogOpen by remember { mutableStateOf(false) }

    var pullFraction by remember { mutableFloatStateOf(0f) }
    var isPulling by remember { mutableStateOf(false) }
    var isPullRefreshing by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val rootView = LocalView.current

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    val hasLocalOverlay = showSecuritySheet || isSuggestionDialogOpen
    LaunchedEffect(hasLocalOverlay) {
        onLocalOverlayVisibilityChanged(hasLocalOverlay)
    }
    DisposableEffect(Unit) {
        onDispose { onLocalOverlayVisibilityChanged(false) }
    }

    // Stop active Pull-to-Refresh spinner once page finishes loading, errors out, or tab changes
    LaunchedEffect(activeTab.id, activeTab.isHomePage) {
        isPullRefreshing = false
        pullFraction = 0f
        isPulling = false
    }
    LaunchedEffect(isPullRefreshing, activeTab.isLoading, activeTab.errorDescription) {
        if (isPullRefreshing) {
            if (!activeTab.isLoading) {
                kotlinx.coroutines.delay(900L)
                if (!activeTab.isLoading) {
                    isPullRefreshing = false
                }
            }
        }
    }

    // Smart Auto-Hide rules for Top & Bottom toolbars (always visible on Home Screen)
    val uiOverlayActive = isMenuOpen || hasActivePrompt || showSecuritySheet || isImeVisible
    val shouldShowTopToolbar = !settings.autoHideTopToolbar ||
        activeTab.isHomePage ||
        isSearchMode ||
        uiOverlayActive ||
        isPullRefreshing ||
        settings.toolbarPosition != ToolbarPosition.TOP ||
        isScrollToolbarVisible

    val shouldShowBottomToolbar = !settings.autoHideBottomToolbar ||
        activeTab.isHomePage ||
        uiOverlayActive ||
        isPullRefreshing ||
        isScrollToolbarVisible

    LaunchedEffect(isImeVisible, isMenuOpen, hasActivePrompt, showSecuritySheet) {
        if (isImeVisible || isMenuOpen || hasActivePrompt || showSecuritySheet) {
            onEnsureToolbarVisible()
        }
    }

    fun startSearch(initialText: String? = null) {
        val seed = initialText ?: if (activeTab.isHomePage) "" else activeTab.url
        urlSelection = TextRange(0, seed.length)
        onEnterSearchMode(seed)
    }

    fun dismissSearchAndKeyboard() {
        hideSoftInputAndClearFocus(rootView, focusManager, keyboardController)
        onExitSearchMode()
    }

    fun submitAndDismiss(text: String) {
        hideSoftInputAndClearFocus(rootView, focusManager, keyboardController)
        onSubmitAddress(text)
    }

    LaunchedEffect(isSearchMode) {
        if (isSearchMode) {
            focusRequester.requestFocus()
            keyboardController?.show()
        } else {
            isSuggestionDialogOpen = false
            highlightedSuggestionIndex = -1
        }
    }

    val glass = LocalLumeeGlassPalette.current
    val barContainerColor = if (activeTab.isPrivate) {
        glass.privateOverlayTint
    } else {
        glass.barFill
    }
    val barContentColor = if (activeTab.isPrivate) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val addressBar: @Composable () -> Unit = {
        LumeeAddressBar(
            activeTab = activeTab,
            searchEngine = settings.selectedSearchEngine,
            aiAssistantEnabled = settings.aiAssistantEnabled,
            aiAssistantProvider = settings.aiAssistantProvider,
            compactToolbar = settings.compactToolbar,
            isEditing = isSearchMode,
            urlInput = urlTextFieldValue,
            focusRequester = focusRequester,
            containerColor = barContainerColor,
            contentColor = barContentColor,
            onAiAssistantClick = {
                hideSoftInputAndClearFocus(rootView, focusManager, keyboardController)
                onAiAssistantClick()
            },
            onBeginEdit = { startSearch() },
            onInputChange = { next ->
                urlSelection = next.selection
                onAddressQueryChanged(next.text)
            },
            onSubmit = {
                val chosen = suggestions.getOrNull(highlightedSuggestionIndex)
                if (chosen != null) {
                    submitAndDismiss(chosen.navigationInput)
                } else {
                    submitAndDismiss(addressQuery)
                }
            },
            onClearInput = {
                urlSelection = TextRange(0)
                onClearAddressQuery()
            },
            onCancelEdit = { dismissSearchAndKeyboard() },
            onArrowDown = {
                if (suggestions.isNotEmpty()) {
                    highlightedSuggestionIndex = (highlightedSuggestionIndex + 1).coerceAtMost(suggestions.lastIndex)
                }
            },
            onArrowUp = {
                if (suggestions.isNotEmpty()) {
                    highlightedSuggestionIndex = (highlightedSuggestionIndex - 1).coerceAtLeast(-1)
                }
            },
            onReloadOrStop = {
                if (activeTab.isLoading) onStopLoading() else onReload()
            },
            onSecurityClick = { showSecuritySheet = true },
            onVisualSearchClick = {
                hideSoftInputAndClearFocus(rootView, focusManager, keyboardController)
                onVisualSearchClick()
            },
            onOpenMenu = {
                hideSoftInputAndClearFocus(rootView, focusManager, keyboardController)
                onOpenMenu()
            }
        )
    }

    val animatorsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val topEnter = if (animatorsEnabled) {
        expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)) +
            slideInVertically(animationSpec = tween(220)) { -it / 2 } +
            fadeIn(animationSpec = tween(180))
    } else EnterTransition.None

    val topExit = if (animatorsEnabled) {
        shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(220)) +
            slideOutVertically(animationSpec = tween(220)) { -it / 2 } +
            fadeOut(animationSpec = tween(160))
    } else ExitTransition.None

    val bottomEnter = if (animatorsEnabled) {
        expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(220)) +
            slideInVertically(animationSpec = tween(220)) { it / 2 } +
            fadeIn(animationSpec = tween(180))
    } else EnterTransition.None

    val bottomExit = if (animatorsEnabled) {
        shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(220)) +
            slideOutVertically(animationSpec = tween(220)) { it / 2 } +
            fadeOut(animationSpec = tween(160))
    } else ExitTransition.None

    val contentContainer: @Composable (@Composable () -> Unit) -> Unit = { inner ->
        if (activeTab.isHomePage || isSearchMode) {
            LumeeAmbientBackground(
                isPrivate = activeTab.isPrivate,
                modifier = Modifier.fillMaxSize()
            ) {
                inner()
            }
        } else {
            // Keep opaque neutral surface strictly behind GeckoView so webpage rendering is untouched.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                inner()
            }
        }
    }

    contentContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .let { mod -> if (activeTab.isFullScreen) mod else mod.safeDrawingPadding() }
        ) {
            if (!activeTab.isFullScreen && (isSearchMode || activeTab.isHomePage || settings.toolbarPosition == ToolbarPosition.TOP)) {
                AnimatedVisibility(
                    visible = shouldShowTopToolbar,
                    enter = topEnter,
                    exit = topExit
                ) {
                    addressBar()
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isSearchMode) {
                    SearchSuggestionsPanel(
                        query = addressQuery,
                        searchEngine = settings.selectedSearchEngine,
                        suggestions = suggestions,
                        isLoadingRemote = isLoadingRemoteSuggestions,
                        highlightedIndex = highlightedSuggestionIndex,
                        isPrivate = activeTab.isPrivate,
                        onSelectSuggestion = { suggestion ->
                            submitAndDismiss(suggestion.navigationInput)
                        },
                        onFillQuery = { text ->
                            urlSelection = TextRange(text.length)
                            onAddressQueryChanged(text)
                        },
                        onDeleteRecentSearch = onDeleteRecentSearch,
                        onClearAllRecentSearches = onClearAllRecentSearches,
                        onConfirmDialogVisibilityChanged = { isSuggestionDialogOpen = it },
                        onSubmitQuery = { query -> submitAndDismiss(query) }
                    )
                } else if (activeTab.isHomePage) {
                    HomeScreen(
                        isPrivate = activeTab.isPrivate,
                        searchEngine = settings.selectedSearchEngine,
                        shortcuts = shortcuts,
                        editorState = shortcutEditorState,
                        isVoiceSearchAvailable = isVoiceSearchAvailable,
                        onFocusSearchBar = { startSearch("") },
                        onVoiceSearchClick = onVoiceSearchClick,
                        onVisualSearchClick = onVisualSearchClick,
                        onOpenUrl = onOpenUrl,
                        onOpenAddShortcut = onOpenAddShortcut,
                        onOpenEditShortcut = onOpenEditShortcut,
                        onRequestDeleteShortcut = onRequestDeleteShortcut,
                        onSaveNewShortcut = onSaveNewShortcut,
                        onSaveEditedShortcut = onSaveEditedShortcut,
                        onConfirmDeleteShortcut = onConfirmDeleteShortcut,
                        onDismissShortcutDialogs = onDismissShortcutDialogs,
                        onMoveShortcut = onMoveShortcut,
                        aiAssistantEnabled = settings.aiAssistantEnabled,
                        aiAssistantProvider = settings.aiAssistantProvider,
                        onAiAssistantClick = onAiAssistantClick,
                        frequentHistory = frequentHistory,
                        recentHistory = recentHistory
                    )
                } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (activeVisualSearch != null && activeVisualSearch.tabId == activeTab.id) {
                        VisualSearchGuidanceBanner(
                            session = activeVisualSearch,
                            onShareToExternalApp = onShareVisualSearchImage,
                            onDismiss = onDismissVisualSearchBanner
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        GeckoViewHost(
                            tabId = activeTab.id,
                            isLoading = activeTab.isLoading || isPullRefreshing,
                            pullToRefreshEnabled = settings.pullToRefreshEnabled,
                            isBlockedByUiOrIme = isSearchMode || isMenuOpen || hasActivePrompt || showSecuritySheet || isImeVisible,
                            scrollYProvider = currentScrollYProvider,
                            sessionProvider = sessionProvider,
                            onCapturePreview = onCapturePreview,
                            onPullProgressChanged = { fraction, pulling ->
                                pullFraction = fraction
                                isPulling = pulling
                            },
                            onPullToRefresh = {
                                if (!activeTab.isLoading && !isPullRefreshing) {
                                    isPullRefreshing = true
                                    onReload()
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (activeTab.errorDescription != null) {
                            PageErrorOverlay(
                                url = activeTab.errorUrl ?: activeTab.url,
                                description = activeTab.errorDescription,
                                onRetry = onReload,
                                onGoHome = onGoHome
                            )
                        }

                        // Pull-to-Refresh visual indicator pill at top edge of webpage
                        if (isPulling || isPullRefreshing) {
                            val yOffset = if (isPullRefreshing) {
                                18.dp
                            } else {
                                (8f + pullFraction.coerceIn(0f, 1.25f) * 34f).dp
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = yOffset)
                                    .size(40.dp)
                                    .graphicsLayer {
                                        val s = if (isPullRefreshing) 1f else (0.72f + pullFraction.coerceIn(0f, 1f) * 0.28f)
                                        scaleX = s
                                        scaleY = s
                                        alpha = if (isPullRefreshing) 1f else pullFraction.coerceIn(0.25f, 1f)
                                    }
                                    .semantics {
                                        contentDescription = if (isPullRefreshing) "Refreshing page" else "Pull to refresh"
                                    },
                                shape = CircleShape,
                                shadowElevation = 6.dp,
                                color = if (activeTab.isPrivate) PrivateBarDark else MaterialTheme.colorScheme.surface
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    val indicatorTint = when {
                                        activeTab.isPrivate -> PrivateAccent
                                        isPullRefreshing || pullFraction >= 1f -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.secondary
                                    }
                                    if (isPullRefreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.6.dp,
                                            color = indicatorTint
                                        )
                                    } else if (pullFraction >= 1f) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Release to refresh",
                                            tint = indicatorTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            progress = { pullFraction.coerceIn(0.05f, 1f) },
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.6.dp,
                                            color = indicatorTint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom navigation bar shown cleanly on BOTH Home Screen and active web pages
        if (!activeTab.isFullScreen && !isSearchMode) {
            AnimatedVisibility(
                visible = shouldShowBottomToolbar,
                enter = bottomEnter,
                exit = bottomExit
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (settings.toolbarPosition == ToolbarPosition.BOTTOM && !activeTab.isHomePage) {
                        addressBar()
                    }
                    BrowserBottomBar(
                        canGoBack = !activeTab.isHomePage && activeTab.canGoBack,
                        canGoForward = activeTab.canGoForward,
                        tabCount = tabs.count { it.isPrivate == activeTab.isPrivate },
                        isPrivate = activeTab.isPrivate,
                        compact = settings.compactToolbar,
                        onBack = onGoBack,
                        onForward = onGoForward,
                        onHome = onGoHome,
                        onOpenTabs = onOpenTabs
                    )
                }
            }
        }
    }
    }

    if (isMenuOpen) {
        LumeeMenuSheet(
            activeTab = activeTab,
            currentEngine = settings.selectedSearchEngine,
            isBookmarked = isBookmarked,
            pageZoomPercent = settings.pageZoomPercent,
            isSearchPickerExpanded = isSearchPickerExpanded,
            onDismiss = onDismissMenu,
            onNewTab = onOpenNewTab,
            onOpenBookmarks = onOpenBookmarks,
            onOpenHistory = onOpenHistory,
            onOpenDownloads = onOpenDownloads,
            onOpenSettings = onOpenSettings,
            onNewPrivateTab = onOpenPrivateTab,
            onToggleSearchPicker = onToggleMenuSearchPicker,
            onSelectSearchEngine = onSelectSearchEngine,
            onOpenFrequentlyVisited = onOpenFrequentlyVisited,
            onOpenRecentlyVisited = onOpenRecentlyVisited,
            onGoForward = onGoForward,
            onReload = onReload,
            onToggleBookmark = onToggleBookmark,
            onSharePage = { onShareUrl(activeTab.title, activeTab.url) },
            onCopyUrl = { onCopyUrl(activeTab.url) },
            onToggleDesktopMode = onToggleDesktopMode,
            onChangeZoom = onChangeZoom
        )
    }

    if (showSecuritySheet) {
        SecurityInfoBottomSheet(
            tab = activeTab,
            trackingProtectionLabel = settings.trackingProtectionLevel.label,
            onDismiss = { showSecuritySheet = false }
        )
    }
}

@Composable
private fun PageErrorOverlay(
    url: String,
    description: String,
    onRetry: () -> Unit,
    onGoHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.GppBad,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Page could not be loaded",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = url,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onGoHome) {
                        Text("Lumee Home")
                    }
                    Button(onClick = onRetry) {
                        Text("Try again")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecurityInfoBottomSheet(
    tab: BrowserTab,
    trackingProtectionLabel: String,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val isHttps = tab.securityLevel == SecurityLevel.SECURE_HTTPS
                Icon(
                    imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = if (isHttps) Color(0xFF10B981) else Color(0xFFF59E0B)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isHttps) "Connection is secure" else "Connection is not encrypted",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = tab.securityHost.ifBlank { tab.url },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (tab.securityIssuer.isNotBlank()) {
                Text(
                    text = "Verified by ${tab.securityIssuer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Enhanced Tracking Protection: $trackingProtectionLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Blocks known trackers via GeckoView privacy lists (not a full ad blocker).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

internal fun hideSoftInputOnly(
    view: View,
    keyboardController: SoftwareKeyboardController?
) {
    keyboardController?.hide()
    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
}

internal fun hideSoftInputAndClearFocus(
    view: View,
    focusManager: FocusManager,
    keyboardController: SoftwareKeyboardController?
) {
    focusManager.clearFocus(force = true)
    hideSoftInputOnly(view, keyboardController)
}
