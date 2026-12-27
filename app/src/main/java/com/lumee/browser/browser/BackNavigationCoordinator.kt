package com.lumee.browser.browser

/**
 * Deterministic navigation outcomes for an Android system Back press.
 *
 * Strictly prioritizes IME dismissal before exiting address-bar editing so:
 * - First Back while keyboard is open dismisses ONLY the keyboard, preserving editing + text + suggestions.
 * - Second Back (or First Back when keyboard is already hidden) exits editing and navigates back if history exists.
 */
enum class BackNavigationAction {
    CLOSE_DIALOG_OR_SHEET,
    HIDE_KEYBOARD_ONLY,
    EXIT_SUBSCREEN_TO_BROWSER,
    EXIT_ADDRESS_EDIT_AND_NAVIGATE_BACK,
    EXIT_FULLSCREEN,
    NAVIGATE_WEB_BACK,
    CLOSE_CHILD_TAB,
    GO_TO_LUMEE_HOME,
    CONTROLLED_HOME_BACK
}

data class BackNavigationState(
    val hasActiveDialogOrSheet: Boolean = false,
    val isKeyboardVisible: Boolean = false,
    val isAddressBarEditing: Boolean = false,
    val isCurrentRouteBrowser: Boolean = true,
    val isFullScreen: Boolean = false,
    val isHomePage: Boolean = true,
    val canGoBackInWebViewHistory: Boolean = false,
    val hasLiveParentTab: Boolean = false
)

object BackNavigationCoordinator {

    const val HOME_EXIT_CONFIRM_WINDOW_MS = 2_000L

    fun resolve(state: BackNavigationState): BackNavigationAction {
        return when {
            state.hasActiveDialogOrSheet -> BackNavigationAction.CLOSE_DIALOG_OR_SHEET
            state.isKeyboardVisible -> BackNavigationAction.HIDE_KEYBOARD_ONLY
            !state.isCurrentRouteBrowser -> BackNavigationAction.EXIT_SUBSCREEN_TO_BROWSER
            state.isAddressBarEditing -> BackNavigationAction.EXIT_ADDRESS_EDIT_AND_NAVIGATE_BACK
            state.isFullScreen -> BackNavigationAction.EXIT_FULLSCREEN
            !state.isHomePage && state.canGoBackInWebViewHistory -> BackNavigationAction.NAVIGATE_WEB_BACK
            !state.isHomePage && state.hasLiveParentTab -> BackNavigationAction.CLOSE_CHILD_TAB
            !state.isHomePage -> BackNavigationAction.GO_TO_LUMEE_HOME
            else -> BackNavigationAction.CONTROLLED_HOME_BACK
        }
    }

    /**
     * Controlled Home Back behavior: a first press prompts confirmation so the app never
     * terminates on a stray Back press; a second press within [confirmWindowMs] moves the
     * task cleanly to the background while preserving tabs and GeckoRuntime.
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
