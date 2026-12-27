package com.lumee.browser.data.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

enum class VisualSearchProvider(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val webUrl: String,
    val companyName: String
) {
    BING(
        id = "bing",
        displayName = "Bing Visual Search",
        subtitle = "Visual search powered by Microsoft Bing",
        webUrl = "https://www.bing.com/visualsearch",
        companyName = "Microsoft Bing"
    ),
    GOOGLE(
        id = "google",
        displayName = "Google Lens",
        subtitle = "Visual search powered by Google Lens",
        webUrl = "https://lens.google.com/",
        companyName = "Google"
    );

    companion object {
        fun fromId(id: String?): VisualSearchProvider =
            entries.firstOrNull { it.id == id } ?: BING
    }
}

enum class ThemeMode(val id: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    GREY("grey", "Dark Grey"),
    ORANGE("orange", "Orange"),
    SYSTEM("system", "Follow system");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class AccentColorPreset(
    val id: String,
    val label: String,
    val primaryLightHex: Long,
    val containerLightHex: Long,
    val primaryDarkHex: Long,
    val containerDarkHex: Long
) {
    SOFT_BLUE("soft_blue", "Lumee Blue", 0xFF005CE6, 0xFFDCEBFF, 0xFF4DA3FF, 0xFF0F2D5C),
    ROYAL_INDIGO("indigo", "Royal Indigo", 0xFF4F46E5, 0xFFE0E7FF, 0xFF818CF8, 0xFF312E81),
    OCEAN_TEAL("teal", "Ocean Teal", 0xFF0F766E, 0xFFCCFBF1, 0xFF2DD4BF, 0xFF134E4A),
    SKY_CYAN("cyan", "Sky Cyan", 0xFF0284C7, 0xFFE0F2FE, 0xFF38BDF8, 0xFF0C4A6E);

    companion object {
        fun fromId(id: String?): AccentColorPreset =
            entries.firstOrNull { it.id == id } ?: SOFT_BLUE
    }
}

enum class ToolbarPosition(val id: String, val label: String) {
    TOP("top", "Top toolbar"),
    BOTTOM("bottom", "Bottom toolbar");

    companion object {
        fun fromId(id: String?): ToolbarPosition = entries.firstOrNull { it.id == id } ?: TOP
    }
}

enum class TrackingProtectionLevel(val id: String, val label: String, val description: String) {
    STANDARD(
        "standard",
        "Standard",
        "Blocks known cross-site trackers and cryptominers while preserving site compatibility."
    ),
    STRICT(
        "strict",
        "Strict",
        "Aggressively blocks trackers, fingerprinters, and social embeds. May affect some sites."
    ),
    OFF(
        "off",
        "Off",
        "Disables GeckoView Enhanced Tracking Protection lists."
    );

    companion object {
        fun fromId(id: String?): TrackingProtectionLevel =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class StartupBehavior(val id: String, val label: String) {
    RESTORE_TABS("restore_tabs", "Restore previous tabs"),
    OPEN_HOME("open_home", "Open Lumee Home"),
    OPEN_HOMEPAGE_URL("open_homepage", "Open custom homepage");

    companion object {
        fun fromId(id: String?): StartupBehavior =
            entries.firstOrNull { it.id == id } ?: RESTORE_TABS
    }
}

enum class NewTabBehavior(val id: String, val label: String) {
    LUMEE_HOME("lumee_home", "Lumee Home"),
    CUSTOM_HOMEPAGE("custom_homepage", "Custom homepage"),
    BLANK_PAGE("blank", "Blank page");

    companion object {
        fun fromId(id: String?): NewTabBehavior =
            entries.firstOrNull { it.id == id } ?: LUMEE_HOME
    }
}

enum class LinkOpeningBehavior(val id: String, val label: String) {
    ASK_EXTERNAL("ask_external", "Ask before opening external apps"),
    OPEN_IN_APP("open_in_app", "Keep links inside Lumee when possible"),
    ALWAYS_EXTERNAL("always_external", "Open supported app links externally");

    companion object {
        fun fromId(id: String?): LinkOpeningBehavior =
            entries.firstOrNull { it.id == id } ?: ASK_EXTERNAL
    }
}

enum class SecurityLevel {
    HOME,
    SECURE_HTTPS,
    INSECURE_HTTP,
    LOCAL_OR_ABOUT,
    ERROR
}

enum class DownloadStatus(val id: String) {
    QUEUED("queued"),
    DOWNLOADING("downloading"),
    PAUSED("paused"),
    COMPLETED("completed"),
    FAILED("failed"),
    CANCELLED("cancelled");

    companion object {
        fun fromId(id: String?): DownloadStatus = entries.firstOrNull { it.id == id } ?: FAILED
    }
}

@Immutable
data class BrowserSettings(
    val onboardingCompleted: Boolean = false,
    val selectedSearchEngine: SearchEngine = SearchEngine.BING,
    val visualSearchProvider: VisualSearchProvider = VisualSearchProvider.BING,
    val searchSuggestionsEnabled: Boolean = true,
    val showHistorySuggestions: Boolean = true,
    val showBookmarkSuggestions: Boolean = true,
    val aiAssistantEnabled: Boolean = true,
    val aiAssistantProvider: AiAssistantProvider = AiAssistantProvider.CHATGPT,
    val aiAssistantOpenInNewTab: Boolean = true,
    val aiAssistantPreferInstalledApp: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColorPreset: AccentColorPreset = AccentColorPreset.SOFT_BLUE,
    val toolbarPosition: ToolbarPosition = ToolbarPosition.TOP,
    val compactToolbar: Boolean = true,
    val autoHideTopToolbar: Boolean = true,
    val autoHideBottomToolbar: Boolean = true,
    val pullToRefreshEnabled: Boolean = true,
    val homepageUrl: String = LUMEE_HOME_URL,
    val startupBehavior: StartupBehavior = StartupBehavior.RESTORE_TABS,
    val newTabBehavior: NewTabBehavior = NewTabBehavior.LUMEE_HOME,
    val languageTag: String = "en",
    val trackingProtectionLevel: TrackingProtectionLevel = TrackingProtectionLevel.STANDARD,
    val blockThirdPartyCookies: Boolean = true,
    val desktopModeDefault: Boolean = false,
    val pageZoomPercent: Int = 100,
    val downloadsLocationLabel: String = "Downloads/Lumee",
    val linkOpeningBehavior: LinkOpeningBehavior = LinkOpeningBehavior.ASK_EXTERNAL
) {
    companion object {
        const val LUMEE_HOME_URL = "lumee://home"
    }
}

@Immutable
data class BrowserTab(
    val id: String,
    val url: String = BrowserSettings.LUMEE_HOME_URL,
    val title: String = "Lumee Home",
    val isPrivate: Boolean = false,
    val isHomePage: Boolean = true,
    val isDesktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val securityLevel: SecurityLevel = SecurityLevel.HOME,
    val securityHost: String = "",
    val securityIssuer: String = "",
    val isFullScreen: Boolean = false,
    val errorDescription: String? = null,
    val errorUrl: String? = null,
    val parentTabId: String? = null,
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val orderIndex: Int = 0,
    val previewBitmap: Bitmap? = null
)

@Immutable
data class QuickShortcut(
    val title: String,
    val url: String,
    val badge: String,
    val accentHex: Long
)

enum class SuggestionSource {
    HISTORY,
    BOOKMARK,
    RECENT_SEARCH,
    REMOTE_SUGGESTION,
    SEARCH_QUERY
}

@Immutable
data class AddressSuggestion(
    val title: String,
    val url: String,
    val source: SuggestionSource,
    val navigationInput: String = url
)

@Immutable
data class ContextMenuPayload(
    val linkUrl: String?,
    val srcUrl: String?,
    val title: String?,
    val altText: String?,
    val isImage: Boolean
)

@Immutable
data class SitePermissionRecord(
    val id: Long = 0,
    val origin: String,
    val permissionType: String,
    val granted: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)
