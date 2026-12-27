package com.lumee.browser

import android.animation.ValueAnimator
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumee.browser.browser.ActivePromptRequest
import com.lumee.browser.browser.BackNavigationAction
import com.lumee.browser.browser.BackNavigationCoordinator
import com.lumee.browser.browser.BackNavigationState
import com.lumee.browser.browser.VisualSearchResolver
import com.lumee.browser.browser.VisualSearchSelection
import com.lumee.browser.browser.VisualSearchTempCapture
import com.lumee.browser.browser.VisualSearchTempStorage
import com.lumee.browser.data.model.AccentColorPreset
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.ui.BrowserViewModel
import com.lumee.browser.ui.bookmarks.BookmarksScreen
import com.lumee.browser.ui.browser.ActivePromptHost
import com.lumee.browser.ui.browser.BrowserScreen
import com.lumee.browser.ui.browser.LinkContextMenuSheet
import com.lumee.browser.ui.browser.hideSoftInputAndClearFocus
import com.lumee.browser.ui.browser.hideSoftInputOnly
import com.lumee.browser.ui.components.VisualSearchFileAttachDialog
import com.lumee.browser.ui.components.VisualSearchPreviewDialog
import com.lumee.browser.ui.components.VisualSearchSourceSheet
import kotlinx.coroutines.launch
import com.lumee.browser.ui.downloads.DownloadsScreen
import com.lumee.browser.ui.history.FrequentlyVisitedScreen
import com.lumee.browser.ui.history.HistoryScreen
import com.lumee.browser.ui.history.RecentlyVisitedScreen
import com.lumee.browser.ui.menu.MenuViewModel
import com.lumee.browser.ui.onboarding.OnboardingScreen
import com.lumee.browser.ui.settings.SettingsScreen
import com.lumee.browser.ui.settings.SettingsViewModel
import com.lumee.browser.ui.shortcuts.ShortcutViewModel
import com.lumee.browser.ui.tabs.TabSwitcherScreen
import com.lumee.browser.ui.theme.LumeeTheme
import dagger.hilt.android.AndroidEntryPoint

enum class LumeeRoute {
    BROWSER,
    TABS,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    FREQUENTLY_VISITED,
    RECENTLY_VISITED,
    SETTINGS
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val browserViewModel: BrowserViewModel by viewModels()
    private val shortcutViewModel: ShortcutViewModel by viewModels()
    private val menuViewModel: MenuViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { browserViewModel.settings.value == null }

        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val settingsState by browserViewModel.settings.collectAsStateWithLifecycle()
            val activeTab by browserViewModel.activeTab.collectAsStateWithLifecycle()
            val settings = settingsState

            LumeeTheme(
                themeMode = settings?.themeMode ?: ThemeMode.SYSTEM,
                accentColorPreset = settings?.accentColorPreset ?: AccentColorPreset.SOFT_BLUE,
                isPrivateSession = activeTab?.isPrivate == true
            ) {
                if (settings == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (!settings.onboardingCompleted) {
                    OnboardingScreen(
                        initialSelection = settings.selectedSearchEngine,
                        onContinue = { chosen ->
                            browserViewModel.completeOnboarding(chosen)
                        }
                    )
                } else {
                    LumeeRootHost(
                        settings = settings,
                        browserViewModel = browserViewModel,
                        shortcutViewModel = shortcutViewModel,
                        menuViewModel = menuViewModel,
                        settingsViewModel = settingsViewModel,
                        onCopyText = ::copyToClipboard,
                        onSharePage = ::shareUrl,
                        onLaunchExternalUri = ::launchExternalUriSafely,
                        onTryLaunchVerifiedAppLink = ::tryLaunchVerifiedAppLink,
                        onLaunchIntent = ::launchIntentSafely
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val dataString = intent.dataString
                if (!dataString.isNullOrBlank()) {
                    browserViewModel.handleIncomingExternalUrl(dataString)
                }
            }
            Intent.ACTION_WEB_SEARCH -> {
                val query = intent.getStringExtra("query") ?: intent.getStringExtra("user_query")
                if (!query.isNullOrBlank()) {
                    browserViewModel.submitAddressInput(query)
                }
            }
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("URL", text))
        browserViewModel.showMessage("Copied to clipboard")
    }

    private fun shareUrl(title: String, url: String) {
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, url)
        }
        startActivity(Intent.createChooser(share, "Share link"))
    }

    /**
     * Launches an installed non-browser app via verified Android App Links on API 30+
     * without hardcoding unverified package names; returns false to fall back into Lumee.
     */
    private fun tryLaunchVerifiedAppLink(url: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
            }
            startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun launchExternalUriSafely(uriString: String) {
        runCatching {
            val intent = if (uriString.startsWith("intent:", ignoreCase = true)) {
                Intent.parseUri(uriString, Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                }
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        }.onFailure {
            Toast.makeText(this, "No compatible app found to open link", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchIntentSafely(intent: Intent?, fallbackMessage: String) {
        if (intent == null) {
            browserViewModel.showMessage(fallbackMessage)
            return
        }
        runCatching { startActivity(intent) }
            .onFailure { browserViewModel.showMessage(fallbackMessage) }
    }
}

@Composable
private fun LumeeRootHost(
    settings: BrowserSettings,
    browserViewModel: BrowserViewModel,
    shortcutViewModel: ShortcutViewModel,
    menuViewModel: MenuViewModel,
    settingsViewModel: SettingsViewModel,
    onCopyText: (String) -> Unit,
    onSharePage: (String, String) -> Unit,
    onLaunchExternalUri: (String) -> Unit,
    onTryLaunchVerifiedAppLink: (String) -> Boolean,
    onLaunchIntent: (Intent?, String) -> Unit
) {
    val tabs by browserViewModel.tabs.collectAsStateWithLifecycle()
    val activeTab by browserViewModel.activeTab.collectAsStateWithLifecycle()
    val isBookmarked by browserViewModel.isCurrentPageBookmarked.collectAsStateWithLifecycle()
    val frequentHistory by browserViewModel.frequentHistory.collectAsStateWithLifecycle()
    val recentHistory by browserViewModel.recentHistory.collectAsStateWithLifecycle()
    val allHistory by browserViewModel.allHistory.collectAsStateWithLifecycle()
    val allBookmarks by browserViewModel.allBookmarks.collectAsStateWithLifecycle()
    val bookmarkFolders by browserViewModel.bookmarkFolders.collectAsStateWithLifecycle()
    val downloads by browserViewModel.downloads.collectAsStateWithLifecycle()
    val downloadSpeeds by browserViewModel.downloadSpeeds.collectAsStateWithLifecycle()
    val activeVisualSearch by browserViewModel.visualSearchUpload.collectAsStateWithLifecycle()

    val isSearchMode by browserViewModel.isSearchMode.collectAsStateWithLifecycle()
    val addressQuery by browserViewModel.addressQuery.collectAsStateWithLifecycle()
    val suggestions by browserViewModel.suggestions.collectAsStateWithLifecycle()
    val isLoadingRemoteSuggestions by browserViewModel.isLoadingRemoteSuggestions.collectAsStateWithLifecycle()

    val activePrompt by browserViewModel.activePrompt.collectAsStateWithLifecycle()
    val contextMenu by browserViewModel.contextMenu.collectAsStateWithLifecycle()
    val isScrollToolbarVisible by browserViewModel.isScrollToolbarVisible.collectAsStateWithLifecycle()
    val documentScrollY by browserViewModel.documentScrollY.collectAsStateWithLifecycle()
    val uiMessage by browserViewModel.uiMessages.collectAsStateWithLifecycle()

    val shortcuts by shortcutViewModel.shortcuts.collectAsStateWithLifecycle()
    val shortcutEditorState by shortcutViewModel.editorState.collectAsStateWithLifecycle()

    val isMenuOpen by menuViewModel.isMenuOpen.collectAsStateWithLifecycle()
    val isSearchPickerExpanded by menuViewModel.isSearchEnginePickerOpen.collectAsStateWithLifecycle()

    val sitePermissions by settingsViewModel.sitePermissions.collectAsStateWithLifecycle()
    val settingsSearchQuery by settingsViewModel.searchQuery.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf(LumeeRoute.BROWSER) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val rootView = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var showVisualSearchSheet by remember { mutableStateOf(false) }
    var pendingTempCapture by remember { mutableStateOf<VisualSearchTempCapture?>(null) }
    var pendingVisualSelection by remember { mutableStateOf<VisualSearchSelection?>(null) }
    var pendingVisualFilePrompt by remember { mutableStateOf<ActivePromptRequest.FileUpload?>(null) }
    var hasBrowserLocalOverlay by remember { mutableStateOf(false) }
    var lastHomeBackConfirmAtMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(uiMessage) {
        val msg = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        browserViewModel.consumeUiMessage()
    }

    LaunchedEffect(Unit) {
        browserViewModel.externalLaunchEvents.collect { uri ->
            onLaunchExternalUri(uri)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                browserViewModel.submitAddressInput(spoken)
                currentRoute = LumeeRoute.BROWSER
            }
        }
    }

    var pendingFilePrompt by remember { mutableStateOf<ActivePromptRequest.FileUpload?>(null) }
    val singleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val prompt = pendingFilePrompt
        pendingFilePrompt = null
        if (prompt != null) {
            if (uri != null) {
                prompt.result.complete(prompt.prompt.confirm(context, uri))
            } else {
                prompt.result.complete(prompt.prompt.dismiss())
            }
        }
    }
    val multiFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        val prompt = pendingFilePrompt
        pendingFilePrompt = null
        if (prompt != null) {
            if (uris.isNotEmpty()) {
                prompt.result.complete(prompt.prompt.confirm(context, uris.toTypedArray()))
            } else {
                prompt.result.complete(prompt.prompt.dismiss())
            }
        }
    }

    var pendingRuntimePermission by remember {
        mutableStateOf<ActivePromptRequest.AndroidRuntimePermission?>(null)
    }
    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grantMap ->
        val req = pendingRuntimePermission
        pendingRuntimePermission = null
        if (req != null) {
            val allGranted = grantMap.values.all { it }
            if (allGranted) req.callback.grant() else req.callback.reject()
        }
    }

    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(downloads.size) {
        if (!askedNotificationPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            downloads.any {
                it.status == "downloading" || it.status == "queued"
            } &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capture = pendingTempCapture
        pendingTempCapture = null
        if (capture != null) {
            if (success) {
                scope.launch {
                    val bmp = VisualSearchTempStorage.decodePreviewBitmap(context, capture.contentUri)
                    pendingVisualSelection?.let { VisualSearchTempStorage.deleteTempFile(it.tempFilePath) }
                    pendingVisualSelection = VisualSearchSelection(
                        imageUri = capture.contentUri,
                        tempFilePath = capture.file.absolutePath,
                        fromCamera = true,
                        previewBitmap = bmp
                    )
                }
            } else {
                VisualSearchTempStorage.deleteTempFile(capture.file.absolutePath)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching { VisualSearchTempStorage.createTempCapture(context) }
                .onSuccess { capture ->
                    pendingTempCapture = capture
                    takePictureLauncher.launch(capture.contentUri)
                }
                .onFailure {
                    browserViewModel.showMessage("Unable to prepare temporary camera capture")
                }
        } else {
            browserViewModel.showMessage("Camera permission is needed to take a photo")
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = VisualSearchTempStorage.decodePreviewBitmap(context, uri)
                pendingVisualSelection?.let { VisualSearchTempStorage.deleteTempFile(it.tempFilePath) }
                pendingVisualSelection = VisualSearchSelection(
                    imageUri = uri,
                    tempFilePath = null,
                    fromCamera = false,
                    previewBitmap = bmp
                )
            }
        }
    }

    fun startCameraCaptureFlow() {
        showVisualSearchSheet = false
        if (!VisualSearchTempStorage.isCameraCaptureAvailable(context)) {
            browserViewModel.showMessage("No camera app found on this device. Try Choose from Gallery.")
            return
        }
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            runCatching { VisualSearchTempStorage.createTempCapture(context) }
                .onSuccess { capture ->
                    pendingTempCapture = capture
                    takePictureLauncher.launch(capture.contentUri)
                }
                .onFailure {
                    browserViewModel.showMessage("Unable to start camera capture")
                }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun startGalleryPickerFlow() {
        showVisualSearchSheet = false
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(activePrompt) {
        when (val req = activePrompt) {
            is ActivePromptRequest.FileUpload -> {
                browserViewModel.dismissPrompt()
                val upload = activeVisualSearch
                val isImageUpload = req.mimeTypes.isEmpty() ||
                    req.mimeTypes.any { it.contains("image", ignoreCase = true) || it == "*/*" }
                if (upload != null && tabMatchesActive(activeTab?.id, upload.tabId) && isImageUpload) {
                    pendingVisualFilePrompt = req
                } else {
                    pendingFilePrompt = req
                    val mimeArray = req.mimeTypes
                        .filter { it.isNotBlank() }
                        .ifEmpty { listOf("*/*") }
                        .toTypedArray()
                    if (req.allowMultiple) {
                        multiFileLauncher.launch(mimeArray)
                    } else {
                        singleFileLauncher.launch(mimeArray)
                    }
                }
            }

            is ActivePromptRequest.AndroidRuntimePermission -> {
                pendingRuntimePermission = req
                browserViewModel.dismissPrompt()
                runtimePermissionLauncher.launch(req.permissions)
            }

            else -> Unit
        }
    }

    val shortcutDialogOpen = shortcutEditorState.isAddOpen ||
        shortcutEditorState.editingShortcut != null ||
        shortcutEditorState.deletingShortcut != null
    val hasActiveDialogOrSheet = isMenuOpen ||
        activePrompt != null ||
        contextMenu != null ||
        showVisualSearchSheet ||
        pendingVisualSelection != null ||
        pendingVisualFilePrompt != null ||
        shortcutDialogOpen ||
        hasBrowserLocalOverlay

    val backAction = BackNavigationCoordinator.resolve(
        BackNavigationState(
            hasActiveDialogOrSheet = hasActiveDialogOrSheet,
            isKeyboardVisible = isImeVisible,
            isAddressBarEditing = isSearchMode,
            isCurrentRouteBrowser = currentRoute == LumeeRoute.BROWSER,
            isFullScreen = activeTab?.isFullScreen == true,
            isHomePage = activeTab?.isHomePage != false,
            canGoBackInWebViewHistory = activeTab?.canGoBack == true
        )
    )

    BackHandler(enabled = true) {
        when (backAction) {
            BackNavigationAction.CLOSE_DIALOG_OR_SHEET -> {
                when {
                    pendingVisualFilePrompt != null -> {
                        val prompt = pendingVisualFilePrompt
                        pendingVisualFilePrompt = null
                        prompt?.result?.complete(prompt.prompt.dismiss())
                    }
                    pendingVisualSelection != null -> {
                        VisualSearchTempStorage.deleteTempFile(pendingVisualSelection?.tempFilePath)
                        pendingVisualSelection = null
                    }
                    showVisualSearchSheet -> showVisualSearchSheet = false
                    isMenuOpen -> menuViewModel.closeMenu()
                    contextMenu != null -> browserViewModel.dismissContextMenu()
                    activePrompt != null -> browserViewModel.dismissPrompt()
                    shortcutDialogOpen -> shortcutViewModel.dismissDialogs()
                    else -> Unit
                }
            }
            BackNavigationAction.HIDE_KEYBOARD_ONLY -> {
                // First Back while IME is visible closes ONLY the keyboard,
                // keeping address editing, typed query, suggestions, and webpage intact.
                hideSoftInputOnly(rootView, keyboardController)
            }
            BackNavigationAction.EXIT_ADDRESS_EDIT_ONLY -> {
                // Second Back (or First Back with keyboard already hidden) exits editing,
                // clears focus, closes suggestions, restores toolbar, and stays on current page.
                hideSoftInputAndClearFocus(rootView, focusManager, keyboardController)
                browserViewModel.exitSearchMode()
            }
            BackNavigationAction.EXIT_SUBSCREEN_TO_BROWSER -> {
                hideSoftInputAndClearFocus(rootView, focusManager, keyboardController)
                currentRoute = LumeeRoute.BROWSER
            }
            BackNavigationAction.EXIT_FULLSCREEN,
            BackNavigationAction.NAVIGATE_WEB_BACK -> {
                browserViewModel.handleAndroidBackPressed()
            }
            BackNavigationAction.REMAIN_ON_CURRENT_PAGE -> {
                // GeckoView has no previous entry: remain on the current webpage
                // without forcing Lumee Home, closing the tab, or exiting the app.
            }
            BackNavigationAction.CONTROLLED_HOME_BACK -> {
                val now = SystemClock.uptimeMillis()
                if (BackNavigationCoordinator.shouldMoveTaskToBackOnHome(lastHomeBackConfirmAtMs, now)) {
                    lastHomeBackConfirmAtMs = 0L
                    (context as? Activity)?.moveTaskToBack(false)
                } else {
                    lastHomeBackConfirmAtMs = now
                    browserViewModel.showMessage("Press Back again to leave Lumee")
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        val tab = activeTab
        val routeAnimationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                if (routeAnimationsEnabled) {
                    fadeIn(animationSpec = tween(170)) togetherWith fadeOut(animationSpec = tween(130))
                } else {
                    ContentTransform(
                        targetContentEnter = androidx.compose.animation.EnterTransition.None,
                        initialContentExit = androidx.compose.animation.ExitTransition.None
                    )
                }
            },
            label = "LumeeRouteTransition"
        ) { activeRoute ->
        when (activeRoute) {
            LumeeRoute.BROWSER -> {
                if (tab != null) {
                    BrowserScreen(
                        settings = settings,
                        tabs = tabs,
                        activeTab = tab,
                        isBookmarked = isBookmarked,
                        shortcuts = shortcuts,
                        shortcutEditorState = shortcutEditorState,
                        isSearchMode = isSearchMode,
                        addressQuery = addressQuery,
                        suggestions = suggestions,
                        isLoadingRemoteSuggestions = isLoadingRemoteSuggestions,
                        isVoiceSearchAvailable = browserViewModel.isVoiceSearchAvailable,
                        isMenuOpen = isMenuOpen,
                        hasActivePrompt = hasActiveDialogOrSheet,
                        isScrollToolbarVisible = isScrollToolbarVisible,
                        isSearchPickerExpanded = isSearchPickerExpanded,
                        sessionProvider = browserViewModel::getOrCreateSession,
                        currentScrollYProvider = { documentScrollY },
                        onCapturePreview = browserViewModel::updateTabThumbnail,
                        onEnsureToolbarVisible = browserViewModel::ensureToolbarVisible,
                        onEnterSearchMode = browserViewModel::enterSearchMode,
                        onExitSearchMode = browserViewModel::exitSearchMode,
                        onAddressQueryChanged = browserViewModel::onAddressQueryChanged,
                        onClearAddressQuery = browserViewModel::clearAddressQuery,
                        onDeleteRecentSearch = browserViewModel::deleteRecentSearch,
                        onClearAllRecentSearches = browserViewModel::clearAllRecentSearches,
                        onSubmitAddress = { input -> browserViewModel.submitAddressInput(input) },
                        onAiAssistantClick = {
                            browserViewModel.launchAiAssistant(onTryLaunchVerifiedAppLink)
                        },
                        onVoiceSearchClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Search with ${settings.selectedSearchEngine.displayName}")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                                .onFailure { browserViewModel.showMessage("Voice search unavailable on this device") }
                        },
                        onVisualSearchClick = { showVisualSearchSheet = true },
                        activeVisualSearch = activeVisualSearch,
                        onShareVisualSearchImage = {
                            activeVisualSearch?.let { session ->
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/*"
                                    putExtra(Intent.EXTRA_STREAM, session.imageUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                onLaunchIntent(
                                    Intent.createChooser(share, "Share image for visual search"),
                                    "No compatible visual search app found"
                                )
                            }
                        },
                        onDismissVisualSearchBanner = browserViewModel::clearVisualSearchUpload,
                        onGoBack = browserViewModel::goBack,
                        onGoForward = browserViewModel::goForward,
                        onReload = browserViewModel::reload,
                        onStopLoading = browserViewModel::stopLoading,
                        onGoHome = browserViewModel::goHome,
                        onOpenUrl = browserViewModel::openUrlInActiveTab,
                        onOpenNewTab = { browserViewModel.openNewTab(isPrivate = false) },
                        onOpenPrivateTab = { browserViewModel.openNewTab(isPrivate = true) },
                        onToggleBookmark = browserViewModel::toggleBookmarkCurrentPage,
                        onToggleDesktopMode = browserViewModel::toggleDesktopMode,
                        onChangeZoom = browserViewModel::setPageZoomPercent,
                        onShareUrl = onSharePage,
                        onCopyUrl = onCopyText,
                        onOpenTabs = { currentRoute = LumeeRoute.TABS },
                        onOpenBookmarks = { currentRoute = LumeeRoute.BOOKMARKS },
                        onOpenHistory = { currentRoute = LumeeRoute.HISTORY },
                        onOpenDownloads = { currentRoute = LumeeRoute.DOWNLOADS },
                        onOpenSettings = { currentRoute = LumeeRoute.SETTINGS },
                        onOpenFrequentlyVisited = { currentRoute = LumeeRoute.FREQUENTLY_VISITED },
                        onOpenRecentlyVisited = { currentRoute = LumeeRoute.RECENTLY_VISITED },
                        onOpenMenu = menuViewModel::openMenu,
                        onDismissMenu = menuViewModel::closeMenu,
                        onToggleMenuSearchPicker = {
                            if (isSearchPickerExpanded) menuViewModel.closeSearchEnginePicker()
                            else menuViewModel.openSearchEnginePicker()
                        },
                        onSelectSearchEngine = menuViewModel::selectSearchEngine,
                        onOpenAddShortcut = shortcutViewModel::openAddDialog,
                        onOpenEditShortcut = shortcutViewModel::openEditDialog,
                        onRequestDeleteShortcut = shortcutViewModel::requestDelete,
                        onSaveNewShortcut = shortcutViewModel::saveNewShortcut,
                        onSaveEditedShortcut = shortcutViewModel::saveEditedShortcut,
                        onConfirmDeleteShortcut = shortcutViewModel::confirmDeleteShortcut,
                        onDismissShortcutDialogs = shortcutViewModel::dismissDialogs,
                        onMoveShortcut = shortcutViewModel::moveShortcut,
                        onLocalOverlayVisibilityChanged = { hasBrowserLocalOverlay = it },
                        frequentHistory = frequentHistory,
                        recentHistory = recentHistory
                    )
                }
            }

            LumeeRoute.TABS -> {
                TabSwitcherScreen(
                    tabs = tabs,
                    activeTabId = tab?.id,
                    onSelectTab = browserViewModel::selectTab,
                    onCloseTab = browserViewModel::closeTabWithUndo,
                    onUndoCloseTab = browserViewModel::undoCloseTab,
                    onDiscardUndo = browserViewModel::discardTabUndo,
                    onReloadTab = browserViewModel::reloadTab,
                    onDuplicateTab = browserViewModel::duplicateTab,
                    onOpenInNormalMode = browserViewModel::openTabInNormalMode,
                    onCloseAllTabs = browserViewModel::closeAllTabs,
                    onNewTab = { isPrivate -> browserViewModel.openNewTab(isPrivate = isPrivate) },
                    onBack = { currentRoute = LumeeRoute.BROWSER }
                )
            }

            LumeeRoute.BOOKMARKS -> {
                BookmarksScreen(
                    bookmarks = allBookmarks,
                    folders = bookmarkFolders,
                    currentPageTitle = tab?.takeIf { !it.isHomePage }?.title,
                    currentPageUrl = tab?.takeIf { !it.isHomePage }?.url,
                    onOpenInCurrentTab = browserViewModel::openUrlInActiveTab,
                    onOpenInNewTab = { url -> browserViewModel.openUrlInNewTab(url, isPrivate = tab?.isPrivate ?: false) },
                    onSaveBookmark = browserViewModel::addOrUpdateBookmark,
                    onDeleteBookmark = browserViewModel::deleteBookmark,
                    onCreateFolder = browserViewModel::createBookmarkFolder,
                    onDeleteFolder = browserViewModel::deleteBookmarkFolder,
                    onBack = { currentRoute = LumeeRoute.BROWSER }
                )
            }

            LumeeRoute.HISTORY -> {
                HistoryScreen(
                    historyEntries = allHistory,
                    onOpenUrl = browserViewModel::openUrlInActiveTab,
                    onDeleteEntry = browserViewModel::deleteHistoryEntry,
                    onDeleteDateRange = browserViewModel::deleteHistoryByDateRange,
                    onClearAll = browserViewModel::clearAllHistory,
                    onBack = { currentRoute = LumeeRoute.BROWSER }
                )
            }

            LumeeRoute.DOWNLOADS -> {
                DownloadsScreen(
                    downloads = downloads,
                    downloadSpeeds = downloadSpeeds,
                    onPause = browserViewModel::pauseDownload,
                    onResume = browserViewModel::resumeDownload,
                    onCancel = browserViewModel::cancelDownload,
                    onRetry = browserViewModel::retryDownload,
                    onOpen = { item ->
                        onLaunchIntent(
                            browserViewModel.buildDownloadOpenIntent(item),
                            "No app found to open ${item.fileName}"
                        )
                    },
                    onShare = { item ->
                        onLaunchIntent(
                            browserViewModel.buildDownloadShareIntent(item),
                            "Unable to share ${item.fileName}"
                        )
                    },
                    onDeleteRecord = browserViewModel::deleteDownloadRecord,
                    onDeleteFileAndRecord = browserViewModel::deleteDownloadedFile,
                    onClearFinished = browserViewModel::clearFinishedDownloads,
                    onBack = { currentRoute = LumeeRoute.BROWSER }
                )
            }

            LumeeRoute.FREQUENTLY_VISITED -> {
                FrequentlyVisitedScreen(
                    entries = frequentHistory,
                    onOpenInCurrentTab = browserViewModel::openUrlInActiveTab,
                    onOpenInNewTab = { url -> browserViewModel.openUrlInNewTab(url, isPrivate = tab?.isPrivate ?: false) },
                    onBack = { currentRoute = LumeeRoute.BROWSER }
                )
            }

            LumeeRoute.RECENTLY_VISITED -> {
                RecentlyVisitedScreen(
                    entries = recentHistory,
                    onOpenInCurrentTab = browserViewModel::openUrlInActiveTab,
                    onOpenInNewTab = { url -> browserViewModel.openUrlInNewTab(url, isPrivate = tab?.isPrivate ?: false) },
                    onBack = { currentRoute = LumeeRoute.BROWSER }
                )
            }

            LumeeRoute.SETTINGS -> {
                SettingsScreen(
                    settings = settings,
                    sitePermissions = sitePermissions,
                    searchQuery = settingsSearchQuery,
                    onSearchQueryChange = settingsViewModel::updateSearchQuery,
                    onSetSearchEngine = settingsViewModel::setSearchEngine,
                    onSetVisualSearchProvider = settingsViewModel::setVisualSearchProvider,
                    onSetSearchSuggestionsEnabled = settingsViewModel::setSearchSuggestionsEnabled,
                    onSetShowHistorySuggestions = settingsViewModel::setShowHistorySuggestions,
                    onSetShowBookmarkSuggestions = settingsViewModel::setShowBookmarkSuggestions,
                    onClearRecentSearches = settingsViewModel::clearRecentSearches,
                    onSetAiAssistantEnabled = settingsViewModel::setAiAssistantEnabled,
                    onSetAiAssistantProvider = settingsViewModel::setAiAssistantProvider,
                    onSetAiAssistantOpenInNewTab = settingsViewModel::setAiAssistantOpenInNewTab,
                    onSetAiAssistantPreferInstalledApp = settingsViewModel::setAiAssistantPreferInstalledApp,
                    onSetHomepageUrl = settingsViewModel::setHomepageUrl,
                    onSetStartupBehavior = settingsViewModel::setStartupBehavior,
                    onSetNewTabBehavior = settingsViewModel::setNewTabBehavior,
                    onSetLanguageTag = settingsViewModel::setLanguageTag,
                    onSetThemeMode = settingsViewModel::setThemeMode,
                    onSetToolbarPosition = settingsViewModel::setToolbarPosition,
                    onSetCompactToolbar = settingsViewModel::setCompactToolbar,
                    onSetAutoHideTopToolbar = settingsViewModel::setAutoHideTopToolbar,
                    onSetAutoHideBottomToolbar = settingsViewModel::setAutoHideBottomToolbar,
                    onSetPullToRefreshEnabled = settingsViewModel::setPullToRefreshEnabled,
                    onSetAccentColorPreset = settingsViewModel::setAccentColorPreset,
                    onSetTrackingProtection = settingsViewModel::setTrackingProtectionLevel,
                    onSetBlockThirdPartyCookies = settingsViewModel::setBlockThirdPartyCookies,
                    onOpenPrivateTab = { browserViewModel.openNewTab(isPrivate = true) },
                    onClearCacheOnly = settingsViewModel::clearCacheOnly,
                    onClearBrowsingData = settingsViewModel::clearBrowsingData,
                    onDeleteSitePermission = settingsViewModel::deleteSitePermission,
                    onSetDesktopModeDefault = settingsViewModel::setDesktopModeDefault,
                    onSetPageZoom = settingsViewModel::setPageZoomPercent,
                    onSetLinkOpeningBehavior = settingsViewModel::setLinkOpeningBehavior,
                    onOpenDownloads = { currentRoute = LumeeRoute.DOWNLOADS },
                    onOpenHistory = { currentRoute = LumeeRoute.HISTORY },
                    onOpenTabs = { currentRoute = LumeeRoute.TABS },
                    onBack = { currentRoute = LumeeRoute.BROWSER }
                )
            }
        }
        }
    }

    ActivePromptHost(
        prompt = activePrompt,
        onDismiss = browserViewModel::dismissPrompt,
        onLaunchExternalApp = onLaunchExternalUri
    )

    LinkContextMenuSheet(
        payload = contextMenu,
        onDismiss = browserViewModel::dismissContextMenu,
        onOpenNewTab = { url -> browserViewModel.openUrlInNewTab(url, isPrivate = false) },
        onOpenPrivateTab = { url -> browserViewModel.openUrlInNewTab(url, isPrivate = true) },
        onCopyUrl = onCopyText,
        onShareUrl = { url -> onSharePage("", url) },
        onDownloadUrl = browserViewModel::startImageOrLinkDownload
    )

    if (showVisualSearchSheet) {
        val resolvedProvider = VisualSearchResolver.effectiveProvider(
            textSearchEngine = settings.selectedSearchEngine,
            configuredVisualProvider = settings.visualSearchProvider
        )
        VisualSearchSourceSheet(
            textSearchEngine = settings.selectedSearchEngine,
            selectedProvider = resolvedProvider,
            onSelectProvider = browserViewModel::setVisualSearchProvider,
            onTakePhoto = { startCameraCaptureFlow() },
            onChooseFromGallery = { startGalleryPickerFlow() },
            onDismiss = { showVisualSearchSheet = false }
        )
    }

    pendingVisualSelection?.let { selection ->
        val resolvedProvider = VisualSearchResolver.effectiveProvider(
            textSearchEngine = settings.selectedSearchEngine,
            configuredVisualProvider = settings.visualSearchProvider
        )
        VisualSearchPreviewDialog(
            selection = selection,
            selectedProvider = resolvedProvider,
            isPrivate = activeTab?.isPrivate == true,
            onSelectProvider = browserViewModel::setVisualSearchProvider,
            onRetakeOrReplace = {
                val fromCam = selection.fromCamera
                VisualSearchTempStorage.deleteTempFile(selection.tempFilePath)
                pendingVisualSelection = null
                if (fromCam) startCameraCaptureFlow() else startGalleryPickerFlow()
            },
            onCancel = {
                VisualSearchTempStorage.deleteTempFile(selection.tempFilePath)
                pendingVisualSelection = null
            },
            onConfirmSearch = {
                pendingVisualSelection = null
                currentRoute = LumeeRoute.BROWSER
                browserViewModel.startVisualSearchUpload(selection, resolvedProvider)
            }
        )
    }

    val filePrompt = pendingVisualFilePrompt
    val currentUpload = activeVisualSearch
    if (filePrompt != null && currentUpload != null) {
        VisualSearchFileAttachDialog(
            session = currentUpload,
            onAttachCapturedPhoto = {
                pendingVisualFilePrompt = null
                filePrompt.result.complete(filePrompt.prompt.confirm(context, currentUpload.imageUri))
                browserViewModel.markVisualUploadAttached()
            },
            onPickOtherFile = {
                pendingVisualFilePrompt = null
                pendingFilePrompt = filePrompt
                val mimeArray = filePrompt.mimeTypes
                    .filter { it.isNotBlank() }
                    .ifEmpty { listOf("*/*") }
                    .toTypedArray()
                if (filePrompt.allowMultiple) {
                    multiFileLauncher.launch(mimeArray)
                } else {
                    singleFileLauncher.launch(mimeArray)
                }
            },
            onDismiss = {
                pendingVisualFilePrompt = null
                filePrompt.result.complete(filePrompt.prompt.dismiss())
            }
        )
    }
}

private fun tabMatchesActive(activeTabId: String?, uploadTabId: String): Boolean =
    activeTabId != null && activeTabId == uploadTabId
