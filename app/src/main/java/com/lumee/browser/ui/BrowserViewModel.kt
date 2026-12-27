package com.lumee.browser.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumee.browser.browser.ActivePromptRequest
import com.lumee.browser.browser.BrowserDownloadManager
import com.lumee.browser.browser.BrowserNavigationController
import com.lumee.browser.browser.BrowserPromptBus
import com.lumee.browser.browser.BrowserTabManager
import com.lumee.browser.browser.ClosedTabSnapshot
import com.lumee.browser.browser.DeviceMemoryProfile
import com.lumee.browser.browser.DownloadSpeedInfo
import com.lumee.browser.browser.GeckoSessionManager
import com.lumee.browser.browser.ResolvedInput
import com.lumee.browser.browser.SearchSuggestionService
import com.lumee.browser.browser.ToolbarScrollController
import com.lumee.browser.browser.VisualSearchSelection
import com.lumee.browser.browser.VisualSearchTempStorage
import com.lumee.browser.browser.VisualSearchUploadSession
import com.lumee.browser.data.local.db.entities.BookmarkEntity
import com.lumee.browser.data.local.db.entities.BookmarkFolderEntity
import com.lumee.browser.data.local.db.entities.DownloadEntity
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.model.AddressSuggestion
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.data.model.ContextMenuPayload
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.SuggestionSource
import com.lumee.browser.data.model.VisualSearchProvider
import com.lumee.browser.data.repository.RecentSearchRepository
import com.lumee.browser.data.repository.SettingsRepository
import com.lumee.browser.domain.usecase.ManageBookmarksUseCase
import com.lumee.browser.domain.usecase.ManageDownloadsUseCase
import com.lumee.browser.domain.usecase.ManageHistoryUseCase
import com.lumee.browser.domain.usecase.ManageTabsUseCase
import com.lumee.browser.domain.usecase.SearchEngineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoSession
import javax.inject.Inject

@HiltViewModel
class BrowserViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepo: SettingsRepository,
    private val searchEngineUseCase: SearchEngineUseCase,
    private val tabsUseCase: ManageTabsUseCase,
    private val bookmarksUseCase: ManageBookmarksUseCase,
    private val historyUseCase: ManageHistoryUseCase,
    private val downloadsUseCase: ManageDownloadsUseCase,
    private val recentSearchRepo: RecentSearchRepository,
    private val suggestionService: SearchSuggestionService,
    private val tabManager: BrowserTabManager,
    private val sessionManager: GeckoSessionManager,
    private val navigationController: BrowserNavigationController,
    private val downloadManager: BrowserDownloadManager,
    private val promptBus: BrowserPromptBus,
    private val toolbarScrollController: ToolbarScrollController,
    private val memoryProfile: DeviceMemoryProfile
) : ViewModel() {

    val settings: StateFlow<BrowserSettings?> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val tabs: StateFlow<List<BrowserTab>> = tabsUseCase.tabs
    val activeTabId: StateFlow<String?> = tabsUseCase.activeTabId

    val activeTab: StateFlow<BrowserTab?> = combine(tabs, activeTabId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activePrompt: StateFlow<ActivePromptRequest?> = promptBus.activePrompt
    val contextMenu: StateFlow<ContextMenuPayload?> = promptBus.contextMenu
    val externalLaunchEvents: SharedFlow<String> = promptBus.externalLaunchEvents
    val isScrollToolbarVisible: StateFlow<Boolean> = toolbarScrollController.isToolbarVisible
    val documentScrollY: StateFlow<Float> = toolbarScrollController.currentScrollY

    val recentHistory: StateFlow<List<HistoryEntity>> = historyUseCase.observeRecentlyVisited(8)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val frequentHistory: StateFlow<List<HistoryEntity>> = historyUseCase.observeFrequentlyVisited(8)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHistory: StateFlow<List<HistoryEntity>> = historyUseCase.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkShortcuts: StateFlow<List<BookmarkEntity>> = bookmarksUseCase.observeShortcuts(8)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<BookmarkEntity>> = bookmarksUseCase.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkFolders: StateFlow<List<BookmarkFolderEntity>> = bookmarksUseCase.observeFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = downloadsUseCase.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadSpeeds: StateFlow<Map<Long, DownloadSpeedInfo>> = downloadsUseCase.observeSpeeds()

    @OptIn(ExperimentalCoroutinesApi::class)
    val isCurrentPageBookmarked: StateFlow<Boolean> = activeTab
        .flatMapLatest { tab ->
            if (tab == null || tab.isHomePage || tab.url.isBlank()) {
                flowOf(false)
            } else {
                bookmarksUseCase.observeIsBookmarked(tab.url)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Single unified query & search mode state
    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode: StateFlow<Boolean> = _isSearchMode.asStateFlow()

    private val _addressQuery = MutableStateFlow("")
    val addressQuery: StateFlow<String> = _addressQuery.asStateFlow()

    private val _suggestions = MutableStateFlow<List<AddressSuggestion>>(emptyList())
    val suggestions: StateFlow<List<AddressSuggestion>> = _suggestions.asStateFlow()

    private val _isLoadingRemoteSuggestions = MutableStateFlow(false)
    val isLoadingRemoteSuggestions: StateFlow<Boolean> = _isLoadingRemoteSuggestions.asStateFlow()

    private var suggestionJob: Job? = null
    private var pendingUndoSnapshot: ClosedTabSnapshot? = null

    private val _uiMessages = MutableStateFlow<String?>(null)
    val uiMessages: StateFlow<String?> = _uiMessages.asStateFlow()

    private val _visualSearchUpload = MutableStateFlow<VisualSearchUploadSession?>(null)
    val visualSearchUpload: StateFlow<VisualSearchUploadSession?> = _visualSearchUpload.asStateFlow()

    val isVoiceSearchAvailable: Boolean = run {
        val pm = appContext.packageManager
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
    }

    init {
        tabManager.onPrivateTabsCleared = { downloadsUseCase.clearPrivateDownloads() }
        VisualSearchTempStorage.cleanupAllTempFiles(appContext, maxAgeMs = 0L)
        viewModelScope.launch {
            val initialSettings = settingsRepo.settings.first()
            tabManager.initializeTabs(initialSettings)
            navigationController.updateSettings(initialSettings)
            settingsRepo.settings.collect { updated ->
                navigationController.updateSettings(updated)
            }
        }
        viewModelScope.launch {
            downloadManager.events.collect { msg ->
                _uiMessages.value = msg
            }
        }
        viewModelScope.launch {
            promptBus.toastMessages.collect { msg ->
                _uiMessages.value = msg
            }
        }
    }

    fun consumeUiMessage() {
        _uiMessages.value = null
    }

    fun showMessage(message: String) {
        _uiMessages.value = message
    }

    fun handleIncomingExternalUrl(url: String?) {
        if (url.isNullOrBlank()) return
        viewModelScope.launch {
            val currentSettings = settingsRepo.settings.first()
            tabManager.initializeTabs(currentSettings, initialExternalUrl = url)
        }
    }

    fun completeOnboarding(engine: SearchEngine) {
        viewModelScope.launch {
            searchEngineUseCase.completeOnboarding(engine)
        }
    }

    fun enterSearchMode(initialText: String? = null) {
        toolbarScrollController.showWithoutReset()
        val seed = initialText ?: activeTab.value?.let { tab ->
            if (tab.isHomePage) "" else tab.url
        }.orEmpty()
        _addressQuery.value = seed
        _isSearchMode.value = true
        refreshSuggestions(seed)
    }

    fun ensureToolbarVisible() {
        toolbarScrollController.showWithoutReset()
    }

    fun exitSearchMode() {
        suggestionJob?.cancel()
        _isLoadingRemoteSuggestions.value = false
        _isSearchMode.value = false
        _suggestions.value = emptyList()
    }

    fun onAddressQueryChanged(query: String) {
        _addressQuery.value = query
        if (!_isSearchMode.value) {
            _isSearchMode.value = true
        }
        refreshSuggestions(query)
    }

    fun clearAddressQuery() {
        _addressQuery.value = ""
        refreshSuggestions("")
    }

    fun deleteRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        // Update UI list immediately so deleted item never lingers or flashes back from stale cache
        _suggestions.value = _suggestions.value.filterNot {
            it.source == SuggestionSource.RECENT_SEARCH &&
                it.navigationInput.equals(clean, ignoreCase = true)
        }
        viewModelScope.launch(Dispatchers.IO) {
            recentSearchRepo.deleteSearch(clean)
        }
    }

    fun clearAllRecentSearches() {
        _suggestions.value = _suggestions.value.filterNot {
            it.source == SuggestionSource.RECENT_SEARCH
        }
        viewModelScope.launch(Dispatchers.IO) {
            recentSearchRepo.clearAll()
        }
    }

    fun submitAddressInput(rawInput: String): ResolvedInput {
        exitSearchMode()
        val isPrivate = activeTab.value?.isPrivate == true
        val resolved = navigationController.loadInputInActiveTab(rawInput)
        if (resolved is ResolvedInput.Search && !isPrivate) {
            viewModelScope.launch(Dispatchers.IO) {
                recentSearchRepo.recordSearch(resolved.query, isPrivate = false)
            }
        }
        return resolved
    }

    fun launchAiAssistant(tryOpenInstalledApp: (String) -> Boolean) {
        val currentSettings = settings.value ?: BrowserSettings()
        if (!currentSettings.aiAssistantEnabled) return
        val provider = currentSettings.aiAssistantProvider
        exitSearchMode()

        if (currentSettings.aiAssistantPreferInstalledApp && tryOpenInstalledApp(provider.url)) {
            return
        }

        val currentTab = activeTab.value
        if (currentSettings.aiAssistantOpenInNewTab || currentTab == null) {
            tabsUseCase.openNewTab(
                url = provider.url,
                isPrivate = currentTab?.isPrivate ?: false
            )
        } else {
            navigationController.loadUrlInTab(currentTab.id, provider.url)
        }
    }

    fun openUrlInActiveTab(url: String) {
        exitSearchMode()
        val active = tabManager.getActiveTab() ?: tabsUseCase.openNewTab()
        navigationController.loadUrlInTab(active.id, url)
    }

    fun openUrlInNewTab(url: String, isPrivate: Boolean = false) {
        exitSearchMode()
        tabsUseCase.openNewTab(url = url, isPrivate = isPrivate)
    }

    private fun refreshSuggestions(rawQuery: String) {
        suggestionJob?.cancel()
        val trimmed = rawQuery.trim()
        val currentSettings = settings.value ?: BrowserSettings()

        if (trimmed.isEmpty()) {
            _isLoadingRemoteSuggestions.value = false
            suggestionJob = viewModelScope.launch(Dispatchers.IO) {
                if (currentSettings.showHistorySuggestions && activeTab.value?.isPrivate != true) {
                    recentSearchRepo.observeRecent(4).collect { recentList ->
                        _suggestions.value = recentList.map {
                            AddressSuggestion(
                                title = it.query,
                                url = currentSettings.selectedSearchEngine.buildSearchUrl(it.query),
                                source = SuggestionSource.RECENT_SEARCH,
                                navigationInput = it.query
                            )
                        }
                    }
                } else {
                    _suggestions.value = emptyList()
                }
            }
            return
        }

        suggestionJob = viewModelScope.launch {
            val localSuggestions = kotlinx.coroutines.withContext(Dispatchers.IO) {
                buildLocalSuggestions(trimmed, currentSettings)
            }
            _suggestions.value = localSuggestions.take(7)

            if (!currentSettings.searchSuggestionsEnabled) {
                _isLoadingRemoteSuggestions.value = false
                return@launch
            }

            _isLoadingRemoteSuggestions.value = true
            delay(220L)
            val remoteTerms = suggestionService.fetchSuggestions(
                query = trimmed,
                engine = currentSettings.selectedSearchEngine,
                limit = 5
            )
            _isLoadingRemoteSuggestions.value = false

            val remoteSuggestions = remoteTerms.map { term ->
                AddressSuggestion(
                    title = term,
                    url = currentSettings.selectedSearchEngine.buildSearchUrl(term),
                    source = SuggestionSource.REMOTE_SUGGESTION,
                    navigationInput = term
                )
            }
            val merged = (localSuggestions + remoteSuggestions)
                .distinctBy { it.title.lowercase() to it.source }
                .take(7)
            _suggestions.value = merged
        }
    }

    private suspend fun buildLocalSuggestions(
        query: String,
        currentSettings: BrowserSettings
    ): List<AddressSuggestion> {
        val bookmarkMatches = if (currentSettings.showBookmarkSuggestions) {
            allBookmarks.value
                .filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.url.contains(query, ignoreCase = true)
                }
                .take(2)
                .map { AddressSuggestion(it.title, it.url, SuggestionSource.BOOKMARK, it.url) }
        } else emptyList()

        val historyMatches = if (currentSettings.showHistorySuggestions) {
            historyUseCase.findSuggestions(query, limit = 3).map {
                AddressSuggestion(it.title, it.url, SuggestionSource.HISTORY, it.url)
            }
        } else emptyList()

        val recentSearchMatches = if (currentSettings.showHistorySuggestions) {
            recentSearchRepo.findMatching(query, limit = 2).map {
                AddressSuggestion(
                    title = it.query,
                    url = currentSettings.selectedSearchEngine.buildSearchUrl(it.query),
                    source = SuggestionSource.RECENT_SEARCH,
                    navigationInput = it.query
                )
            }
        } else emptyList()

        return (bookmarkMatches + historyMatches + recentSearchMatches)
            .distinctBy { it.navigationInput.lowercase() }
    }

    fun getOrCreateSession(tabId: String): GeckoSession? = sessionManager.getOrCreateSession(tabId)
    fun updateTabThumbnail(tabId: String, bitmap: Bitmap) {
        val tier = memoryProfile.ramTier
        tabManager.updateTabThumbnail(
            tabId = tabId,
            bitmap = bitmap,
            maxWidthPx = tier.thumbnailMaxWidthPx,
            maxThumbnailsInMemory = tier.maxThumbnailsInMemory
        )
    }
    fun dismissPrompt() = promptBus.dismissPrompt()
    fun dismissContextMenu() = promptBus.dismissContextMenu()

    fun goBack() = activeTab.value?.let { navigationController.goBack(it.id) }
    fun goForward() = activeTab.value?.let { navigationController.goForward(it.id) }
    fun reload() = activeTab.value?.let { navigationController.reload(it.id) }
    fun stopLoading() = activeTab.value?.let { navigationController.stopLoading(it.id) }
    fun goHome() = activeTab.value?.let { navigationController.goHome(it.id) }
    fun toggleDesktopMode() = activeTab.value?.let { navigationController.toggleDesktopMode(it.id) }

    fun openNewTab(isPrivate: Boolean = false) {
        exitSearchMode()
        tabsUseCase.openNewTab(url = null, isPrivate = isPrivate)
    }

    fun selectTab(tabId: String) = tabsUseCase.selectTab(tabId)
    fun setVisualSearchProvider(provider: VisualSearchProvider) {
        viewModelScope.launch { settingsRepo.setVisualSearchProvider(provider) }
    }

    fun startVisualSearchUpload(
        selection: VisualSearchSelection,
        provider: VisualSearchProvider
    ) {
        exitSearchMode()
        val previousTemp = _visualSearchUpload.value?.tempFilePath
        if (previousTemp != null && previousTemp != selection.tempFilePath) {
            VisualSearchTempStorage.deleteTempFile(previousTemp)
        }
        val isPrivate = activeTab.value?.isPrivate == true
        val createdTab = tabsUseCase.openNewTab(url = provider.webUrl, isPrivate = isPrivate)
        _visualSearchUpload.value = VisualSearchUploadSession(
            tabId = createdTab.id,
            imageUri = selection.imageUri,
            tempFilePath = selection.tempFilePath,
            provider = provider,
            isPrivate = isPrivate,
            previewBitmap = selection.previewBitmap
        )
    }

    fun clearVisualSearchUpload() {
        val current = _visualSearchUpload.value ?: return
        VisualSearchTempStorage.deleteTempFile(current.tempFilePath)
        _visualSearchUpload.value = null
    }

    fun markVisualUploadAttached() {
        val current = _visualSearchUpload.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            delay(8_000L)
            if (_visualSearchUpload.value?.tabId == current.tabId) {
                VisualSearchTempStorage.deleteTempFile(current.tempFilePath)
                _visualSearchUpload.value = null
            }
        }
    }

    fun closeTab(tabId: String) {
        if (_visualSearchUpload.value?.tabId == tabId) {
            clearVisualSearchUpload()
        }
        tabsUseCase.closeTab(tabId)
    }

    fun closeTabWithUndo(tabId: String) {
        if (_visualSearchUpload.value?.tabId == tabId) {
            clearVisualSearchUpload()
        }
        pendingUndoSnapshot = tabsUseCase.closeTabForUndo(tabId)
    }

    fun undoCloseTab(tabId: String) {
        val snapshot = pendingUndoSnapshot ?: return
        if (snapshot.tab.id == tabId) {
            tabsUseCase.restoreClosedTab(snapshot)
            pendingUndoSnapshot = null
        }
    }

    fun discardTabUndo(tabId: String) {
        if (pendingUndoSnapshot?.tab?.id == tabId) {
            pendingUndoSnapshot = null
        }
    }

    fun reloadTab(tabId: String) = navigationController.reload(tabId)

    fun duplicateTab(tabId: String) {
        val created = tabsUseCase.duplicateTab(tabId, select = false)
        if (created != null) {
            _uiMessages.value = "Tab duplicated"
        }
    }

    fun openTabInNormalMode(tabId: String) {
        val created = tabsUseCase.openTabInNormalMode(tabId, select = false)
        if (created != null) {
            _uiMessages.value = "Opened in Normal tabs"
        }
    }

    fun closeOtherTabs(keepTabId: String) = tabsUseCase.closeOtherTabs(keepTabId)
    fun closeAllTabs(privateOnly: Boolean = false) {
        if (pendingUndoSnapshot?.tab?.isPrivate == privateOnly) {
            pendingUndoSnapshot = null
        }
        if (_visualSearchUpload.value?.isPrivate == privateOnly) {
            clearVisualSearchUpload()
        }
        tabsUseCase.closeAllTabs(privateOnly)
    }

    fun toggleBookmarkCurrentPage() {
        val tab = activeTab.value ?: return
        if (tab.isHomePage || tab.url.isBlank()) return
        viewModelScope.launch {
            val added = bookmarksUseCase.toggle(tab.title, tab.url)
            _uiMessages.value = if (added) "Bookmarked ${tab.title}" else "Bookmark removed"
        }
    }

    fun addOrUpdateBookmark(title: String, url: String, folderId: Long?, existingId: Long? = null) {
        viewModelScope.launch {
            bookmarksUseCase.save(title, url, folderId, existingId)
            _uiMessages.value = if (existingId != null) "Bookmark updated" else "Bookmark saved"
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            bookmarksUseCase.delete(id)
            _uiMessages.value = "Bookmark deleted"
        }
    }

    fun createBookmarkFolder(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { bookmarksUseCase.createFolder(name) }
    }

    fun deleteBookmarkFolder(folderId: Long) {
        viewModelScope.launch { bookmarksUseCase.deleteFolder(folderId) }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { historyUseCase.deleteEntry(id) }
    }

    fun deleteHistoryByDateRange(fromMillis: Long, toMillis: Long) {
        viewModelScope.launch {
            historyUseCase.deleteRange(fromMillis, toMillis)
            _uiMessages.value = "Selected history cleared"
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyUseCase.clearAll()
            _uiMessages.value = "Browsing history cleared"
        }
    }

    fun pauseDownload(id: Long) = downloadsUseCase.pause(id)
    fun resumeDownload(id: Long) = downloadsUseCase.resume(id)
    fun cancelDownload(id: Long) = downloadsUseCase.cancel(id)
    fun retryDownload(id: Long) = downloadsUseCase.retry(id)
    fun deleteDownloadRecord(id: Long) {
        viewModelScope.launch { downloadsUseCase.deleteRecord(id) }
    }
    fun deleteDownloadedFile(download: DownloadEntity) {
        viewModelScope.launch {
            downloadsUseCase.deleteRecordAndFile(download)
            _uiMessages.value = "Deleted ${download.fileName}"
        }
    }
    fun clearFinishedDownloads() {
        viewModelScope.launch { downloadsUseCase.clearFinished() }
    }
    fun buildDownloadOpenIntent(download: DownloadEntity): Intent? = downloadsUseCase.buildOpenIntent(download)
    fun buildDownloadShareIntent(download: DownloadEntity): Intent? = downloadsUseCase.buildShareIntent(download)
    fun startImageOrLinkDownload(url: String) =
        downloadsUseCase.startUrlDownload(url, isPrivate = activeTab.value?.isPrivate == true)

    fun setPageZoomPercent(percent: Int) {
        viewModelScope.launch { settingsRepo.setPageZoomPercent(percent) }
    }

    fun hasLiveParentTabForActive(): Boolean {
        val active = activeTab.value ?: return false
        return navigationController.hasSameModeLiveParentTab(active.id)
    }

    fun exitSearchModeAndNavigateBack(): Boolean {
        exitSearchMode()
        return navigationController.navigateBackAfterEditing()
    }

    fun handleAndroidBackPressed(): Boolean {
        if (_isSearchMode.value) {
            exitSearchMode()
            return true
        }
        return navigationController.handleAndroidBackPressed()
    }
}
