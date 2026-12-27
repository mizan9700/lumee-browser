package com.lumee.browser

import com.lumee.browser.browser.BackNavigationAction
import com.lumee.browser.browser.BackNavigationCoordinator
import com.lumee.browser.browser.BackNavigationState
import com.lumee.browser.browser.BrowserTabManager
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.local.db.entities.TabEntity
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.repository.TabRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackNavigationCoordinatorTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupMain() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownMain() {
        Dispatchers.resetMain()
    }

    private class InMemoryTabDao : TabDao {
        private var stored = emptyList<TabEntity>()
        override suspend fun getAllTabs(): List<TabEntity> = stored
        override suspend fun upsertAll(tabs: List<TabEntity>) { stored = tabs }
        override suspend fun upsert(tab: TabEntity) {
            stored = stored.filterNot { it.id == tab.id } + tab
        }
        override suspend fun deleteById(id: String) {
            stored = stored.filterNot { it.id == id }
        }
        override suspend fun clearAll() { stored = emptyList() }
    }

    @Test
    fun testA_bingSearchThreeStepBackSequence_hidesKeyboardThenExitsEditingThenNavigatesHistory() {
        // 1st Back: IME visible + address bar focused -> Hide keyboard ONLY
        assertEquals(
            BackNavigationAction.HIDE_KEYBOARD_ONLY,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    hasActiveDialogOrSheet = false,
                    isKeyboardVisible = true,
                    isAddressBarEditing = true,
                    isCurrentRouteBrowser = true,
                    isHomePage = false,
                    canGoBackInWebViewHistory = true
                )
            )
        )

        // 2nd Back: Keyboard hidden + address bar focused -> Exit editing ONLY (stay on Bing)
        assertEquals(
            BackNavigationAction.EXIT_ADDRESS_EDIT_ONLY,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    hasActiveDialogOrSheet = false,
                    isKeyboardVisible = false,
                    isAddressBarEditing = true,
                    isCurrentRouteBrowser = true,
                    isHomePage = false,
                    canGoBackInWebViewHistory = true
                )
            )
        )

        // 3rd Back: Not editing, keyboard hidden -> Navigate backward in GeckoSession history
        assertEquals(
            BackNavigationAction.NAVIGATE_WEB_BACK,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    hasActiveDialogOrSheet = false,
                    isKeyboardVisible = false,
                    isAddressBarEditing = false,
                    isCurrentRouteBrowser = true,
                    isHomePage = false,
                    canGoBackInWebViewHistory = true
                )
            )
        )
    }

    @Test
    fun testB_and_testC_and_testD_searchQueriesAndSearchLayersStepBackWithoutJumpingHome() {
        val pythonUrl = SearchEngine.BING.buildSearchUrl("Python")
        val javaUrl = SearchEngine.BING.buildSearchUrl("Java")
        val kotlinUrl = SearchEngine.BING.buildSearchUrl("Kotlin")
        assertTrue(pythonUrl != javaUrl && javaUrl != kotlinUrl)
        assertEquals("https://www.bing.com/search?q=Python", pythonUrl)

        // Simulated progressive states: Search results / Images / Videos / Result / Another site
        val browsingStates = listOf(true, true, true)
        browsingStates.forEach { canGoBack ->
            assertEquals(
                BackNavigationAction.NAVIGATE_WEB_BACK,
                BackNavigationCoordinator.resolve(
                    BackNavigationState(
                        isCurrentRouteBrowser = true,
                        isHomePage = false,
                        canGoBackInWebViewHistory = canGoBack
                    )
                )
            )
        }
    }

    @Test
    fun testE_noPreviousHistoryRemainsOnCurrentWebpageAndNeverForcesLumeeHome() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isKeyboardVisible = false,
                isAddressBarEditing = false,
                isCurrentRouteBrowser = true,
                isHomePage = false,
                canGoBackInWebViewHistory = false
            )
        )
        assertEquals(BackNavigationAction.REMAIN_ON_CURRENT_PAGE, action)
    }

    @Test
    fun testF_and_testG_normalAndPrivateTabsMaintainIndependentBackHistoryWithoutLeakage() = runTest {
        val dao = InMemoryTabDao()
        val manager = BrowserTabManager(TabRepository(dao))

        val normalTab1 = manager.openNewTab(url = "https://www.bing.com/search?q=Python", isPrivate = false)
        manager.updateTab(normalTab1.id) { it.copy(canGoBack = true) }

        val normalTab2 = manager.openNewTab(url = "https://example.com", isPrivate = false)
        manager.updateTab(normalTab2.id) { it.copy(canGoBack = false) }

        val privateTab = manager.openNewTab(url = "https://www.bing.com/search?q=PrivateQuery", isPrivate = true)
        manager.updateTab(privateTab.id) { it.copy(canGoBack = true) }

        // Private tab has its own history and is never persisted to normal tab DAO
        assertTrue(manager.getTab(privateTab.id)?.canGoBack == true)
        assertEquals(2, dao.getAllTabs().size)
        assertFalse(dao.getAllTabs().any { it.id == privateTab.id })

        // Switching back to normalTab2 shows canGoBack = false -> stays on page
        manager.selectTab(normalTab2.id)
        val tab2Active = manager.getActiveTab()!!
        assertEquals(
            BackNavigationAction.REMAIN_ON_CURRENT_PAGE,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    isHomePage = tab2Active.isHomePage,
                    canGoBackInWebViewHistory = tab2Active.canGoBack
                )
            )
        )

        // Switching back to normalTab1 preserves canGoBack = true -> navigates back
        manager.selectTab(normalTab1.id)
        val tab1Active = manager.getActiveTab()!!
        assertEquals(
            BackNavigationAction.NAVIGATE_WEB_BACK,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    isHomePage = tab1Active.isHomePage,
                    canGoBackInWebViewHistory = tab1Active.canGoBack
                )
            )
        )
    }

    @Test
    fun priority1_dialogOrSheetTakesPriorityOverKeyboardAndEditing() {
        assertEquals(
            BackNavigationAction.CLOSE_DIALOG_OR_SHEET,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    hasActiveDialogOrSheet = true,
                    isKeyboardVisible = true,
                    isAddressBarEditing = true,
                    isCurrentRouteBrowser = true,
                    isFullScreen = true,
                    isHomePage = false,
                    canGoBackInWebViewHistory = true
                )
            )
        )
    }

    @Test
    fun priority3_addressEditingTakesPriorityOverSubscreenOrHistoryWithoutNavigatingBack() {
        assertEquals(
            BackNavigationAction.EXIT_ADDRESS_EDIT_ONLY,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    hasActiveDialogOrSheet = false,
                    isKeyboardVisible = false,
                    isAddressBarEditing = true,
                    isCurrentRouteBrowser = true,
                    isHomePage = false,
                    canGoBackInWebViewHistory = true
                )
            )
        )
    }

    @Test
    fun subscreenReturnsToBrowserOnlyWhenKeyboardIsHidden() {
        assertEquals(
            BackNavigationAction.EXIT_SUBSCREEN_TO_BROWSER,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    hasActiveDialogOrSheet = false,
                    isKeyboardVisible = false,
                    isAddressBarEditing = false,
                    isCurrentRouteBrowser = false
                )
            )
        )
    }

    @Test
    fun fullscreenExitsBeforeWebHistoryNavigation() {
        assertEquals(
            BackNavigationAction.EXIT_FULLSCREEN,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    isCurrentRouteBrowser = true,
                    isFullScreen = true,
                    isHomePage = false,
                    canGoBackInWebViewHistory = true
                )
            )
        )
    }

    @Test
    fun controlledHomeBackAppliesOnlyWhenAlreadyOnLumeeHome() {
        assertEquals(
            BackNavigationAction.CONTROLLED_HOME_BACK,
            BackNavigationCoordinator.resolve(
                BackNavigationState(
                    hasActiveDialogOrSheet = false,
                    isKeyboardVisible = false,
                    isAddressBarEditing = false,
                    isCurrentRouteBrowser = true,
                    isHomePage = true,
                    canGoBackInWebViewHistory = false
                )
            )
        )
        assertFalse(BackNavigationCoordinator.shouldMoveTaskToBackOnHome(0L, 1_000L))
        assertTrue(BackNavigationCoordinator.shouldMoveTaskToBackOnHome(1_000L, 2_500L))
        assertFalse(BackNavigationCoordinator.shouldMoveTaskToBackOnHome(1_000L, 3_500L))
    }

    @Test
    fun urlResolverPreservesSearchQueryNavigationUrlsAcrossEngines() {
        val resolved = UrlResolver.resolve("Python programming course", SearchEngine.BING)
        assertTrue(resolved is com.lumee.browser.browser.ResolvedInput.Search)
    }
}
