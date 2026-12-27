package com.lumee.browser.browser

/**
 * Deterministic navigation outcomes for a single Android system Back event.
 * Ordered strictly by UX priority so one Back press executes at most one clear action.
 */
enum class BackNavigationAction {
    CLOSE_DIALOG_OR_SHEET,
    EXIT_ADDRESS_EDIT_AND_KEYBOARD,
    EXIT_SUBSCREEN_TO_BROWSER,
    EXIT_FULLSCREEN,
    NAVIGATE_WEB_BACK,
    CLOSE_CHILD_TAB,
    GO_TO_LUMEE_HOME,
    EXIT_APP
}

data class BackNavigationState(
    val hasActiveDialogOrSheet: Boolean = false,
    val isAddressBarEditing: Boolean = false,
    val isCurrentRouteBrowser: Boolean = true,
    val isFullScreen: Boolean = false,
    val isHomePage: Boolean = true,
    val canGoBackInWebViewHistory: Boolean = false,
    val hasLiveParentTab: Boolean = false
)

/**
 * Centralized, pure state resolver for Android Back navigation and IME/search synchronization.
 *
 * Priority:
 * 1. Close an active dialog or bottom sheet.
 * 2. Exit address bar editing and dismiss its keyboard/suggestions.
 * 3. Return from secondary browser screens (Tabs/Bookmarks/History/Downloads/Settings) to Browser.
 * 4. Exit fullscreen web content.
 * 5. Navigate backward in GeckoView session history.
 * 6. Close a child tab to return to its same-mode parent tab.
 * 7. Return from a webpage without back history to Lumee Home.
 * 8. Allow Android system exit behavior when already on Lumee Home.
 */
object BackNavigationCoordinator {

    private const val DUPLICATE_EVENT_WINDOW_MS = 120L

    fun resolve(state: BackNavigationState): BackNavigationAction {
        return when {
            state.hasActiveDialogOrSheet -> BackNavigationAction.CLOSE_DIALOG_OR_SHEET
            state.isAddressBarEditing -> BackNavigationAction.EXIT_ADDRESS_EDIT_AND_KEYBOARD
            !state.isCurrentRouteBrowser -> BackNavigationAction.EXIT_SUBSCREEN_TO_BROWSER
            state.isFullScreen -> BackNavigationAction.EXIT_FULLSCREEN
            !state.isHomePage && state.canGoBackInWebViewHistory -> BackNavigationAction.NAVIGATE_WEB_BACK
            !state.isHomePage && state.hasLiveParentTab -> BackNavigationAction.CLOSE_CHILD_TAB
            !state.isHomePage -> BackNavigationAction.GO_TO_LUMEE_HOME
            else -> BackNavigationAction.EXIT_APP
        }
    }

    /**
     * When the soft keyboard was shown for address bar editing and then hidden by the system
     * (e.g., Android 3-button or gesture Back swallowed by IME before BackHandler runs),
     * automatically exit search mode so the user does not have to press Back a second time.
     */
    fun shouldExitSearchModeOnImeHidden(
        isSearchMode: Boolean,
        imeWasVisibleInSearchMode: Boolean,
        isImeVisible: Boolean,
        hasBlockingOverlay: Boolean
    ): Boolean {
        return isSearchMode &&
            imeWasVisibleInSearchMode &&
            !isImeVisible &&
            !hasBlockingOverlay
    }

    fun isDuplicateDispatch(
        lastHandledAtMs: Long,
        nowMs: Long,
        windowMs: Long = DUPLICATE_EVENT_WINDOW_MS
    ): Boolean {
        if (lastHandledAtMs <= 0L) return false
        val elapsed = nowMs - lastHandledAtMs
        return elapsed in 0L until windowMs
    }
}
