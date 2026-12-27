package com.lumee.browser.domain.usecase

import com.lumee.browser.browser.BrowserTabManager
import com.lumee.browser.browser.ClosedTabSnapshot
import com.lumee.browser.data.model.BrowserTab
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ManageTabsUseCase @Inject constructor(
    private val tabManager: BrowserTabManager
) {
    val tabs: StateFlow<List<BrowserTab>> get() = tabManager.tabs
    val activeTabId: StateFlow<String?> get() = tabManager.activeTabId

    fun openNewTab(url: String? = null, isPrivate: Boolean = false): BrowserTab =
        tabManager.openNewTab(url = url, isPrivate = isPrivate, select = true)

    fun selectTab(tabId: String) = tabManager.selectTab(tabId)

    fun closeTab(tabId: String) = tabManager.closeTab(tabId)

    fun closeTabForUndo(tabId: String): ClosedTabSnapshot? = tabManager.closeTabForUndo(tabId)

    fun restoreClosedTab(snapshot: ClosedTabSnapshot): Boolean = tabManager.restoreClosedTab(snapshot)

    fun duplicateTab(tabId: String, select: Boolean = false): BrowserTab? =
        tabManager.duplicateTab(tabId, select)

    fun openTabInNormalMode(tabId: String, select: Boolean = false): BrowserTab? =
        tabManager.openTabInNormalMode(tabId, select)

    fun closeOtherTabs(keepTabId: String) = tabManager.closeOtherTabs(keepTabId)

    fun closeAllTabs(privateOnly: Boolean = false) = tabManager.closeAllTabs(privateOnly)
}
