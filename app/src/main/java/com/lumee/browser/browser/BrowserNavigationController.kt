package com.lumee.browser.browser

import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.SecurityLevel
import com.lumee.browser.domain.usecase.ResolveNavigationInputUseCase
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrowserNavigationController @Inject constructor(
    private val tabManager: BrowserTabManager,
    private val sessionManager: GeckoSessionManager,
    private val runtimeManager: GeckoRuntimeManager,
    private val promptBus: BrowserPromptBus,
    private val toolbarScrollController: ToolbarScrollController,
    private val resolveNavigationInput: ResolveNavigationInputUseCase
) {
    fun updateSettings(settings: BrowserSettings) {
        tabManager.currentSettings = settings
        runtimeManager.applySettings(settings)
    }

    fun loadInputInActiveTab(rawInput: String): ResolvedInput {
        val active = tabManager.getActiveTab() ?: tabManager.openNewTab()
        val resolved = resolveNavigationInput(rawInput, tabManager.currentSettings.selectedSearchEngine)
        when (resolved) {
            is ResolvedInput.Home -> goHome(active.id)
            is ResolvedInput.LoadUrl -> loadUrlInTab(active.id, resolved.url)
            is ResolvedInput.Search -> loadUrlInTab(active.id, resolved.searchUrl)
            is ResolvedInput.ExternalScheme -> {
                promptBus.showPrompt(
                    ActivePromptRequest.ExternalAppLaunch(
                        id = UUID.randomUUID().toString(),
                        uri = resolved.uri,
                        scheme = resolved.scheme
                    )
                )
            }
        }
        return resolved
    }

    fun loadUrlInTab(tabId: String, url: String) {
        val tab = tabManager.getTab(tabId) ?: return
        toolbarScrollController.forceShowAndReset()
        if (url == BrowserSettings.LUMEE_HOME_URL) {
            goHome(tabId)
            return
        }
        tabManager.updateTab(tabId) {
            it.copy(
                url = url,
                isHomePage = false,
                isLoading = true,
                progress = 10,
                errorDescription = null,
                errorUrl = null,
                securityLevel = tabManager.inferSecurityLevel(url),
                securityHost = UrlResolver.extractHost(url)
            )
        }
        val session = sessionManager.getOrCreateSession(tabId)
        session?.loadUri(url)
        if (!tab.isPrivate) {
            tabManager.persistNormalTabsAsync()
        }
    }

    fun goHome(tabId: String) {
        val tab = tabManager.getTab(tabId) ?: return
        toolbarScrollController.forceShowAndReset()
        sessionManager.getExistingSession(tabId)?.stop()
        tabManager.updateTab(tabId) {
            it.copy(
                url = BrowserSettings.LUMEE_HOME_URL,
                title = if (it.isPrivate) "Private Tab" else "Lumee Home",
                isHomePage = true,
                isLoading = false,
                progress = 0,
                errorDescription = null,
                errorUrl = null,
                securityLevel = SecurityLevel.HOME,
                securityHost = "",
                securityIssuer = ""
            )
        }
        if (!tab.isPrivate) {
            tabManager.persistNormalTabsAsync()
        }
    }

    fun goBack(tabId: String) {
        val tab = tabManager.getTab(tabId) ?: return
        if (tab.isHomePage) return
        if (tab.canGoBack) {
            sessionManager.getExistingSession(tabId)?.goBack()
        } else {
            goHome(tabId)
        }
    }

    fun goForward(tabId: String) {
        val tab = tabManager.getTab(tabId) ?: return
        if (tab.isHomePage) {
            if (tab.canGoForward) {
                tabManager.updateTab(tabId) { it.copy(isHomePage = false) }
                sessionManager.getExistingSession(tabId)?.goForward()
            }
        } else if (tab.canGoForward) {
            sessionManager.getExistingSession(tabId)?.goForward()
        }
    }

    fun reload(tabId: String) {
        val tab = tabManager.getTab(tabId) ?: return
        if (tab.isHomePage) return
        tabManager.updateTab(tabId) { it.copy(errorDescription = null, isLoading = true) }
        sessionManager.getExistingSession(tabId)?.reload()
    }

    fun stopLoading(tabId: String) {
        sessionManager.getExistingSession(tabId)?.stop()
        tabManager.updateTab(tabId) { it.copy(isLoading = false, progress = 0) }
    }

    fun toggleDesktopMode(tabId: String) {
        val tab = tabManager.getTab(tabId) ?: return
        val next = !tab.isDesktopMode
        tabManager.updateTab(tabId) { it.copy(isDesktopMode = next) }
        sessionManager.applyDesktopMode(tabId, desktopMode = next, reloadIfLoaded = !tab.isHomePage)
        if (!tab.isPrivate) {
            tabManager.persistNormalTabsAsync()
        }
    }

    fun exitFullScreen(tabId: String) {
        sessionManager.getExistingSession(tabId)?.exitFullScreen()
        tabManager.updateTab(tabId) { it.copy(isFullScreen = false) }
    }

    fun hasSameModeLiveParentTab(tabId: String): Boolean {
        val active = tabManager.getTab(tabId) ?: return false
        val parentId = active.parentTabId ?: return false
        val parent = tabManager.getTab(parentId) ?: return false
        return parent.isPrivate == active.isPrivate
    }

    fun navigateBackAfterEditing(): Boolean {
        val active = tabManager.getActiveTab() ?: return false
        if (active.isFullScreen) {
            exitFullScreen(active.id)
            return true
        }
        if (!active.isHomePage) {
            if (active.canGoBack) {
                goBack(active.id)
            } else {
                goHome(active.id)
            }
            return true
        }
        return false
    }

    fun handleAndroidBackPressed(): Boolean {
        if (promptBus.activePrompt.value != null) {
            promptBus.dismissPrompt()
            return true
        }
        if (promptBus.contextMenu.value != null) {
            promptBus.dismissContextMenu()
            return true
        }
        val active = tabManager.getActiveTab() ?: return false
        val action = BackNavigationCoordinator.resolve(
            BackNavigationState(
                hasActiveDialogOrSheet = false,
                isAddressBarEditing = false,
                isCurrentRouteBrowser = true,
                isFullScreen = active.isFullScreen,
                isHomePage = active.isHomePage,
                canGoBackInWebViewHistory = active.canGoBack,
                hasLiveParentTab = hasSameModeLiveParentTab(active.id)
            )
        )
        return when (action) {
            BackNavigationAction.EXIT_FULLSCREEN -> {
                exitFullScreen(active.id)
                true
            }
            BackNavigationAction.NAVIGATE_WEB_BACK -> {
                goBack(active.id)
                true
            }
            BackNavigationAction.CLOSE_CHILD_TAB -> {
                tabManager.closeTab(active.id)
                true
            }
            BackNavigationAction.GO_TO_LUMEE_HOME -> {
                goHome(active.id)
                true
            }
            else -> false
        }
    }
}
