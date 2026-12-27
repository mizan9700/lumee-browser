package com.lumee.browser.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumee.browser.browser.BrowserPromptBus
import com.lumee.browser.browser.GeckoRuntimeManager
import com.lumee.browser.data.local.db.entities.SitePermissionEntity
import com.lumee.browser.data.model.AccentColorPreset
import com.lumee.browser.data.model.AiAssistantProvider
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.LinkOpeningBehavior
import com.lumee.browser.data.model.NewTabBehavior
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.StartupBehavior
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.data.model.ToolbarPosition
import com.lumee.browser.data.model.TrackingProtectionLevel
import com.lumee.browser.data.model.VisualSearchProvider
import com.lumee.browser.data.repository.RecentSearchRepository
import com.lumee.browser.data.repository.SettingsRepository
import com.lumee.browser.domain.usecase.ManagePrivacyUseCase
import com.lumee.browser.domain.usecase.SearchEngineUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val searchEngineUseCase: SearchEngineUseCase,
    private val privacyUseCase: ManagePrivacyUseCase,
    private val recentSearchRepo: RecentSearchRepository,
    private val runtimeManager: GeckoRuntimeManager,
    private val promptBus: BrowserPromptBus
) : ViewModel() {

    val settings: StateFlow<BrowserSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettings())

    val sitePermissions: StateFlow<List<SitePermissionEntity>> = privacyUseCase.observeSitePermissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { searchEngineUseCase.selectSearchEngine(engine) }
    }

    fun setVisualSearchProvider(provider: VisualSearchProvider) {
        viewModelScope.launch { settingsRepo.setVisualSearchProvider(provider) }
    }

    fun setSearchSuggestionsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSearchSuggestionsEnabled(enabled) }
    }

    fun setShowHistorySuggestions(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setShowHistorySuggestions(enabled) }
    }

    fun setShowBookmarkSuggestions(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setShowBookmarkSuggestions(enabled) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            recentSearchRepo.clearAll()
            promptBus.emitMessage("Recent searches cleared")
        }
    }

    fun setAiAssistantEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAiAssistantEnabled(enabled) }
    }

    fun setAiAssistantProvider(provider: AiAssistantProvider) {
        viewModelScope.launch { settingsRepo.setAiAssistantProvider(provider) }
    }

    fun setAiAssistantOpenInNewTab(openInNewTab: Boolean) {
        viewModelScope.launch { settingsRepo.setAiAssistantOpenInNewTab(openInNewTab) }
    }

    fun setAiAssistantPreferInstalledApp(preferApp: Boolean) {
        viewModelScope.launch { settingsRepo.setAiAssistantPreferInstalledApp(preferApp) }
    }

    fun setHomepageUrl(url: String) {
        viewModelScope.launch { settingsRepo.setHomepageUrl(url) }
    }

    fun setStartupBehavior(behavior: StartupBehavior) {
        viewModelScope.launch { settingsRepo.setStartupBehavior(behavior) }
    }

    fun setNewTabBehavior(behavior: NewTabBehavior) {
        viewModelScope.launch { settingsRepo.setNewTabBehavior(behavior) }
    }

    fun setLanguageTag(tag: String) {
        viewModelScope.launch { settingsRepo.setLanguageTag(tag) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setAccentColorPreset(preset: AccentColorPreset) {
        viewModelScope.launch { settingsRepo.setAccentColorPreset(preset) }
    }

    fun setToolbarPosition(position: ToolbarPosition) {
        viewModelScope.launch { settingsRepo.setToolbarPosition(position) }
    }

    fun setCompactToolbar(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setCompactToolbar(enabled) }
    }

    fun setAutoHideTopToolbar(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoHideTopToolbar(enabled) }
    }

    fun setAutoHideBottomToolbar(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoHideBottomToolbar(enabled) }
    }

    fun setPullToRefreshEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setPullToRefreshEnabled(enabled) }
    }

    fun setTrackingProtectionLevel(level: TrackingProtectionLevel) {
        viewModelScope.launch { privacyUseCase.setTrackingProtection(level) }
    }

    fun setBlockThirdPartyCookies(block: Boolean) {
        viewModelScope.launch { privacyUseCase.setBlockThirdPartyCookies(block) }
    }

    fun setDesktopModeDefault(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDesktopModeDefault(enabled) }
    }

    fun setPageZoomPercent(percent: Int) {
        viewModelScope.launch { settingsRepo.setPageZoomPercent(percent) }
    }

    fun setLinkOpeningBehavior(behavior: LinkOpeningBehavior) {
        viewModelScope.launch { settingsRepo.setLinkOpeningBehavior(behavior) }
    }

    fun deleteSitePermission(id: Long) {
        viewModelScope.launch { privacyUseCase.deleteSitePermission(id) }
    }

    fun clearCacheOnly() {
        viewModelScope.launch {
            runtimeManager.clearCache()
            promptBus.emitMessage("Browser cache cleared")
        }
    }

    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        clearPermissions: Boolean
    ) {
        viewModelScope.launch {
            privacyUseCase.clearBrowsingData(clearHistory, clearCookies, clearCache, clearPermissions)
            promptBus.emitMessage("Selected browsing data cleared")
        }
    }
}
