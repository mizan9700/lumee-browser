package com.lumee.browser.data.repository

import com.lumee.browser.data.local.datastore.SettingsDataStore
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
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settings: Flow<BrowserSettings> = dataStore.settingsFlow

    suspend fun completeOnboarding(searchEngine: SearchEngine) =
        dataStore.completeOnboarding(searchEngine)

    suspend fun setSearchEngine(searchEngine: SearchEngine) =
        dataStore.setSearchEngine(searchEngine)

    suspend fun setVisualSearchProvider(provider: VisualSearchProvider) =
        dataStore.setVisualSearchProvider(provider)

    suspend fun setSearchSuggestionsEnabled(enabled: Boolean) =
        dataStore.setSearchSuggestionsEnabled(enabled)

    suspend fun setShowHistorySuggestions(enabled: Boolean) =
        dataStore.setShowHistorySuggestions(enabled)

    suspend fun setShowBookmarkSuggestions(enabled: Boolean) =
        dataStore.setShowBookmarkSuggestions(enabled)

    suspend fun setAiAssistantEnabled(enabled: Boolean) =
        dataStore.setAiAssistantEnabled(enabled)

    suspend fun setAiAssistantProvider(provider: AiAssistantProvider) =
        dataStore.setAiAssistantProvider(provider)

    suspend fun setAiAssistantOpenInNewTab(openInNewTab: Boolean) =
        dataStore.setAiAssistantOpenInNewTab(openInNewTab)

    suspend fun setAiAssistantPreferInstalledApp(preferApp: Boolean) =
        dataStore.setAiAssistantPreferInstalledApp(preferApp)

    suspend fun setThemeMode(themeMode: ThemeMode) =
        dataStore.setThemeMode(themeMode)

    suspend fun setAccentColorPreset(preset: AccentColorPreset) =
        dataStore.setAccentColorPreset(preset)

    suspend fun setToolbarPosition(position: ToolbarPosition) =
        dataStore.setToolbarPosition(position)

    suspend fun setCompactToolbar(enabled: Boolean) =
        dataStore.setCompactToolbar(enabled)

    suspend fun setAutoHideTopToolbar(enabled: Boolean) =
        dataStore.setAutoHideTopToolbar(enabled)

    suspend fun setAutoHideBottomToolbar(enabled: Boolean) =
        dataStore.setAutoHideBottomToolbar(enabled)

    suspend fun setPullToRefreshEnabled(enabled: Boolean) =
        dataStore.setPullToRefreshEnabled(enabled)

    suspend fun setHomepageUrl(url: String) =
        dataStore.setHomepageUrl(url)

    suspend fun setStartupBehavior(behavior: StartupBehavior) =
        dataStore.setStartupBehavior(behavior)

    suspend fun setNewTabBehavior(behavior: NewTabBehavior) =
        dataStore.setNewTabBehavior(behavior)

    suspend fun setLanguageTag(tag: String) =
        dataStore.setLanguageTag(tag)

    suspend fun setTrackingProtectionLevel(level: TrackingProtectionLevel) =
        dataStore.setTrackingProtectionLevel(level)

    suspend fun setBlockThirdPartyCookies(block: Boolean) =
        dataStore.setBlockThirdPartyCookies(block)

    suspend fun setDesktopModeDefault(enabled: Boolean) =
        dataStore.setDesktopModeDefault(enabled)

    suspend fun setPageZoomPercent(percent: Int) =
        dataStore.setPageZoomPercent(percent)

    suspend fun setDownloadsLocationLabel(label: String) =
        dataStore.setDownloadsLocationLabel(label)

    suspend fun setLinkOpeningBehavior(behavior: LinkOpeningBehavior) =
        dataStore.setLinkOpeningBehavior(behavior)
}
