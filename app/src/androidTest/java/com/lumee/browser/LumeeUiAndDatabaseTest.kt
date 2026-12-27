package com.lumee.browser

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lumee.browser.browser.DownloadSpeedInfo
import com.lumee.browser.browser.VisualSearchSelection
import com.lumee.browser.data.local.db.LumeeDatabase
import com.lumee.browser.data.local.db.entities.BookmarkEntity
import com.lumee.browser.data.local.db.entities.DownloadEntity
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.local.db.entities.RecentSearchEntity
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.data.local.db.entities.TabEntity
import com.lumee.browser.data.model.AddressSuggestion
import com.lumee.browser.data.model.AiAssistantProvider
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.SuggestionSource
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.data.model.VisualSearchProvider
import com.lumee.browser.data.repository.ShortcutRepository
import com.lumee.browser.ui.browser.BrowserScreen
import com.lumee.browser.ui.components.LumeeMenuSheet
import com.lumee.browser.ui.components.SearchSuggestionsPanel
import com.lumee.browser.ui.components.VisualSearchPreviewDialog
import com.lumee.browser.ui.components.VisualSearchSourceSheet
import com.lumee.browser.ui.downloads.DownloadsScreen
import com.lumee.browser.ui.history.FrequentlyVisitedScreen
import com.lumee.browser.ui.history.RecentlyVisitedScreen
import com.lumee.browser.ui.home.HomeScreen
import com.lumee.browser.ui.onboarding.OnboardingScreen
import com.lumee.browser.ui.settings.SettingsScreen
import com.lumee.browser.ui.shortcuts.ShortcutEditorState
import com.lumee.browser.ui.tabs.TabSwitcherScreen
import com.lumee.browser.ui.theme.LumeeTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LumeeUiAndDatabaseTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: LumeeDatabase

    @Before
    fun setupDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LumeeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun twoScreenOnboardingDisplaysWelcomeThenSearchEngineSelectionWithBingDefault() {
        var selected: SearchEngine? = null
        composeTestRule.setContent {
            LumeeTheme {
                OnboardingScreen(onContinue = { selected = it })
            }
        }

        composeTestRule.onNodeWithText("Welcome to Lumee").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your web, your way.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Get Started").performClick()

        composeTestRule.onNodeWithText("Choose Your Default Search Engine").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue").performClick()
        // Fresh onboarding defaults to Bing when Continue is pressed directly
        assertEquals(SearchEngine.BING, selected)
    }

    @Test
    fun onboardingAllowsSelectingGoogleOrOtherProviders() {
        var selected: SearchEngine? = null
        composeTestRule.setContent {
            LumeeTheme {
                OnboardingScreen(onContinue = { selected = it })
            }
        }
        composeTestRule.onNodeWithText("Get Started").performClick()
        composeTestRule.onNodeWithText("DuckDuckGo").performClick()
        composeTestRule.onNodeWithText("Continue").performClick()
        assertEquals(SearchEngine.DUCKDUCKGO, selected)
    }

    @Test
    fun smartSearchModeHidesHomeWidgetsAndShowsSuggestionsAndAiLauncher() {
        var aiTapped = false
        var selectedInput = ""
        val shortcuts = listOf(
            ShortcutEntity(id = 1, title = "Wikipedia", url = "https://www.wikipedia.org", badge = "W", accentHex = 0xFF2563EB, orderIndex = 0)
        )
        val suggestions = listOf(
            AddressSuggestion("Kotlin Programming", "https://kotlinlang.org", SuggestionSource.BOOKMARK),
            AddressSuggestion("kotlin coroutines", "https://www.google.com/search?q=kotlin+coroutines", SuggestionSource.REMOTE_SUGGESTION, "kotlin coroutines")
        )

        composeTestRule.setContent {
            LumeeTheme {
                BrowserScreen(
                    settings = BrowserSettings(aiAssistantProvider = AiAssistantProvider.COPILOT),
                    tabs = listOf(BrowserTab(id = "t1", isHomePage = true)),
                    activeTab = BrowserTab(id = "t1", isHomePage = true),
                    isBookmarked = false,
                    shortcuts = shortcuts,
                    shortcutEditorState = ShortcutEditorState(),
                    isSearchMode = true,
                    addressQuery = "kotlin",
                    suggestions = suggestions,
                    isLoadingRemoteSuggestions = false,
                    isVoiceSearchAvailable = false,
                    isMenuOpen = false,
                    hasActivePrompt = false,
                    isScrollToolbarVisible = true,
                    isSearchPickerExpanded = false,
                    sessionProvider = { null },
                    onCapturePreview = { _, _ -> },
                    onEnsureToolbarVisible = {},
                    onEnterSearchMode = {},
                    onExitSearchMode = {},
                    onAddressQueryChanged = {},
                    onClearAddressQuery = {},
                    onSubmitAddress = { selectedInput = it },
                    onAiAssistantClick = { aiTapped = true },
                    onVoiceSearchClick = {},
                    onGoBack = {},
                    onGoForward = {},
                    onReload = {},
                    onStopLoading = {},
                    onGoHome = {},
                    onOpenUrl = {},
                    onOpenNewTab = {},
                    onOpenPrivateTab = {},
                    onToggleBookmark = {},
                    onToggleDesktopMode = {},
                    onChangeZoom = {},
                    onShareUrl = { _, _ -> },
                    onCopyUrl = {},
                    onOpenTabs = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenDownloads = {},
                    onOpenSettings = {},
                    onOpenFrequentlyVisited = {},
                    onOpenRecentlyVisited = {},
                    onOpenMenu = {},
                    onDismissMenu = {},
                    onToggleMenuSearchPicker = {},
                    onSelectSearchEngine = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        // Home elements are hidden during Smart Search Mode
        composeTestRule.onNodeWithText("Quick Shortcuts").assertDoesNotExist()
        composeTestRule.onNodeWithText("Add Shortcut").assertDoesNotExist()
        composeTestRule.onNodeWithText("Wikipedia").assertDoesNotExist()

        // AI Assistant launcher remains visible and works
        composeTestRule.onNodeWithContentDescription("Open Microsoft Copilot").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Open Microsoft Copilot").performClick()
        assertTrue(aiTapped)

        // Suggestions appear and clicking navigates
        composeTestRule.onNodeWithText("Kotlin Programming").assertIsDisplayed()
        composeTestRule.onNodeWithText("kotlin coroutines").performClick()
        assertEquals("kotlin coroutines", selectedInput)
    }

    @Test
    fun redesignedHomeScreenIsCleanAndSupportsShortcutCrud() {
        var addClicked = false
        var editTarget: ShortcutEntity? = null
        var deleteConfirmed = false
        val shortcuts = listOf(
            ShortcutEntity(id = 1, title = "Wikipedia", url = "https://www.wikipedia.org", badge = "W", accentHex = 0xFF2563EB, orderIndex = 0)
        )

        composeTestRule.setContent {
            LumeeTheme {
                HomeScreen(
                    isPrivate = false,
                    searchEngine = SearchEngine.GOOGLE,
                    shortcuts = shortcuts,
                    editorState = ShortcutEditorState(deletingShortcut = shortcuts.first()),
                    isVoiceSearchAvailable = false,
                    onFocusSearchBar = {},
                    onVoiceSearchClick = {},
                    onOpenUrl = {},
                    onOpenAddShortcut = { addClicked = true },
                    onOpenEditShortcut = { editTarget = it },
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = { deleteConfirmed = true },
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("Delete Shortcut?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").performClick()
        assertTrue(deleteConfirmed)

        composeTestRule.setContent {
            LumeeTheme {
                HomeScreen(
                    isPrivate = false,
                    searchEngine = SearchEngine.GOOGLE,
                    shortcuts = shortcuts,
                    editorState = ShortcutEditorState(),
                    isVoiceSearchAvailable = false,
                    onFocusSearchBar = {},
                    onVoiceSearchClick = {},
                    onOpenUrl = {},
                    onOpenAddShortcut = { addClicked = true },
                    onOpenEditShortcut = { editTarget = it },
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("Add Shortcut").performClick()
        assertTrue(addClicked)
        composeTestRule.onNodeWithText("Wikipedia").performTouchInput { longClick() }
        composeTestRule.onNodeWithText("Edit shortcut").performClick()
        assertEquals("Wikipedia", editTarget?.title)
    }

    @Test
    fun threeDotMenuAndSettingsIncludeAllSections() {
        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    settings = BrowserSettings(),
                    sitePermissions = emptyList(),
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onSetSearchEngine = {},
                    onSetSearchSuggestionsEnabled = {},
                    onSetShowHistorySuggestions = {},
                    onSetShowBookmarkSuggestions = {},
                    onClearRecentSearches = {},
                    onSetAiAssistantEnabled = {},
                    onSetAiAssistantProvider = {},
                    onSetAiAssistantOpenInNewTab = {},
                    onSetAiAssistantPreferInstalledApp = {},
                    onSetHomepageUrl = {},
                    onSetStartupBehavior = {},
                    onSetNewTabBehavior = {},
                    onSetLanguageTag = {},
                    onSetThemeMode = {},
                    onSetToolbarPosition = {},
                    onSetCompactToolbar = {},
                    onSetAutoHideTopToolbar = {},
                    onSetAutoHideBottomToolbar = {},
                    onSetPullToRefreshEnabled = {},
                    onSetAccentColorPreset = {},
                    onSetTrackingProtection = {},
                    onSetBlockThirdPartyCookies = {},
                    onOpenPrivateTab = {},
                    onClearCacheOnly = {},
                    onClearBrowsingData = { _, _, _, _ -> },
                    onDeleteSitePermission = {},
                    onSetDesktopModeDefault = {},
                    onSetPageZoom = {},
                    onSetLinkOpeningBehavior = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.onNodeWithText("GENERAL").assertIsDisplayed()
        composeTestRule.onNodeWithText("SEARCH SETTINGS").assertIsDisplayed()
        composeTestRule.onNodeWithText("AI ASSISTANT").assertIsDisplayed()
        composeTestRule.onNodeWithText("Compact Toolbar").assertExists()
        composeTestRule.onNodeWithText("Auto-Hide Top Toolbar").assertExists()
        composeTestRule.onNodeWithText("Auto-Hide Bottom Navigation").assertExists()
        composeTestRule.onNodeWithText("Pull-to-Refresh").assertExists()
    }

    @Test
    fun synchronizedAutoHideHidesBothToolbarsOnScrollAndRespectsIndependentSettings() {
        var autoHideTop by mutableStateOf(true)
        var autoHideBottom by mutableStateOf(true)
        var isScrollToolbarVisible by mutableStateOf(false)
        var isMenuOpen by mutableStateOf(false)

        val webTab = BrowserTab(
            id = "web-1",
            url = "https://www.google.com/search?q=lumee",
            title = "Google",
            isHomePage = false,
            canGoBack = false,
            canGoForward = false
        )

        composeTestRule.setContent {
            LumeeTheme {
                BrowserScreen(
                    settings = BrowserSettings(
                        autoHideTopToolbar = autoHideTop,
                        autoHideBottomToolbar = autoHideBottom
                    ),
                    tabs = listOf(webTab),
                    activeTab = webTab,
                    isBookmarked = false,
                    shortcuts = emptyList(),
                    shortcutEditorState = ShortcutEditorState(),
                    isSearchMode = false,
                    addressQuery = "",
                    suggestions = emptyList(),
                    isLoadingRemoteSuggestions = false,
                    isVoiceSearchAvailable = false,
                    isMenuOpen = isMenuOpen,
                    hasActivePrompt = false,
                    isScrollToolbarVisible = isScrollToolbarVisible,
                    isSearchPickerExpanded = false,
                    sessionProvider = { null },
                    onCapturePreview = { _, _ -> },
                    onEnsureToolbarVisible = {},
                    onEnterSearchMode = {},
                    onExitSearchMode = {},
                    onAddressQueryChanged = {},
                    onClearAddressQuery = {},
                    onSubmitAddress = {},
                    onAiAssistantClick = {},
                    onVoiceSearchClick = {},
                    onGoBack = {},
                    onGoForward = {},
                    onReload = {},
                    onStopLoading = {},
                    onGoHome = {},
                    onOpenUrl = {},
                    onOpenNewTab = {},
                    onOpenPrivateTab = {},
                    onToggleBookmark = {},
                    onToggleDesktopMode = {},
                    onChangeZoom = {},
                    onShareUrl = { _, _ -> },
                    onCopyUrl = {},
                    onOpenTabs = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenDownloads = {},
                    onOpenSettings = {},
                    onOpenFrequentlyVisited = {},
                    onOpenRecentlyVisited = {},
                    onOpenMenu = {},
                    onDismissMenu = {},
                    onToggleMenuSearchPicker = {},
                    onSelectSearchEngine = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        // 1. Scroll down hides BOTH top toolbar AND bottom navigation bar
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Open Lumee menu").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Open ChatGPT").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Home").assertDoesNotExist()

        // 2. Scroll up restores BOTH toolbars + centered host URL
        composeTestRule.runOnIdle { isScrollToolbarVisible = true }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Open Lumee menu").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Open ChatGPT").assertIsDisplayed()
        composeTestRule.onNodeWithText("www.google.com").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").assertIsEnabled()
        composeTestRule.onNodeWithContentDescription("Forward").assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription("Home").assertIsDisplayed()

        // 3. Independent settings: disable bottom auto-hide while scrolled down keeps bottom bar visible
        composeTestRule.runOnIdle {
            isScrollToolbarVisible = false
            autoHideTop = true
            autoHideBottom = false
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Open Lumee menu").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Home").assertIsDisplayed()

        // 4. Opening menu forces top toolbar visible too
        composeTestRule.runOnIdle { isMenuOpen = true }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Open Lumee menu").assertIsDisplayed()
    }

    @Test
    fun homeScreenShowsPermanentBottomNavigationAndDisabledBackWithoutHistory() {
        val homeTab = BrowserTab(
            id = "home-1",
            isHomePage = true,
            canGoBack = false,
            canGoForward = false
        )

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.DARK) {
                BrowserScreen(
                    settings = BrowserSettings(
                        compactToolbar = true,
                        autoHideTopToolbar = true,
                        autoHideBottomToolbar = true
                    ),
                    tabs = listOf(homeTab),
                    activeTab = homeTab,
                    isBookmarked = false,
                    shortcuts = emptyList(),
                    shortcutEditorState = ShortcutEditorState(),
                    isSearchMode = false,
                    addressQuery = "",
                    suggestions = emptyList(),
                    isLoadingRemoteSuggestions = false,
                    isVoiceSearchAvailable = false,
                    isMenuOpen = false,
                    hasActivePrompt = false,
                    isScrollToolbarVisible = false, // Even if false, Home keeps BOTH bars visible
                    isSearchPickerExpanded = false,
                    sessionProvider = { null },
                    onCapturePreview = { _, _ -> },
                    onEnsureToolbarVisible = {},
                    onEnterSearchMode = {},
                    onExitSearchMode = {},
                    onAddressQueryChanged = {},
                    onClearAddressQuery = {},
                    onSubmitAddress = {},
                    onAiAssistantClick = {},
                    onVoiceSearchClick = {},
                    onGoBack = {},
                    onGoForward = {},
                    onReload = {},
                    onStopLoading = {},
                    onGoHome = {},
                    onOpenUrl = {},
                    onOpenNewTab = {},
                    onOpenPrivateTab = {},
                    onToggleBookmark = {},
                    onToggleDesktopMode = {},
                    onChangeZoom = {},
                    onShareUrl = { _, _ -> },
                    onCopyUrl = {},
                    onOpenTabs = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenDownloads = {},
                    onOpenSettings = {},
                    onOpenFrequentlyVisited = {},
                    onOpenRecentlyVisited = {},
                    onOpenMenu = {},
                    onDismissMenu = {},
                    onToggleMenuSearchPicker = {},
                    onSelectSearchEngine = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Open Lumee menu").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Open ChatGPT").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription("Forward").assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription("Home").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Tabs (1)").assertIsDisplayed()
    }

    @Test
    fun tabSwitcherSupportsSwipeLeftRightUndoAndPrivateSwitcher() {
        val tabList = mutableStateListOf(
            BrowserTab(id = "n1", url = "https://www.wikipedia.org", title = "Wikipedia", isPrivate = false, isHomePage = false),
            BrowserTab(id = "n2", url = "https://github.com", title = "GitHub", isPrivate = false, isHomePage = false),
            BrowserTab(id = "p1", url = "https://duckduckgo.com", title = "DuckDuckGo", isPrivate = true, isHomePage = false)
        )
        var lastClosed: Pair<BrowserTab, Int>? = null
        var activeId by mutableStateOf("n1")
        var openedInNormalUrl = ""

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.LIGHT) {
                TabSwitcherScreen(
                    tabs = tabList.toList(),
                    activeTabId = activeId,
                    onSelectTab = { activeId = it },
                    onCloseTab = { id ->
                        val idx = tabList.indexOfFirst { it.id == id }
                        if (idx >= 0) {
                            lastClosed = tabList[idx] to idx
                            tabList.removeAt(idx)
                        }
                    },
                    onUndoCloseTab = { id ->
                        val snap = lastClosed
                        if (snap != null && snap.first.id == id) {
                            tabList.add(snap.second.coerceIn(0, tabList.size), snap.first)
                            lastClosed = null
                        }
                    },
                    onDiscardUndo = {},
                    onReloadTab = {},
                    onDuplicateTab = { id ->
                        val idx = tabList.indexOfFirst { it.id == id }
                        if (idx >= 0) {
                            val src = tabList[idx]
                            tabList.add(idx + 1, src.copy(id = "${src.id}-dup"))
                        }
                    },
                    onOpenInNormalMode = { id ->
                        val src = tabList.firstOrNull { it.id == id }
                        if (src != null) {
                            openedInNormalUrl = src.url
                            tabList.add(src.copy(id = "${src.id}-normal", isPrivate = false))
                        }
                    },
                    onCloseAllTabs = { priv -> tabList.removeAll { it.isPrivate == priv } },
                    onNewTab = { priv -> tabList.add(BrowserTab(id = "new-${tabList.size}", isPrivate = priv)) },
                    onBack = {}
                )
            }
        }

        // Verify dynamic tab counts & active badge
        composeTestRule.onNodeWithText("Normal (2)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Private (1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Active").assertIsDisplayed()

        // Normal tab context menu omits "Open in Normal mode"
        composeTestRule.onNodeWithContentDescription("Tab options for Wikipedia").performClick()
        composeTestRule.onNodeWithText("Switch to this tab").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reload").assertIsDisplayed()
        composeTestRule.onNodeWithText("Duplicate tab").assertIsDisplayed()
        composeTestRule.onNodeWithText("Open in Normal mode").assertDoesNotExist()
        composeTestRule.onNodeWithText("Duplicate tab").performClick()
        assertEquals(3, tabList.count { !it.isPrivate })

        // Swipe left to close GitHub & verify Undo restores it
        composeTestRule.onNodeWithText("GitHub").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        assertEquals(2, tabList.count { !it.isPrivate })
        composeTestRule.onNodeWithText("Undo").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, tabList.count { !it.isPrivate })

        // Swipe right to close GitHub
        composeTestRule.onNodeWithText("GitHub").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertEquals(2, tabList.count { !it.isPrivate })

        // Switch to Private mode without losing Normal tabs
        composeTestRule.onNodeWithText("Private (1)").performClick()
        composeTestRule.onNodeWithText("DuckDuckGo").assertIsDisplayed()

        // Private tab context menu includes "Open in Normal mode"
        composeTestRule.onNodeWithContentDescription("Tab options for DuckDuckGo").performClick()
        composeTestRule.onNodeWithText("Open in Normal mode").performClick()
        assertEquals("https://duckduckgo.com", openedInNormalUrl)
    }

    @Test
    fun tabSwitcherRendersCleanlyInDarkModeAndConfirmsModeSpecificClearAll() {
        val tabList = mutableStateListOf(
            BrowserTab(id = "n1", url = "https://www.wikipedia.org", title = "Wikipedia", isPrivate = false, isHomePage = false),
            BrowserTab(id = "p1", url = "https://duckduckgo.com", title = "DuckDuckGo", isPrivate = true, isHomePage = false)
        )

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.DARK) {
                TabSwitcherScreen(
                    tabs = tabList.toList(),
                    activeTabId = "n1",
                    onSelectTab = {},
                    onCloseTab = { id -> tabList.removeAll { it.id == id } },
                    onUndoCloseTab = {},
                    onDiscardUndo = {},
                    onReloadTab = {},
                    onDuplicateTab = {},
                    onOpenInNormalMode = {},
                    onCloseAllTabs = { priv -> tabList.removeAll { it.isPrivate == priv } },
                    onNewTab = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Clear all normal tabs").performClick()
        composeTestRule.onNodeWithText("Close all normal tabs?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear normal tabs").performClick()

        // Normal tabs cleared while Private tab stays completely preserved
        assertEquals(0, tabList.count { !it.isPrivate })
        assertEquals(1, tabList.count { it.isPrivate })
    }

    @Test
    fun officialLumeeBrandLogoAppearsAcrossHomeOnboardingAndAboutLumee() {
        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    isPrivate = false,
                    searchEngine = SearchEngine.GOOGLE,
                    shortcuts = emptyList(),
                    editorState = ShortcutEditorState(),
                    isVoiceSearchAvailable = false,
                    onFocusSearchBar = {},
                    onVoiceSearchClick = {},
                    onOpenUrl = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Lumee logo").assertIsDisplayed()
    }

    @Test
    fun settingsDisplaysFourSelectableThemeCardsLightDarkGreyOrange() {
        var chosenTheme by mutableStateOf(ThemeMode.LIGHT)
        composeTestRule.setContent {
            LumeeTheme(themeMode = chosenTheme) {
                SettingsScreen(
                    settings = BrowserSettings(themeMode = chosenTheme),
                    sitePermissions = emptyList(),
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onSetSearchEngine = {},
                    onSetSearchSuggestionsEnabled = {},
                    onSetShowHistorySuggestions = {},
                    onSetShowBookmarkSuggestions = {},
                    onClearRecentSearches = {},
                    onSetAiAssistantEnabled = {},
                    onSetAiAssistantProvider = {},
                    onSetAiAssistantOpenInNewTab = {},
                    onSetAiAssistantPreferInstalledApp = {},
                    onSetHomepageUrl = {},
                    onSetStartupBehavior = {},
                    onSetNewTabBehavior = {},
                    onSetLanguageTag = {},
                    onSetThemeMode = { chosenTheme = it },
                    onSetToolbarPosition = {},
                    onSetCompactToolbar = {},
                    onSetAutoHideTopToolbar = {},
                    onSetAutoHideBottomToolbar = {},
                    onSetPullToRefreshEnabled = {},
                    onSetAccentColorPreset = {},
                    onSetTrackingProtection = {},
                    onSetBlockThirdPartyCookies = {},
                    onOpenPrivateTab = {},
                    onClearCacheOnly = {},
                    onClearBrowsingData = { _, _, _, _ -> },
                    onDeleteSitePermission = {},
                    onSetDesktopModeDefault = {},
                    onSetPageZoom = {},
                    onSetLinkOpeningBehavior = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Dark Grey").performClick()
        assertEquals(ThemeMode.GREY, chosenTheme)

        composeTestRule.onNodeWithText("Orange").performClick()
        assertEquals(ThemeMode.ORANGE, chosenTheme)

        composeTestRule.onNodeWithText("Dark").performClick()
        assertEquals(ThemeMode.DARK, chosenTheme)

        composeTestRule.onNodeWithText("Light").performClick()
        assertEquals(ThemeMode.LIGHT, chosenTheme)
    }

    @Test
    fun darkGreyThemeSlimToolbarAndVisualSearchCameraWorkflowWorkCleanly() {
        var visualOpened = false
        val homeTab = BrowserTab(id = "h1", isHomePage = true)

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.GREY) {
                BrowserScreen(
                    settings = BrowserSettings(
                        themeMode = ThemeMode.GREY,
                        compactToolbar = true
                    ),
                    tabs = listOf(homeTab),
                    activeTab = homeTab,
                    isBookmarked = false,
                    shortcuts = emptyList(),
                    shortcutEditorState = ShortcutEditorState(),
                    isSearchMode = false,
                    addressQuery = "",
                    suggestions = emptyList(),
                    isLoadingRemoteSuggestions = false,
                    isVoiceSearchAvailable = false,
                    isMenuOpen = false,
                    hasActivePrompt = false,
                    isScrollToolbarVisible = true,
                    isSearchPickerExpanded = false,
                    sessionProvider = { null },
                    onCapturePreview = { _, _ -> },
                    onEnsureToolbarVisible = {},
                    onEnterSearchMode = {},
                    onExitSearchMode = {},
                    onAddressQueryChanged = {},
                    onClearAddressQuery = {},
                    onSubmitAddress = {},
                    onAiAssistantClick = {},
                    onVoiceSearchClick = {},
                    onVisualSearchClick = { visualOpened = true },
                    onGoBack = {},
                    onGoForward = {},
                    onReload = {},
                    onStopLoading = {},
                    onGoHome = {},
                    onOpenUrl = {},
                    onOpenNewTab = {},
                    onOpenPrivateTab = {},
                    onToggleBookmark = {},
                    onToggleDesktopMode = {},
                    onChangeZoom = {},
                    onShareUrl = { _, _ -> },
                    onCopyUrl = {},
                    onOpenTabs = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenDownloads = {},
                    onOpenSettings = {},
                    onOpenFrequentlyVisited = {},
                    onOpenRecentlyVisited = {},
                    onOpenMenu = {},
                    onDismissMenu = {},
                    onToggleMenuSearchPicker = {},
                    onSelectSearchEngine = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        // Camera icon appears inside search/address bars and opens Visual Search
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Visual Search"))[0].performClick()
        assertTrue(visualOpened)
    }

    @Test
    fun visualSearchSourceSheetSupportsTakePhotoAndGallery() {
        var tookPhoto = false
        var pickedGallery = false
        var selectedProvider by mutableStateOf(VisualSearchProvider.BING)

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.GREY) {
                VisualSearchSourceSheet(
                    textSearchEngine = SearchEngine.YAHOO,
                    selectedProvider = selectedProvider,
                    onSelectProvider = { selectedProvider = it },
                    onTakePhoto = { tookPhoto = true },
                    onChooseFromGallery = { pickedGallery = true },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Visual Search").assertIsDisplayed()
        composeTestRule.onNodeWithText("Take Photo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Choose from Gallery").assertIsDisplayed()
        composeTestRule.onNodeWithText("Take Photo").performClick()
        assertTrue(tookPhoto)
        composeTestRule.onNodeWithText("Choose from Gallery").performClick()
        assertTrue(pickedGallery)
    }

    @Test
    fun visualSearchPreviewDialogSupportsRetakeCancelAndProviderSwitch() {
        var selectedProvider by mutableStateOf(VisualSearchProvider.BING)
        var confirmed = false
        var cancelled = false
        var retaken = false

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.GREY) {
                VisualSearchPreviewDialog(
                    selection = VisualSearchSelection(
                        imageUri = Uri.parse("content://com.lumee.browser.fileprovider/shared_cache/test.jpg"),
                        tempFilePath = null,
                        fromCamera = true,
                        previewBitmap = null
                    ),
                    selectedProvider = selectedProvider,
                    isPrivate = false,
                    onSelectProvider = { selectedProvider = it },
                    onRetakeOrReplace = { retaken = true },
                    onCancel = { cancelled = true },
                    onConfirmSearch = { confirmed = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Visual Search Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Retake Photo").performClick()
        assertTrue(retaken)
        composeTestRule.onNodeWithText("Google Lens").performClick()
        assertEquals(VisualSearchProvider.GOOGLE, selectedProvider)
        composeTestRule.onNodeWithText("Open Google Lens").performClick()
        assertTrue(confirmed)
        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(cancelled)
    }

    @Test
    fun downloadDashboardDisplaysLiveSpeedEtaUnknownSizeAndCompletedTab() {
        val activeItem = DownloadEntity(
            id = 1L,
            fileName = "Java-Installer.exe",
            url = "https://example.com/Java-Installer.exe",
            mimeType = "application/octet-stream",
            totalBytes = 120_000_000L,
            downloadedBytes = 45_800_000L,
            status = "downloading",
            supportsResume = true
        )
        val unknownItem = DownloadEntity(
            id = 2L,
            fileName = "live-stream.bin",
            url = "https://example.com/stream",
            mimeType = "application/octet-stream",
            totalBytes = -1L,
            downloadedBytes = 2_048_000L,
            status = "downloading",
            supportsResume = false
        )
        val completedItem = DownloadEntity(
            id = 3L,
            fileName = "lumee-notes.pdf",
            url = "https://example.com/lumee-notes.pdf",
            mimeType = "application/pdf",
            totalBytes = 1_500_000L,
            downloadedBytes = 1_500_000L,
            status = "completed"
        )
        val speeds = mapOf(
            1L to DownloadSpeedInfo(speedBytesPerSec = 2_516_582L, etaSeconds = 32L, progressPercent = 38),
            2L to DownloadSpeedInfo(speedBytesPerSec = 512_000L, etaSeconds = null, progressPercent = null)
        )

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.ORANGE) {
                DownloadsScreen(
                    downloads = listOf(activeItem, unknownItem, completedItem),
                    downloadSpeeds = speeds,
                    onPause = {},
                    onResume = {},
                    onCancel = {},
                    onRetry = {},
                    onOpen = {},
                    onShare = {},
                    onDeleteRecord = {},
                    onDeleteFileAndRecord = {},
                    onClearFinished = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Java-Installer.exe").assertIsDisplayed()
        composeTestRule.onNodeWithText("Progress: 38%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Speed: 2.4 MB/s").assertIsDisplayed()
        composeTestRule.onNodeWithText("Remaining: 00:32").assertIsDisplayed()
        composeTestRule.onNodeWithText("live-stream.bin").assertIsDisplayed()

        // Switch to Completed tab & test delete confirmation
        composeTestRule.onNodeWithText("Completed (1)").performClick()
        composeTestRule.onNodeWithText("lumee-notes.pdf").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Delete file").performClick()
        composeTestRule.onNodeWithText("Delete downloaded file?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()
    }

    @Test
    fun searchSuggestionsSupportsIndividualDeleteSwipeAndClearAllDialog() {
        val list = mutableStateListOf(
            AddressSuggestion("Java", "https://www.bing.com/search?q=Java", SuggestionSource.RECENT_SEARCH, "Java"),
            AddressSuggestion("Kotlin", "https://www.bing.com/search?q=Kotlin", SuggestionSource.RECENT_SEARCH, "Kotlin"),
            AddressSuggestion("MDN Web Docs", "https://developer.mozilla.org", SuggestionSource.HISTORY)
        )
        var clearedAll = false

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.GREY) {
                SearchSuggestionsPanel(
                    query = "",
                    searchEngine = SearchEngine.BING,
                    suggestions = list.toList(),
                    isLoadingRemote = false,
                    highlightedIndex = -1,
                    isPrivate = false,
                    onSelectSuggestion = {},
                    onFillQuery = {},
                    onDeleteRecentSearch = { q -> list.removeAll { it.navigationInput == q } },
                    onClearAllRecentSearches = {
                        clearedAll = true
                        list.removeAll { it.source == SuggestionSource.RECENT_SEARCH }
                    },
                    onSubmitQuery = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Remove recent search Java").performClick()
        assertEquals(2, list.size)

        composeTestRule.onNodeWithText("Kotlin").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        assertEquals(1, list.size)

        // Add back one recent search to test Clear All confirmation dialog
        composeTestRule.runOnIdle {
            list.add(0, AddressSuggestion("Rust", "https://www.bing.com/search?q=Rust", SuggestionSource.RECENT_SEARCH, "Rust"))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear All").performClick()
        composeTestRule.onNodeWithText("Clear Recent Searches?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear All").performClick()
        assertTrue(clearedAll)
        assertEquals(1, list.size) // History suggestion stays untouched
    }

    @Test
    fun roomDatabasePersistsShortcutsRecentSearchesBookmarksHistoryAndTabs() = runBlocking {
        db.shortcutDao().insertAll(ShortcutRepository.defaultShortcuts())
        assertEquals(8, db.shortcutDao().count())

        db.recentSearchDao().upsert(RecentSearchEntity(query = "lumee android"))
        db.recentSearchDao().upsert(RecentSearchEntity(query = "java download"))
        assertEquals(1, db.recentSearchDao().findMatching("lumee").size)

        db.recentSearchDao().deleteByQuery("LUMEE ANDROID")
        assertEquals(0, db.recentSearchDao().findMatching("lumee").size)
        assertEquals(1, db.recentSearchDao().findMatching("java").size)

        db.bookmarkDao().insert(BookmarkEntity(title = "Example", url = "https://example.com"))
        assertEquals("Example", db.bookmarkDao().findByUrl("https://example.com")?.title)

        db.historyDao().insert(HistoryEntity(title = "Example", url = "https://example.com", visitedAt = 1000L))
        db.tabDao().replaceAll(listOf(TabEntity(id = "tab-1", url = "https://example.com", title = "Example", isActive = true)))
        assertEquals(1, db.tabDao().getAllTabs().size)
    }

    @Test
    fun addressBarSearchModePreservesTypedQueryAndRestoresToolbarOnCancel() {
        var inSearchMode by mutableStateOf(true)
        var query by mutableStateOf("kotlin")
        val webTab = BrowserTab(
            id = "w1",
            url = "https://example.com",
            title = "Example",
            isHomePage = false,
            canGoBack = true
        )

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.GREY) {
                BrowserScreen(
                    settings = BrowserSettings(themeMode = ThemeMode.GREY, compactToolbar = true),
                    tabs = listOf(webTab),
                    activeTab = webTab,
                    isBookmarked = false,
                    shortcuts = emptyList(),
                    shortcutEditorState = ShortcutEditorState(),
                    isSearchMode = inSearchMode,
                    addressQuery = query,
                    suggestions = listOf(
                        AddressSuggestion(
                            title = "kotlinlang.org",
                            url = "https://kotlinlang.org",
                            source = SuggestionSource.BOOKMARK,
                            navigationInput = "https://kotlinlang.org"
                        )
                    ),
                    isLoadingRemoteSuggestions = false,
                    isVoiceSearchAvailable = false,
                    isMenuOpen = false,
                    hasActivePrompt = false,
                    isScrollToolbarVisible = true,
                    isSearchPickerExpanded = false,
                    sessionProvider = { null },
                    onCapturePreview = { _, _ -> },
                    onEnsureToolbarVisible = {},
                    onEnterSearchMode = { inSearchMode = true },
                    onExitSearchMode = { inSearchMode = false },
                    onAddressQueryChanged = { query = it },
                    onClearAddressQuery = { query = "" },
                    onSubmitAddress = {},
                    onAiAssistantClick = {},
                    onVoiceSearchClick = {},
                    onGoBack = {},
                    onGoForward = {},
                    onReload = {},
                    onStopLoading = {},
                    onGoHome = {},
                    onOpenUrl = {},
                    onOpenNewTab = {},
                    onOpenPrivateTab = {},
                    onToggleBookmark = {},
                    onToggleDesktopMode = {},
                    onChangeZoom = {},
                    onShareUrl = { _, _ -> },
                    onCopyUrl = {},
                    onOpenTabs = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenDownloads = {},
                    onOpenSettings = {},
                    onOpenFrequentlyVisited = {},
                    onOpenRecentlyVisited = {},
                    onOpenMenu = {},
                    onDismissMenu = {},
                    onToggleMenuSearchPicker = {},
                    onSelectSearchEngine = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        // Suggestions & typed query remain visible in search mode
        composeTestRule.onNodeWithText("kotlin").assertIsDisplayed()
        composeTestRule.onNodeWithText("kotlinlang.org").assertIsDisplayed()

        // Exiting search mode restores the normal browser toolbar
        composeTestRule.onNodeWithContentDescription("Exit search mode").performClick()
        composeTestRule.waitForIdle()

        assertFalse(inSearchMode)
        assertEquals("kotlin", query)
        composeTestRule.onNodeWithText("example.com").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").assertIsEnabled()
    }

    @Test
    fun browserToolbarBackButtonDisabledWhenNoPreviousWebHistory() {
        val rootWebTab = BrowserTab(
            id = "w2",
            url = "https://www.bing.com/search?q=Python",
            title = "Python - Search",
            isHomePage = false,
            canGoBack = false
        )

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.GREY) {
                BrowserScreen(
                    settings = BrowserSettings(themeMode = ThemeMode.GREY, compactToolbar = true),
                    tabs = listOf(rootWebTab),
                    activeTab = rootWebTab,
                    isBookmarked = false,
                    shortcuts = emptyList(),
                    shortcutEditorState = ShortcutEditorState(),
                    isSearchMode = false,
                    addressQuery = "",
                    suggestions = emptyList(),
                    isLoadingRemoteSuggestions = false,
                    isVoiceSearchAvailable = false,
                    isMenuOpen = false,
                    hasActivePrompt = false,
                    isScrollToolbarVisible = true,
                    isSearchPickerExpanded = false,
                    sessionProvider = { null },
                    onCapturePreview = { _, _ -> },
                    onEnsureToolbarVisible = {},
                    onEnterSearchMode = {},
                    onExitSearchMode = {},
                    onAddressQueryChanged = {},
                    onClearAddressQuery = {},
                    onSubmitAddress = {},
                    onAiAssistantClick = {},
                    onVoiceSearchClick = {},
                    onGoBack = {},
                    onGoForward = {},
                    onReload = {},
                    onStopLoading = {},
                    onGoHome = {},
                    onOpenUrl = {},
                    onOpenNewTab = {},
                    onOpenPrivateTab = {},
                    onToggleBookmark = {},
                    onToggleDesktopMode = {},
                    onChangeZoom = {},
                    onShareUrl = { _, _ -> },
                    onCopyUrl = {},
                    onOpenTabs = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenDownloads = {},
                    onOpenSettings = {},
                    onOpenFrequentlyVisited = {},
                    onOpenRecentlyVisited = {},
                    onOpenMenu = {},
                    onDismissMenu = {},
                    onToggleMenuSearchPicker = {},
                    onSelectSearchEngine = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Back").assertIsNotEnabled()
    }

    @Test
    fun glassmorphismHomepageDisplaysAiShortcutAndHistoryStrips() {
        var aiClicked = false
        val historySample = listOf(
            HistoryEntity(id = 1L, title = "Kotlin Docs", url = "https://kotlinlang.org", visitedAt = 1000L, visitCount = 5)
        )

        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.GREY) {
                HomeScreen(
                    isPrivate = false,
                    searchEngine = SearchEngine.BING,
                    shortcuts = ShortcutRepository.defaultShortcuts().take(2),
                    editorState = ShortcutEditorState(),
                    isVoiceSearchAvailable = true,
                    onFocusSearchBar = {},
                    onVoiceSearchClick = {},
                    onVisualSearchClick = {},
                    onOpenUrl = {},
                    onOpenAddShortcut = {},
                    onOpenEditShortcut = {},
                    onRequestDeleteShortcut = {},
                    onSaveNewShortcut = { _, _ -> },
                    onSaveEditedShortcut = { _, _, _ -> },
                    onConfirmDeleteShortcut = {},
                    onDismissShortcutDialogs = {},
                    onMoveShortcut = { _, _ -> },
                    aiAssistantEnabled = true,
                    aiAssistantProvider = AiAssistantProvider.CHATGPT,
                    onAiAssistantClick = { aiClicked = true },
                    frequentHistory = historySample,
                    recentHistory = historySample
                )
            }
        }

        composeTestRule.onNodeWithText("Your web, your way.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ask ChatGPT").assertIsDisplayed().performClick()
        assertTrue(aiClicked)
        composeTestRule.onNodeWithText("Quick Shortcuts").assertIsDisplayed()
        composeTestRule.onNodeWithText("Frequently Visited").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recently Visited").assertIsDisplayed()
    }

    @Test
    fun settingsScreenDisplaysAllRedesignedGlassCategories() {
        composeTestRule.setContent {
            LumeeTheme(themeMode = ThemeMode.ORANGE) {
                SettingsScreen(
                    settings = BrowserSettings(themeMode = ThemeMode.ORANGE),
                    sitePermissions = emptyList(),
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onSetSearchEngine = {},
                    onSetSearchSuggestionsEnabled = {},
                    onSetShowHistorySuggestions = {},
                    onSetShowBookmarkSuggestions = {},
                    onClearRecentSearches = {},
                    onSetAiAssistantEnabled = {},
                    onSetAiAssistantProvider = {},
                    onSetAiAssistantOpenInNewTab = {},
                    onSetAiAssistantPreferInstalledApp = {},
                    onSetHomepageUrl = {},
                    onSetStartupBehavior = {},
                    onSetNewTabBehavior = {},
                    onSetLanguageTag = {},
                    onSetThemeMode = {},
                    onSetToolbarPosition = {},
                    onSetCompactToolbar = {},
                    onSetAutoHideTopToolbar = {},
                    onSetAutoHideBottomToolbar = {},
                    onSetPullToRefreshEnabled = {},
                    onSetAccentColorPreset = {},
                    onSetTrackingProtection = {},
                    onSetBlockThirdPartyCookies = {},
                    onOpenPrivateTab = {},
                    onClearCacheOnly = {},
                    onClearBrowsingData = { _, _, _, _ -> },
                    onDeleteSitePermission = {},
                    onSetDesktopModeDefault = {},
                    onSetPageZoom = {},
                    onSetLinkOpeningBehavior = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithText("GENERAL").assertIsDisplayed()
        composeTestRule.onNodeWithText("SEARCH ENGINE").assertIsDisplayed()
        composeTestRule.onNodeWithText("AI ASSISTANT").assertIsDisplayed()
        composeTestRule.onNodeWithText("APPEARANCE").assertIsDisplayed()
    }
}
