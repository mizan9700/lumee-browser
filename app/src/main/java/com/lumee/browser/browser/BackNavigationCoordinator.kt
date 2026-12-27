package com.lumee.browser.browser

/**
 * Deterministic navigation outcomes for an Android system Back press.
 *
 * Strictly enforces:
 * 1. Dialogs / bottom sheets
 * 2. Hide soft keyboard (IME) only — preserves address editing, query, suggestions, and webpage
 * 3. Exit address bar editing only — closes suggestions and restores toolbar while keeping webpage
 * 4. Secondary app screens -> Browser
 * 5. Exit fullscreen web content
 * 6. GeckoSession backward history step (searches, search result layers, visited sites)
 * 7. Stay on current webpage when GeckoView has no previous entry (never force Lumee Home)
 * 8. Controlled task-backgrounding only when already on Lumee Home
 */
enum class BackNavigationAction {
    CLOSE_DIALOG_OR_SHEET,
    HIDE_KEYBOARD_ONLY,
    EXIT_ADDRESS_EDIT_ONLY,
    EXIT_SUBSCREEN_TO_BROWSER,
    EXIT_FULLSCREEN,
    NAVIGATE_WEB_BACK,
    REMAIN_ON_CURRENT_PAGE,
    CONTROLLED_HOME_BACK
}

data class BackNavigationState(
    val hasActiveDialogOrSheet: Boolean = false,
    val isKeyboardVisible: Boolean = false,
    val isAddressBarEditing: Boolean = false,
    val isCurrentRouteBrowser: Boolean = true,
    val isFullScreen: Boolean = false,
    val isHomePage: Boolean = true,
    val canGoBackInWebViewHistory: Boolean = false
)

object BackNavigationCoordinator {

    const val HOME_EXIT_CONFIRM_WINDOW_MS = 2_000L

    fun resolve(state: BackNavigationState): BackNavigationAction {
        return when {
            state.hasActiveDialogOrSheet -> BackNavigationAction.CLOSE_DIALOG_OR_SHEET
            state.isKeyboardVisible -> BackNavigationAction.HIDE_KEYBOARD_ONLY
            state.isAddressBarEditing -> BackNavigationAction.EXIT_ADDRESS_EDIT_ONLY
            !state.isCurrentRouteBrowser -> BackNavigationAction.EXIT_SUBSCREEN_TO_BROWSER
            state.isFullScreen -> BackNavigationAction.EXIT_FULLSCREEN
            !state.isHomePage && state.canGoBackInWebViewHistory -> BackNavigationAction.NAVIGATE_WEB_BACK
            !state.isHomePage -> BackNavigationAction.REMAIN_ON_CURRENT_PAGE
            else -> BackNavigationAction.CONTROLLED_HOME_BACK
        }
    }

    /**
     * Controlled Home Back behavior: only applies when already on Lumee Home.
     * First Back shows a brief prompt; second Back within [confirmWindowMs] moves
     * the task cleanly to the background without destroying tabs or GeckoRuntime.
     */
    fun shouldMoveTaskToBackOnHome(
        lastHomeBackConfirmAtMs: Long,
        nowMs: Long,
        confirmWindowMs: Long = HOME_EXIT_CONFIRM_WINDOW_MS
    ): Boolean {
        if (lastHomeBackConfirmAtMs <= 0L) return false
        val elapsed = nowMs - lastHomeBackConfirmAtMs
        return elapsed in 0L..confirmWindowMs
    }
}
