package com.lumee.browser

import com.lumee.browser.browser.BackNavigationAction
import com.lumee.browser.browser.BackNavigationCoordinator
import com.lumee.browser.browser.BackNavigationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackNavigationCoordinatorTest {

    @Test
    fun scenarioA_firstBackWithKeyboardVisibleHidesKeyboardOnlyPreservingEditingAndSuggestions() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isKeyboardVisible = true,
                isAddressBarEditing = true,
                isCurrentRouteBrowser = true,
                isHomePage = false,
                canGoBackInWebViewHistory = true,
                hasLiveParentTab = true
            )
        )
        assertEquals(BackNavigationAction.HIDE_KEYBOARD_ONLY, action)
    }

    @Test
    fun scenarioA2_and_scenarioB_editingWithKeyboardHiddenExitsEditingAndNavigatesBack() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isKeyboardVisible = false,
                isAddressBarEditing = true,
                isCurrentRouteBrowser = true,
                isHomePage = false,
                canGoBackInWebViewHistory = true
            )
        )
        assertEquals(BackNavigationAction.EXIT_ADDRESS_EDIT_AND_NAVIGATE_BACK, action)
    }

    @Test
    fun priority1_dialogOrSheetTakesPriorityEvenOverOpenKeyboard() {
        val action = BackNavigationCoordinator.resolve(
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
        assertEquals(BackNavigationAction.CLOSE_DIALOG_OR_SHEET, action)
    }

    @Test
    fun priority3_subscreenClosesToBrowserAfterKeyboardIsHidden() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isKeyboardVisible = false,
                isAddressBarEditing = false,
                isCurrentRouteBrowser = false,
                isHomePage = false,
                canGoBackInWebViewHistory = true
            )
        )
        assertEquals(BackNavigationAction.EXIT_SUBSCREEN_TO_BROWSER, action)
    }

    @Test
    fun scenarioC_normalWebpageBrowsingNavigatesBackOnePage() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isKeyboardVisible = false,
                isAddressBarEditing = false,
                isCurrentRouteBrowser = true,
                isHomePage = false,
                canGoBackInWebViewHistory = true
            )
        )
        assertEquals(BackNavigationAction.NAVIGATE_WEB_BACK, action)
    }

    @Test
    fun fullscreenExitsBeforeWebHistoryNavigation() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                isCurrentRouteBrowser = true,
                isFullScreen = true,
                isHomePage = false,
                canGoBackInWebViewHistory = true
            )
        )
        assertEquals(BackNavigationAction.EXIT_FULLSCREEN, action)
    }

    @Test
    fun childTabWithoutHistoryClosesBackToSameModeParent() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                isCurrentRouteBrowser = true,
                isHomePage = false,
                canGoBackInWebViewHistory = false,
                hasLiveParentTab = true
            )
        )
        assertEquals(BackNavigationAction.CLOSE_CHILD_TAB, action)
    }

    @Test
    fun webpageWithoutHistoryOrParentReturnsToLumeeHome() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                isCurrentRouteBrowser = true,
                isHomePage = false,
                canGoBackInWebViewHistory = false,
                hasLiveParentTab = false
            )
        )
        assertEquals(BackNavigationAction.GO_TO_LUMEE_HOME, action)
    }

    @Test
    fun scenarioD_lumeeHomeFollowsControlledBackBehaviorNeverImmediateExit() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isKeyboardVisible = false,
                isAddressBarEditing = false,
                isCurrentRouteBrowser = true,
                isHomePage = true,
                canGoBackInWebViewHistory = true
            )
        )
        assertEquals(BackNavigationAction.CONTROLLED_HOME_BACK, action)

        // First Back on Home does not move task to back
        assertFalse(BackNavigationCoordinator.shouldMoveTaskToBackOnHome(0L, 1_000L))
        // Second Back within 2s moves task to background cleanly without terminating
        assertTrue(BackNavigationCoordinator.shouldMoveTaskToBackOnHome(1_000L, 2_200L))
        // Second Back after 2s expiry resets confirmation and stays in app
        assertFalse(BackNavigationCoordinator.shouldMoveTaskToBackOnHome(1_000L, 3_500L))
    }
}
