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
    fun priority1_dialogOrSheetWinsOverSearchModeAndWebHistory() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = true,
                isAddressBarEditing = true,
                isCurrentRouteBrowser = true,
                isFullScreen = true,
                isHomePage = false,
                canGoBackInWebViewHistory = true,
                hasLiveParentTab = true
            )
        )
        assertEquals(BackNavigationAction.CLOSE_DIALOG_OR_SHEET, action)
    }

    @Test
    fun priority2_addressBarEditingExitsEditingAndKeyboardTogetherWithoutNavigatingWebBack() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isAddressBarEditing = true,
                isCurrentRouteBrowser = true,
                isFullScreen = false,
                isHomePage = false,
                canGoBackInWebViewHistory = true,
                hasLiveParentTab = false
            )
        )
        assertEquals(BackNavigationAction.EXIT_ADDRESS_EDIT_AND_KEYBOARD, action)
    }

    @Test
    fun priority3_subscreenReturnsToBrowserEvenIfTabHasHistory() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isAddressBarEditing = false,
                isCurrentRouteBrowser = false,
                isFullScreen = false,
                isHomePage = false,
                canGoBackInWebViewHistory = true
            )
        )
        assertEquals(BackNavigationAction.EXIT_SUBSCREEN_TO_BROWSER, action)
    }

    @Test
    fun priority4_fullscreenExitsBeforeWebHistoryNavigation() {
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
    fun priority5_webpageWithHistoryNavigatesBackImmediately() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                isCurrentRouteBrowser = true,
                isAddressBarEditing = false,
                isHomePage = false,
                canGoBackInWebViewHistory = true
            )
        )
        assertEquals(BackNavigationAction.NAVIGATE_WEB_BACK, action)
    }

    @Test
    fun priority6_childTabWithoutHistoryClosesBackToParentTab() {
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
    fun priority7_webpageWithoutHistoryOrParentReturnsToLumeeHome() {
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
    fun priority8_homePageWithNoOverlaysAllowsAppExit() {
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isAddressBarEditing = false,
                isCurrentRouteBrowser = true,
                isHomePage = true,
                canGoBackInWebViewHistory = true // ignored when currently on Lumee Home
            )
        )
        assertEquals(BackNavigationAction.EXIT_APP, action)
    }

    @Test
    fun imeHiddenInSearchModeExitsSearchModeOnlyAfterImeWasVisibleAndWithoutOverlays() {
        // Still opening IME -> do not prematurely exit search mode
        assertFalse(
            BackNavigationCoordinator.shouldExitSearchModeOnImeHidden(
                isSearchMode = true,
                imeWasVisibleInSearchMode = false,
                isImeVisible = false,
                hasBlockingOverlay = false
            )
        )
        // IME was open, now dismissed -> exit search mode cleanly on single Back
        assertTrue(
            BackNavigationCoordinator.shouldExitSearchModeOnImeHidden(
                isSearchMode = true,
                imeWasVisibleInSearchMode = true,
                isImeVisible = false,
                hasBlockingOverlay = false
            )
        )
        // Confirmation dialog open over search mode -> do not exit search mode behind dialog
        assertFalse(
            BackNavigationCoordinator.shouldExitSearchModeOnImeHidden(
                isSearchMode = true,
                imeWasVisibleInSearchMode = true,
                isImeVisible = false,
                hasBlockingOverlay = true
            )
        )
    }

    @Test
    fun duplicateDispatchGuardSuppressesDoubleEventsInsideWindow() {
        assertTrue(
            BackNavigationCoordinator.isDuplicateDispatch(
                lastHandledAtMs = 1_000L,
                nowMs = 1_050L,
                windowMs = 120L
            )
        )
        assertFalse(
            BackNavigationCoordinator.isDuplicateDispatch(
                lastHandledAtMs = 1_000L,
                nowMs = 1_200L,
                windowMs = 120L
            )
        )
        assertFalse(
            BackNavigationCoordinator.isDuplicateDispatch(
                lastHandledAtMs = 0L,
                nowMs = 50L,
                windowMs = 120L
            )
        )
    }
}
