package com.lumee.browser.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.lumeeDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumee_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SHORTCUTS_SEEDED = booleanPreferencesKey("shortcuts_seeded")
        val SEARCH_ENGINE = stringPreferencesKey("selected_search_engine")
        val VISUAL_SEARCH_PROVIDER = stringPreferencesKey("visual_search_provider")
        val SEARCH_SUGGESTIONS_ENABLED = booleanPreferencesKey("search_suggestions_enabled")
        val SHOW_HISTORY_SUGGESTIONS = booleanPreferencesKey("show_history_suggestions")
        val SHOW_BOOKMARK_SUGGESTIONS = booleanPreferencesKey("show_bookmark_suggestions")
        val AI_ASSISTANT_ENABLED = booleanPreferencesKey("ai_assistant_enabled")
        val AI_ASSISTANT_PROVIDER = stringPreferencesKey("ai_assistant_provider")
        val AI_ASSISTANT_OPEN_NEW_TAB = booleanPreferencesKey("ai_assistant_open_new_tab")
        val AI_ASSISTANT_PREFER_APP = booleanPreferencesKey("ai_assistant_prefer_app")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val TOOLBAR_POSITION = stringPreferencesKey("toolbar_position")
        val COMPACT_TOOLBAR = booleanPreferencesKey("compact_toolbar")
        val AUTO_HIDE_TOP_TOOLBAR = booleanPreferencesKey("auto_hide_toolbar")
        val AUTO_HIDE_BOTTOM_TOOLBAR = booleanPreferencesKey("auto_hide_bottom_toolbar")
        val PULL_TO_REFRESH = booleanPreferencesKey("pull_to_refresh_enabled")
        val HOMEPAGE_URL = stringPreferencesKey("homepage_url")
        val STARTUP_BEHAVIOR = stringPreferencesKey("startup_behavior")
        val NEW_TAB_BEHAVIOR = stringPreferencesKey("new_tab_behavior")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val TRACKING_PROTECTION = stringPreferencesKey("tracking_protection_level")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val DESKTOP_MODE_DEFAULT = booleanPreferencesKey("desktop_mode_default")
        val PAGE_ZOOM_PERCENT = intPreferencesKey("page_zoom_percent")
        val DOWNLOADS_LOCATION = stringPreferencesKey("downloads_location")
        val LINK_OPENING_BEHAVIOR = stringPreferencesKey("link_opening_behavior")
    }

    val settingsFlow: Flow<BrowserSettings> = context.lumeeDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            BrowserSettings(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                selectedSearchEngine = SearchEngine.fromId(prefs[Keys.SEARCH_ENGINE]),
                visualSearchProvider = VisualSearchProvider.fromId(prefs[Keys.VISUAL_SEARCH_PROVIDER]),
                searchSuggestionsEnabled = prefs[Keys.SEARCH_SUGGESTIONS_ENABLED] ?: true,
                showHistorySuggestions = prefs[Keys.SHOW_HISTORY_SUGGESTIONS] ?: true,
                showBookmarkSuggestions = prefs[Keys.SHOW_BOOKMARK_SUGGESTIONS] ?: true,
                aiAssistantEnabled = prefs[Keys.AI_ASSISTANT_ENABLED] ?: true,
                aiAssistantProvider = AiAssistantProvider.fromId(prefs[Keys.AI_ASSISTANT_PROVIDER]),
                aiAssistantOpenInNewTab = prefs[Keys.AI_ASSISTANT_OPEN_NEW_TAB] ?: true,
                aiAssistantPreferInstalledApp = prefs[Keys.AI_ASSISTANT_PREFER_APP] ?: false,
                themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
                accentColorPreset = AccentColorPreset.fromId(prefs[Keys.ACCENT_COLOR]),
                toolbarPosition = ToolbarPosition.fromId(prefs[Keys.TOOLBAR_POSITION]),
                compactToolbar = prefs[Keys.COMPACT_TOOLBAR] ?: true,
                autoHideTopToolbar = prefs[Keys.AUTO_HIDE_TOP_TOOLBAR] ?: true,
                autoHideBottomToolbar = prefs[Keys.AUTO_HIDE_BOTTOM_TOOLBAR] ?: true,
                pullToRefreshEnabled = prefs[Keys.PULL_TO_REFRESH] ?: true,
                homepageUrl = prefs[Keys.HOMEPAGE_URL] ?: BrowserSettings.LUMEE_HOME_URL,
                startupBehavior = StartupBehavior.fromId(prefs[Keys.STARTUP_BEHAVIOR]),
                newTabBehavior = NewTabBehavior.fromId(prefs[Keys.NEW_TAB_BEHAVIOR]),
                languageTag = prefs[Keys.LANGUAGE_TAG] ?: "en",
                trackingProtectionLevel = TrackingProtectionLevel.fromId(prefs[Keys.TRACKING_PROTECTION]),
                blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
                desktopModeDefault = prefs[Keys.DESKTOP_MODE_DEFAULT] ?: false,
                pageZoomPercent = (prefs[Keys.PAGE_ZOOM_PERCENT] ?: 100).coerceIn(50, 200),
                downloadsLocationLabel = prefs[Keys.DOWNLOADS_LOCATION] ?: "Downloads/Lumee",
                linkOpeningBehavior = LinkOpeningBehavior.fromId(prefs[Keys.LINK_OPENING_BEHAVIOR])
            )
        }

    suspend fun isShortcutsSeeded(): Boolean {
        return context.lumeeDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[Keys.SHORTCUTS_SEEDED] ?: false }
            .first()
    }

    suspend fun markShortcutsSeeded() {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.SHORTCUTS_SEEDED] = true
        }
    }

    suspend fun completeOnboarding(searchEngine: SearchEngine) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.SEARCH_ENGINE] = searchEngine.id
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setSearchEngine(searchEngine: SearchEngine) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.SEARCH_ENGINE] = searchEngine.id
        }
    }

    suspend fun setVisualSearchProvider(provider: VisualSearchProvider) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.VISUAL_SEARCH_PROVIDER] = provider.id
        }
    }

    suspend fun setSearchSuggestionsEnabled(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.SEARCH_SUGGESTIONS_ENABLED] = enabled
        }
    }

    suspend fun setShowHistorySuggestions(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.SHOW_HISTORY_SUGGESTIONS] = enabled
        }
    }

    suspend fun setShowBookmarkSuggestions(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.SHOW_BOOKMARK_SUGGESTIONS] = enabled
        }
    }

    suspend fun setAiAssistantEnabled(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.AI_ASSISTANT_ENABLED] = enabled
        }
    }

    suspend fun setAiAssistantProvider(provider: AiAssistantProvider) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.AI_ASSISTANT_PROVIDER] = provider.id
        }
    }

    suspend fun setAiAssistantOpenInNewTab(openInNewTab: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.AI_ASSISTANT_OPEN_NEW_TAB] = openInNewTab
        }
    }

    suspend fun setAiAssistantPreferInstalledApp(preferApp: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.AI_ASSISTANT_PREFER_APP] = preferApp
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.id
        }
    }

    suspend fun setAccentColorPreset(preset: AccentColorPreset) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.ACCENT_COLOR] = preset.id
        }
    }

    suspend fun setToolbarPosition(position: ToolbarPosition) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.TOOLBAR_POSITION] = position.id
        }
    }

    suspend fun setCompactToolbar(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.COMPACT_TOOLBAR] = enabled
        }
    }

    suspend fun setAutoHideTopToolbar(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.AUTO_HIDE_TOP_TOOLBAR] = enabled
        }
    }

    suspend fun setAutoHideBottomToolbar(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.AUTO_HIDE_BOTTOM_TOOLBAR] = enabled
        }
    }

    suspend fun setPullToRefreshEnabled(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.PULL_TO_REFRESH] = enabled
        }
    }

    suspend fun setHomepageUrl(url: String) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.HOMEPAGE_URL] = url.ifBlank { BrowserSettings.LUMEE_HOME_URL }
        }
    }

    suspend fun setStartupBehavior(behavior: StartupBehavior) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.STARTUP_BEHAVIOR] = behavior.id
        }
    }

    suspend fun setNewTabBehavior(behavior: NewTabBehavior) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.NEW_TAB_BEHAVIOR] = behavior.id
        }
    }

    suspend fun setLanguageTag(tag: String) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_TAG] = tag
        }
    }

    suspend fun setTrackingProtectionLevel(level: TrackingProtectionLevel) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.TRACKING_PROTECTION] = level.id
        }
    }

    suspend fun setBlockThirdPartyCookies(block: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] = block
        }
    }

    suspend fun setDesktopModeDefault(enabled: Boolean) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.DESKTOP_MODE_DEFAULT] = enabled
        }
    }

    suspend fun setPageZoomPercent(percent: Int) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.PAGE_ZOOM_PERCENT] = percent.coerceIn(50, 200)
        }
    }

    suspend fun setDownloadsLocationLabel(label: String) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.DOWNLOADS_LOCATION] = label
        }
    }

    suspend fun setLinkOpeningBehavior(behavior: LinkOpeningBehavior) {
        context.lumeeDataStore.edit { prefs ->
            prefs[Keys.LINK_OPENING_BEHAVIOR] = behavior.id
        }
    }
}
