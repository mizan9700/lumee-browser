package com.lumee.browser.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.BuildConfig
import com.lumee.browser.ui.theme.LumeeLogoMark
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
import com.lumee.browser.ui.components.AiAssistantIcon
import com.lumee.browser.ui.components.LumeeTopBar
import com.lumee.browser.ui.components.SettingsCategory
import com.lumee.browser.ui.components.SettingsRow
import com.lumee.browser.ui.components.SettingsToggleRow
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.LumeeAmbientBackground
import kotlin.math.roundToInt

private enum class SettingsDialog {
    SEARCH_ENGINE,
    VISUAL_SEARCH_PROVIDER,
    AI_PROVIDER,
    AI_OPEN_BEHAVIOR,
    HOMEPAGE,
    STARTUP,
    NEW_TAB,
    LANGUAGE,
    THEME,
    TOOLBAR,
    ACCENT_COLOR,
    TRACKING_PROTECTION,
    CLEAR_DATA,
    SITE_PERMISSIONS,
    PAGE_ZOOM,
    LINK_BEHAVIOR,
    PRIVACY_POLICY,
    OPEN_SOURCE_LICENSES,
    CONTACT_INFO
}

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    sitePermissions: List<SitePermissionEntity>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetVisualSearchProvider: (VisualSearchProvider) -> Unit = {},
    onSetSearchSuggestionsEnabled: (Boolean) -> Unit,
    onSetShowHistorySuggestions: (Boolean) -> Unit,
    onSetShowBookmarkSuggestions: (Boolean) -> Unit,
    onClearRecentSearches: () -> Unit,
    onSetAiAssistantEnabled: (Boolean) -> Unit,
    onSetAiAssistantProvider: (AiAssistantProvider) -> Unit,
    onSetAiAssistantOpenInNewTab: (Boolean) -> Unit,
    onSetAiAssistantPreferInstalledApp: (Boolean) -> Unit,
    onSetHomepageUrl: (String) -> Unit,
    onSetStartupBehavior: (StartupBehavior) -> Unit,
    onSetNewTabBehavior: (NewTabBehavior) -> Unit,
    onSetLanguageTag: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetToolbarPosition: (ToolbarPosition) -> Unit,
    onSetCompactToolbar: (Boolean) -> Unit,
    onSetAutoHideTopToolbar: (Boolean) -> Unit,
    onSetAutoHideBottomToolbar: (Boolean) -> Unit,
    onSetPullToRefreshEnabled: (Boolean) -> Unit,
    onSetAccentColorPreset: (AccentColorPreset) -> Unit,
    onSetTrackingProtection: (TrackingProtectionLevel) -> Unit,
    onSetBlockThirdPartyCookies: (Boolean) -> Unit,
    onOpenPrivateTab: () -> Unit,
    onClearCacheOnly: () -> Unit,
    onClearBrowsingData: (history: Boolean, cookies: Boolean, cache: Boolean, permissions: Boolean) -> Unit,
    onDeleteSitePermission: (Long) -> Unit,
    onSetDesktopModeDefault: (Boolean) -> Unit,
    onSetPageZoom: (Int) -> Unit,
    onSetLinkOpeningBehavior: (LinkOpeningBehavior) -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenTabs: () -> Unit = {},
    onBack: () -> Unit
) {
    var activeDialog by remember { mutableStateOf<SettingsDialog?>(null) }
    val glass = LocalLumeeGlassPalette.current

    fun matches(vararg terms: String): Boolean {
        if (searchQuery.isBlank()) return true
        return terms.any { it.contains(searchQuery.trim(), ignoreCase = true) }
    }

    LumeeAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                LumeeTopBar(title = "Settings", onBack = onBack)
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search settings") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

            // GENERAL
            val showGeneral = matches("Default Search Engine", "Homepage", "Startup Behavior", "New Tab Behavior", "Language", "General")
            if (showGeneral) {
                item {
                    SettingsCategory(title = "GENERAL") {
                        if (matches("Homepage", "Home", "General")) {
                            SettingsRow(
                                icon = Icons.Rounded.Home,
                                title = "Homepage",
                                subtitle = if (settings.homepageUrl == BrowserSettings.LUMEE_HOME_URL) {
                                    "Lumee Home"
                                } else settings.homepageUrl,
                                onClick = { activeDialog = SettingsDialog.HOMEPAGE }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Startup Behavior", "Restore", "General")) {
                            SettingsRow(
                                icon = Icons.Rounded.PowerSettingsNew,
                                title = "Startup Behavior",
                                subtitle = settings.startupBehavior.label,
                                onClick = { activeDialog = SettingsDialog.STARTUP }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("New Tab Behavior", "Blank", "General")) {
                            SettingsRow(
                                icon = Icons.Rounded.Tab,
                                title = "New Tab Behavior",
                                subtitle = settings.newTabBehavior.label,
                                onClick = { activeDialog = SettingsDialog.NEW_TAB }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Language", "English", "General")) {
                            SettingsRow(
                                icon = Icons.Rounded.Language,
                                title = "Language",
                                subtitle = "English (Version 1.0)",
                                onClick = { activeDialog = SettingsDialog.LANGUAGE }
                            )
                        }
                    }
                }
            }

            // SEARCH ENGINE
            val showSearchSettings = matches("Search Engine", "Search Settings", "Search Suggestions", "History Suggestions", "Bookmark Suggestions", "Clear Recent Searches", "Default Search Engine", "Visual Search")
            if (showSearchSettings) {
                item {
                    SettingsCategory(title = "SEARCH ENGINE") {
                        if (matches("Default Search Engine", "Search Settings")) {
                            SettingsRow(
                                icon = Icons.Rounded.Search,
                                title = "Default Search Engine",
                                subtitle = settings.selectedSearchEngine.displayName,
                                onClick = { activeDialog = SettingsDialog.SEARCH_ENGINE }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Visual Search", "Camera", "Google Lens", "Bing Visual Search", "Search Settings")) {
                            SettingsRow(
                                icon = Icons.Rounded.Search,
                                title = "Visual Search Provider",
                                subtitle = settings.visualSearchProvider.displayName,
                                onClick = { activeDialog = SettingsDialog.VISUAL_SEARCH_PROVIDER }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Search Suggestions", "Autocomplete", "Search Settings")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.TravelExplore,
                                title = "Search Suggestions",
                                subtitle = "Show autocomplete from ${settings.selectedSearchEngine.displayName}. Sends typed queries to your selected provider when enabled.",
                                checked = settings.searchSuggestionsEnabled,
                                onCheckedChange = onSetSearchSuggestionsEnabled
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Show History Suggestions", "History", "Search Settings")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.History,
                                title = "Show History Suggestions",
                                subtitle = "Include local browsing history & recent searches while typing",
                                checked = settings.showHistorySuggestions,
                                onCheckedChange = onSetShowHistorySuggestions
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Show Bookmark Suggestions", "Bookmarks", "Search Settings")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.Bookmark,
                                title = "Show Bookmark Suggestions",
                                subtitle = "Include matching local bookmarks while typing",
                                checked = settings.showBookmarkSuggestions,
                                onCheckedChange = onSetShowBookmarkSuggestions
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Clear Recent Searches", "Recent Searches", "Search Settings")) {
                            SettingsRow(
                                icon = Icons.Rounded.DeleteSweep,
                                title = "Clear Recent Searches",
                                subtitle = "Remove locally saved search queries",
                                onClick = onClearRecentSearches
                            )
                        }
                    }
                }
            }

            // AI ASSISTANT
            val showAiAssistant = matches("AI Assistant", "ChatGPT", "Copilot", "Claude", "Perplexity", "Open in New Tab", "Prefer Installed App")
            if (showAiAssistant) {
                item {
                    SettingsCategory(title = "AI ASSISTANT") {
                        if (matches("Enable AI Assistant Icon", "AI Assistant")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Enable AI Assistant Icon",
                                subtitle = "Show quick AI launcher beside the address bar",
                                checked = settings.aiAssistantEnabled,
                                onCheckedChange = onSetAiAssistantEnabled
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Default AI Assistant", "ChatGPT", "Copilot", "Claude", "Perplexity", "AI Assistant")) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeDialog = SettingsDialog.AI_PROVIDER }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AiAssistantIcon(provider = settings.aiAssistantProvider, size = 24.dp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Default AI Assistant",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${settings.aiAssistantProvider.displayName} • ${settings.aiAssistantProvider.domain}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Open Behavior", "Open in New Tab", "Open in Current Tab", "AI Assistant")) {
                            SettingsRow(
                                icon = Icons.Rounded.Tab,
                                title = "AI Open Behavior",
                                subtitle = if (settings.aiAssistantOpenInNewTab) {
                                    "Open in New Tab (preserves active page)"
                                } else {
                                    "Open in Current Tab"
                                },
                                onClick = { activeDialog = SettingsDialog.AI_OPEN_BEHAVIOR }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Prefer Installed App", "AI Assistant")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.OpenInBrowser,
                                title = "Prefer Installed App",
                                subtitle = "Use verified Android App Link if installed, otherwise open inside Lumee",
                                checked = settings.aiAssistantPreferInstalledApp,
                                onCheckedChange = onSetAiAssistantPreferInstalledApp
                            )
                        }
                    }
                }
            }

            // APPEARANCE
            val showAppearance = matches(
                "Light Theme",
                "Dark Theme",
                "Grey Theme",
                "Orange Theme",
                "Follow System",
                "Theme",
                "Toolbar Appearance",
                "Compact Toolbar",
                "Auto-Hide Top Toolbar",
                "Auto-Hide Bottom Navigation",
                "Pull-to-Refresh",
                "Auto-Hide",
                "Accent Color",
                "Appearance"
            )
            if (showAppearance) {
                item {
                    SettingsCategory(title = "APPEARANCE") {
                        if (matches("Light Theme", "Dark Theme", "Grey Theme", "Orange Theme", "Follow System", "Theme", "Appearance")) {
                            ThemeSelectorCardGrid(
                                selectedTheme = settings.themeMode,
                                onSelectTheme = onSetThemeMode
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsToggleRow(
                                icon = Icons.Rounded.Palette,
                                title = "Follow System Theme",
                                subtitle = "Automatically match system Light or Dark appearance",
                                checked = settings.themeMode == ThemeMode.SYSTEM,
                                onCheckedChange = { followSystem ->
                                    onSetThemeMode(if (followSystem) ThemeMode.SYSTEM else ThemeMode.LIGHT)
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Toolbar Appearance", "Top", "Bottom", "Appearance")) {
                            SettingsRow(
                                icon = Icons.Rounded.ViewAgenda,
                                title = "Toolbar Appearance",
                                subtitle = settings.toolbarPosition.label,
                                onClick = { activeDialog = SettingsDialog.TOOLBAR }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Compact Toolbar", "Toolbar", "Appearance")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.ViewAgenda,
                                title = "Compact Toolbar",
                                subtitle = if (settings.compactToolbar) {
                                    "Enabled • Slim AI icon & compact address bar"
                                } else {
                                    "Disabled • Standard toolbar height"
                                },
                                checked = settings.compactToolbar,
                                onCheckedChange = onSetCompactToolbar
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Auto-Hide Top Toolbar", "Auto-Hide", "Toolbar", "Appearance")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.ViewAgenda,
                                title = "Auto-Hide Top Toolbar",
                                subtitle = if (settings.autoHideTopToolbar) {
                                    "Enabled • Hide top address bar while scrolling down"
                                } else {
                                    "Disabled • Keep top toolbar always visible"
                                },
                                checked = settings.autoHideTopToolbar,
                                onCheckedChange = onSetAutoHideTopToolbar
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Auto-Hide Bottom Navigation", "Auto-Hide", "Bottom", "Navigation", "Appearance")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.ViewAgenda,
                                title = "Auto-Hide Bottom Navigation",
                                subtitle = if (settings.autoHideBottomToolbar) {
                                    "Enabled • Hide bottom navigation while scrolling down websites"
                                } else {
                                    "Disabled • Keep bottom navigation always visible"
                                },
                                checked = settings.autoHideBottomToolbar,
                                onCheckedChange = onSetAutoHideBottomToolbar
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Pull-to-Refresh", "Refresh", "Reload", "Appearance")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.Refresh,
                                title = "Pull-to-Refresh",
                                subtitle = if (settings.pullToRefreshEnabled) {
                                    "Enabled • Pull down at the top of a webpage to reload"
                                } else {
                                    "Disabled • Pull-to-Refresh gesture off"
                                },
                                checked = settings.pullToRefreshEnabled,
                                onCheckedChange = onSetPullToRefreshEnabled
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Accent Color", "Blue", "Indigo", "Teal", "Cyan", "Appearance")) {
                            SettingsRow(
                                icon = Icons.Rounded.ColorLens,
                                title = "Accent Color",
                                subtitle = settings.accentColorPreset.label,
                                onClick = { activeDialog = SettingsDialog.ACCENT_COLOR }
                            )
                        }
                    }
                }
            }

            // PRIVACY AND SECURITY
            val showPrivacy = matches("Tracking Protection", "Private Browsing", "Clear Browsing Data", "Clear Cache", "Cookie Management", "Website Permissions", "Privacy", "Security")
            if (showPrivacy) {
                item {
                    SettingsCategory(title = "PRIVACY AND SECURITY") {
                        if (matches("Tracking Protection", "Privacy", "Security")) {
                            SettingsRow(
                                icon = Icons.Rounded.Shield,
                                title = "Tracking Protection",
                                subtitle = "${settings.trackingProtectionLevel.label} • Blocks known trackers (not a full ad blocker)",
                                onClick = { activeDialog = SettingsDialog.TRACKING_PROTECTION }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Private Browsing", "Incognito", "Privacy")) {
                            SettingsRow(
                                icon = Icons.Rounded.PrivacyTip,
                                title = "Private Browsing",
                                subtitle = "Launch an isolated private session without history or cookie persistence",
                                onClick = {
                                    onOpenPrivateTab()
                                    onBack()
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Clear Browsing Data", "History", "Cookies", "Privacy")) {
                            SettingsRow(
                                icon = Icons.Rounded.DeleteSweep,
                                title = "Clear Browsing Data",
                                subtitle = "Choose history, cookies, cache, or permissions to remove",
                                onClick = { activeDialog = SettingsDialog.CLEAR_DATA }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Clear Cache", "Cache", "Privacy")) {
                            SettingsRow(
                                icon = Icons.Rounded.CleaningServices,
                                title = "Clear Cache",
                                subtitle = "Free cached images and temporary web files",
                                onClick = onClearCacheOnly
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Cookie Management", "Cookies", "Privacy")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.Cookie,
                                title = "Cookie Management",
                                subtitle = if (settings.blockThirdPartyCookies) {
                                    "Block third-party trackers & isolate cross-site cookies"
                                } else {
                                    "Allow all cookies"
                                },
                                checked = settings.blockThirdPartyCookies,
                                onCheckedChange = onSetBlockThirdPartyCookies
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Website Permissions", "Camera", "Microphone", "Location", "Privacy")) {
                            SettingsRow(
                                icon = Icons.Rounded.Security,
                                title = "Website Permissions",
                                subtitle = if (sitePermissions.isEmpty()) {
                                    "No saved site permissions"
                                } else {
                                    "${sitePermissions.size} saved permission rule(s)"
                                },
                                onClick = { activeDialog = SettingsDialog.SITE_PERMISSIONS }
                            )
                        }
                    }
                }
            }

            // DOWNLOADS
            val showDownloads = matches("Downloads", "Downloads Location", "Download Manager", "Browsing")
            if (showDownloads) {
                item {
                    SettingsCategory(title = "DOWNLOADS") {
                        SettingsRow(
                            icon = Icons.Rounded.Folder,
                            title = "Downloads Location",
                            subtitle = "${settings.downloadsLocationLabel} • View Dashboard & Speed Meter",
                            onClick = onOpenDownloads
                        )
                    }
                }
            }

            // HISTORY
            val showHistorySection = matches("History", "Browsing History", "Clear History")
            if (showHistorySection) {
                item {
                    SettingsCategory(title = "HISTORY") {
                        SettingsRow(
                            icon = Icons.Rounded.History,
                            title = "Browsing History",
                            subtitle = "View chronological history, search, or clear entries",
                            onClick = onOpenHistory
                        )
                    }
                }
            }

            // TABS
            val showTabsSection = matches("Tabs", "Tab Switcher", "Restore Tabs", "Private Tab")
            if (showTabsSection) {
                item {
                    SettingsCategory(title = "TABS") {
                        SettingsRow(
                            icon = Icons.Rounded.Tab,
                            title = "Tab Switcher",
                            subtitle = "Manage Normal and isolated Private browsing tabs",
                            onClick = onOpenTabs
                        )
                    }
                }
            }

            // ADVANCED SETTINGS
            val showBrowsing = matches("Advanced Settings", "Desktop Site", "Default Zoom", "Link Opening Preferences", "Browsing")
            if (showBrowsing) {
                item {
                    SettingsCategory(title = "ADVANCED SETTINGS") {
                        if (matches("Desktop Site", "Advanced Settings", "Browsing")) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.DesktopWindows,
                                title = "Desktop Site",
                                subtitle = "Request desktop viewport and user agent by default",
                                checked = settings.desktopModeDefault,
                                onCheckedChange = onSetDesktopModeDefault
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Default Zoom", "Zoom", "Advanced Settings", "Browsing")) {
                            SettingsRow(
                                icon = Icons.Rounded.ZoomIn,
                                title = "Default Zoom",
                                subtitle = "${settings.pageZoomPercent}%",
                                onClick = { activeDialog = SettingsDialog.PAGE_ZOOM }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Link Opening Preferences", "External", "Advanced Settings", "Browsing")) {
                            SettingsRow(
                                icon = Icons.Rounded.Link,
                                title = "Link Opening Preferences",
                                subtitle = settings.linkOpeningBehavior.label,
                                onClick = { activeDialog = SettingsDialog.LINK_BEHAVIOR }
                            )
                        }
                    }
                }
            }

            // ABOUT LUMEE
            val showAbout = matches("Application Version", "Privacy Policy", "Open-Source Licenses", "Contact Information", "About Lumee")
            if (showAbout) {
                item {
                    SettingsCategory(title = "ABOUT LUMEE") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LumeeLogoMark(size = 44.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Lumee Browser",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Your web, your way.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        if (matches("Application Version", "Lumee", "About Lumee")) {
                            SettingsRow(
                                icon = Icons.Rounded.Info,
                                title = "Application Version",
                                subtitle = "Lumee ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • Your web, your way.",
                                onClick = {}
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Privacy Policy", "About Lumee")) {
                            SettingsRow(
                                icon = Icons.Rounded.Description,
                                title = "Privacy Policy",
                                subtitle = "Local-first storage & zero telemetry",
                                onClick = { activeDialog = SettingsDialog.PRIVACY_POLICY }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Open-Source Licenses", "GeckoView", "MPL", "About Lumee")) {
                            SettingsRow(
                                icon = Icons.Rounded.Gavel,
                                title = "Open-Source Licenses",
                                subtitle = "Mozilla GeckoView (MPL-2.0), AndroidX & Kotlin (Apache-2.0)",
                                onClick = { activeDialog = SettingsDialog.OPEN_SOURCE_LICENSES }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        if (matches("Contact Information", "Support", "About Lumee")) {
                            SettingsRow(
                                icon = Icons.Rounded.Mail,
                                title = "Contact Information",
                                subtitle = "support@lumee.browser",
                                onClick = { activeDialog = SettingsDialog.CONTACT_INFO }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }
    }

    when (activeDialog) {
        SettingsDialog.SEARCH_ENGINE -> {
            SingleChoiceDialog(
                title = "Default Search Engine",
                options = SearchEngine.entries.map { it to "${it.displayName} — ${it.subtitle}" },
                selected = settings.selectedSearchEngine,
                onSelect = {
                    onSetSearchEngine(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.VISUAL_SEARCH_PROVIDER -> {
            SingleChoiceDialog(
                title = "Visual Search Provider",
                subtitle = "Images are only sent after you preview and confirm.",
                options = VisualSearchProvider.entries.map { it to "${it.displayName} — ${it.subtitle}" },
                selected = settings.visualSearchProvider,
                onSelect = {
                    onSetVisualSearchProvider(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.AI_PROVIDER -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Default AI Assistant") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiAssistantProvider.entries.forEach { provider ->
                            val selected = provider == settings.aiAssistantProvider
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        onSetAiAssistantProvider(provider)
                                        activeDialog = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AiAssistantIcon(provider = provider, size = 24.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = provider.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Text(
                                        text = provider.domain,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RadioButton(selected = selected, onClick = {
                                    onSetAiAssistantProvider(provider)
                                    activeDialog = null
                                })
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Close") }
                }
            )
        }

        SettingsDialog.AI_OPEN_BEHAVIOR -> {
            SingleChoiceDialog(
                title = "AI Assistant Open Behavior",
                options = listOf(
                    true to "Open in New Tab (preserves active page)",
                    false to "Open in Current Tab"
                ),
                selected = settings.aiAssistantOpenInNewTab,
                onSelect = {
                    onSetAiAssistantOpenInNewTab(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.HOMEPAGE -> {
            var input by remember(settings.homepageUrl) { mutableStateOf(settings.homepageUrl) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Homepage") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            label = { Text("Homepage URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(onClick = { input = BrowserSettings.LUMEE_HOME_URL }) {
                            Text("Use Lumee Home")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onSetHomepageUrl(input.trim())
                        activeDialog = null
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Cancel") }
                }
            )
        }

        SettingsDialog.STARTUP -> {
            SingleChoiceDialog(
                title = "Startup Behavior",
                options = StartupBehavior.entries.map { it to it.label },
                selected = settings.startupBehavior,
                onSelect = {
                    onSetStartupBehavior(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.NEW_TAB -> {
            SingleChoiceDialog(
                title = "New Tab Behavior",
                options = NewTabBehavior.entries.map { it to it.label },
                selected = settings.newTabBehavior,
                onSelect = {
                    onSetNewTabBehavior(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.LANGUAGE -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Application Language") },
                text = {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetLanguageTag("en")
                                    activeDialog = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = true, onClick = {
                                onSetLanguageTag("en")
                                activeDialog = null
                            })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("English (Version 1.0)")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Lumee Version 1.0 provides an English-only interface.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Close") }
                }
            )
        }

        SettingsDialog.THEME -> {
            SingleChoiceDialog(
                title = "Appearance Theme",
                options = ThemeMode.entries.map { it to it.label },
                selected = settings.themeMode,
                onSelect = {
                    onSetThemeMode(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.TOOLBAR -> {
            SingleChoiceDialog(
                title = "Toolbar Appearance",
                options = ToolbarPosition.entries.map { it to it.label },
                selected = settings.toolbarPosition,
                onSelect = {
                    onSetToolbarPosition(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.ACCENT_COLOR -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Accent Color") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentColorPreset.entries.forEach { preset ->
                            val isSelected = preset == settings.accentColorPreset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSetAccentColorPreset(preset)
                                        activeDialog = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.primaryLightHex))
                                        .then(
                                            if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                RadioButton(selected = isSelected, onClick = {
                                    onSetAccentColorPreset(preset)
                                    activeDialog = null
                                })
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Close") }
                }
            )
        }

        SettingsDialog.TRACKING_PROTECTION -> {
            SingleChoiceDialog(
                title = "Tracking Protection",
                subtitle = "Enhanced Tracking Protection blocks known trackers, cryptominers, and fingerprinters, rather than acting as a complete advertisement blocker.",
                options = TrackingProtectionLevel.entries.map { it to "${it.label} — ${it.description}" },
                selected = settings.trackingProtectionLevel,
                onSelect = {
                    onSetTrackingProtection(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.CLEAR_DATA -> {
            var clearHistory by remember { mutableStateOf(true) }
            var clearCookies by remember { mutableStateOf(true) }
            var clearCache by remember { mutableStateOf(true) }
            var clearPermissions by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Clear Browsing Data") },
                text = {
                    Column {
                        CheckRow("Browsing history", clearHistory) { clearHistory = it }
                        CheckRow("Cookies and site data", clearCookies) { clearCookies = it }
                        CheckRow("Cached images and files", clearCache) { clearCache = it }
                        CheckRow("Website permissions", clearPermissions) { clearPermissions = it }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = clearHistory || clearCookies || clearCache || clearPermissions,
                        onClick = {
                            onClearBrowsingData(clearHistory, clearCookies, clearCache, clearPermissions)
                            activeDialog = null
                        }
                    ) { Text("Clear data") }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Cancel") }
                }
            )
        }

        SettingsDialog.SITE_PERMISSIONS -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Website Permissions") },
                text = {
                    if (sitePermissions.isEmpty()) {
                        Text("No saved website permissions yet. Lumee requests permissions only when a website asks for them.")
                    } else {
                        LazyColumn(modifier = Modifier.height(260.dp)) {
                            items(sitePermissions, key = { it.id }) { perm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = perm.origin,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${perm.permissionType}: ${if (perm.granted) "Allowed" else "Blocked"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSitePermission(perm.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Revoke permission")
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (sitePermissions.isNotEmpty()) {
                        TextButton(onClick = {
                            onClearBrowsingData(false, false, false, true)
                            activeDialog = null
                        }) { Text("Clear all") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Close") }
                }
            )
        }

        SettingsDialog.PAGE_ZOOM -> {
            var sliderValue by remember(settings.pageZoomPercent) {
                mutableFloatStateOf(settings.pageZoomPercent.toFloat())
            }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Default Zoom") },
                text = {
                    Column {
                        Text(
                            text = "${sliderValue.roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            valueRange = 50f..200f,
                            steps = 14
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onSetPageZoom(sliderValue.roundToInt())
                        activeDialog = null
                    }) { Text("Apply") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        onSetPageZoom(100)
                        activeDialog = null
                    }) { Text("Reset 100%") }
                }
            )
        }

        SettingsDialog.LINK_BEHAVIOR -> {
            SingleChoiceDialog(
                title = "Link Opening Preferences",
                options = LinkOpeningBehavior.entries.map { it to it.label },
                selected = settings.linkOpeningBehavior,
                onSelect = {
                    onSetLinkOpeningBehavior(it)
                    activeDialog = null
                },
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialog.PRIVACY_POLICY -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Lumee Privacy Policy") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            "Lumee stores your shortcuts, bookmarks, browsing history, downloads, and preferences exclusively on your device using Android Room and Preferences DataStore.\n\n" +
                                "• Zero telemetry: Lumee does not collect analytics, crash telemetry, or search queries.\n" +
                                "• Search & Suggestions: Search queries and optional autocomplete suggestions are sent only to the search engine you explicitly choose.\n" +
                                "• Private Browsing: Private tabs run in isolated GeckoView private sessions. History, cookies, and tabs are never persisted to disk and are destroyed when closed.\n" +
                                "• Permissions: Sensitive Android permissions (Camera, Microphone, Location) are never pre-granted and are requested only when a website asks."
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Close") }
                }
            )
        }

        SettingsDialog.OPEN_SOURCE_LICENSES -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Open-Source Licenses") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            "Lumee uses the following open-source software:\n\n" +
                                "• Mozilla GeckoView\n" +
                                "  Licensed under the Mozilla Public License, v. 2.0 (MPL-2.0)\n" +
                                "  https://mozilla.org/MPL/2.0/\n\n" +
                                "• Jetpack Compose, Room, DataStore, Navigation, Hilt & Lifecycle\n" +
                                "  Licensed under the Apache License, Version 2.0\n\n" +
                                "• Kotlin & Kotlinx Coroutines\n" +
                                "  Licensed under the Apache License, Version 2.0"
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Close") }
                }
            )
        }

        SettingsDialog.CONTACT_INFO -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Contact Information") },
                text = {
                    Text(
                        "Lumee Browser\n" +
                            "Tagline: Your web, your way.\n" +
                            "Support Email: support@lumee.browser\n" +
                            "Engine: Mozilla GeckoView"
                    )
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("Close") }
                }
            )
        }

        null -> Unit
    }
}

@Composable
private fun ThemeSelectorCardGrid(
    selectedTheme: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit
) {
    val options = listOf(
        Triple(ThemeMode.LIGHT, Color(0xFFF8FAFD), Color(0xFF005CE6)),
        Triple(ThemeMode.DARK, Color(0xFF09101E), Color(0xFF4DA3FF)),
        Triple(ThemeMode.GREY, Color(0xFF25282E), Color(0xFFAEB9C8)),
        Triple(ThemeMode.ORANGE, Color(0xFFFFF7EF), Color(0xFFF28C28))
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Theme",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        options.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (mode, bgPreview, accentPreview) ->
                    val isSelected = selectedTheme == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectTheme(mode) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(bgPreview)
                                    .border(1.5.dp, accentPreview, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accentPreview)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    subtitle: String? = null,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
