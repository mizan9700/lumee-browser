package com.lumee.browser.browser

import com.lumee.browser.data.model.ContextMenuPayload
import com.lumee.browser.data.model.LinkOpeningBehavior
import com.lumee.browser.data.model.SecurityLevel
import com.lumee.browser.data.repository.HistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeckoSessionManager @Inject constructor(
    private val runtimeManager: GeckoRuntimeManager,
    private val tabManager: BrowserTabManager,
    private val historyRepository: HistoryRepository,
    private val permissionManager: BrowserPermissionManager,
    private val downloadManager: BrowserDownloadManager,
    private val promptBus: BrowserPromptBus,
    private val toolbarScrollController: ToolbarScrollController,
    private val memoryProfile: DeviceMemoryProfile
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessions = ConcurrentHashMap<String, GeckoSession>()

    init {
        tabManager.onSessionCloseRequested = { tabId -> closeSession(tabId) }
        tabManager.onSessionActivateRequested = { tabId, active -> sessions[tabId]?.setActive(active) }
        tabManager.onSessionOpenRequested = { tabId -> getOrCreateSession(tabId) }
        tabManager.onToolbarShowRequested = { toolbarScrollController.forceShowAndReset() }
    }

    fun getOrCreateSession(tabId: String): GeckoSession? {
        val tab = tabManager.getTab(tabId) ?: return null
        sessions[tabId]?.let { return it }

        val sessionSettings = GeckoSessionSettings.Builder()
            .usePrivateMode(tab.isPrivate)
            .userAgentMode(
                if (tab.isDesktopMode) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            )
            .viewportMode(
                if (tab.isDesktopMode) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
                else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
            )
            .suspendMediaWhenInactive(true)
            .build()

        val session = GeckoSession(sessionSettings)
        attachDelegates(tabId, session)
        session.open(runtimeManager.runtime)

        val serialized = tabManager.savedSessionStates[tabId]
        if (!serialized.isNullOrBlank()) {
            val parsed = GeckoSession.SessionState.fromString(serialized)
            if (parsed != null) {
                session.restoreState(parsed)
            } else if (!tab.isHomePage && UrlResolver.isHttpOrHttps(tab.url)) {
                session.loadUri(tab.url)
            }
        } else if (!tab.isHomePage && tab.url.isNotBlank()) {
            session.loadUri(tab.url)
        }

        sessions[tabId] = session
        enforceBackgroundSessionBudget(activeOrNewTabId = tabId)
        return session
    }

    fun getExistingSession(tabId: String): GeckoSession? = sessions[tabId]

    fun closeSession(tabId: String) {
        sessions.remove(tabId)?.apply {
            setActive(false)
            close()
        }
    }

    /**
     * Releases excess inactive GeckoSessions when exceeding the device RAM tier budget
     * or under memory pressure while keeping the active browsing session intact and
     * preserving tab metadata/SessionState for lazy restoration.
     */
    fun enforceBackgroundSessionBudget(activeOrNewTabId: String? = tabManager.activeTabId.value) {
        val maxBg = if (memoryProfile.isCurrentlyUnderMemoryPressure()) 0
        else memoryProfile.ramTier.maxBackgroundSessions
        val bgIds = sessions.keys.filter { it != activeOrNewTabId }
        if (bgIds.size <= maxBg) return

        val orderedToClose = bgIds
            .sortedBy { id -> tabManager.getTab(id)?.lastAccessedAt ?: 0L }
            .take(bgIds.size - maxBg)

        orderedToClose.forEach { id ->
            sessions.remove(id)?.apply {
                setActive(false)
                close()
            }
        }
    }

    fun trimBackgroundSessions() {
        val activeId = tabManager.activeTabId.value
        sessions.entries.toList().forEach { (id, session) ->
            if (id != activeId) {
                session.setActive(false)
                session.close()
                sessions.remove(id)
            }
        }
    }

    fun applyDesktopMode(tabId: String, desktopMode: Boolean, reloadIfLoaded: Boolean) {
        sessions[tabId]?.let { session ->
            session.settings.userAgentMode = if (desktopMode) {
                GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            }
            session.settings.viewportMode = if (desktopMode) {
                GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.VIEWPORT_MODE_MOBILE
            }
            if (reloadIfLoaded) {
                session.reload()
            }
        }
    }

    private fun attachDelegates(tabId: String, session: GeckoSession) {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (url.isNullOrBlank()) return
                tabManager.updateTab(tabId) {
                    it.copy(
                        url = url,
                        isHomePage = false,
                        securityHost = UrlResolver.extractHost(url),
                        securityLevel = tabManager.inferSecurityLevel(url)
                    )
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                tabManager.updateTab(tabId) { it.copy(canGoBack = canGoBack) }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                tabManager.updateTab(tabId) { it.copy(canGoForward = canGoForward) }
            }

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny> {
                val uri = request.uri
                if (UrlResolver.isSafeExternalScheme(uri)) {
                    val scheme = uri.substringBefore(':', "").lowercase()
                    when (tabManager.currentSettings.linkOpeningBehavior) {
                        LinkOpeningBehavior.OPEN_IN_APP -> {
                            promptBus.emitMessage("Blocked external app link ($scheme:)")
                        }
                        LinkOpeningBehavior.ALWAYS_EXTERNAL -> {
                            if (scheme == "intent") {
                                promptBus.showPrompt(
                                    ActivePromptRequest.ExternalAppLaunch(
                                        id = UUID.randomUUID().toString(),
                                        uri = uri,
                                        scheme = scheme
                                    )
                                )
                            } else {
                                promptBus.emitExternalLaunch(uri)
                            }
                        }
                        LinkOpeningBehavior.ASK_EXTERNAL -> {
                            promptBus.showPrompt(
                                ActivePromptRequest.ExternalAppLaunch(
                                    id = UUID.randomUUID().toString(),
                                    uri = uri,
                                    scheme = scheme
                                )
                            )
                        }
                    }
                    return GeckoResult.deny()
                }
                return GeckoResult.allow()
            }

            override fun onNewSession(
                session: GeckoSession,
                uri: String
            ): GeckoResult<GeckoSession> {
                val parent = tabManager.getTab(tabId)
                val child = tabManager.openNewTab(
                    url = uri,
                    isPrivate = parent?.isPrivate ?: false,
                    select = true,
                    parentTabId = tabId
                )
                return GeckoResult.fromValue(getOrCreateSession(child.id))
            }

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError
            ): GeckoResult<String>? {
                // Never bypass TLS/SSL certificate errors.
                val message = when (error.category) {
                    WebRequestError.ERROR_CATEGORY_SECURITY ->
                        "Secure connection failed (certificate or TLS error). Lumee will not bypass certificate validation."
                    WebRequestError.ERROR_CATEGORY_NETWORK ->
                        "Unable to reach this site. Check your internet connection and try again."
                    WebRequestError.ERROR_CATEGORY_URI ->
                        "The web address could not be resolved."
                    else -> "Page failed to load (error ${error.code})."
                }
                tabManager.updateTab(tabId) {
                    it.copy(
                        isLoading = false,
                        progress = 0,
                        securityLevel = if (error.category == WebRequestError.ERROR_CATEGORY_SECURITY) {
                            SecurityLevel.ERROR
                        } else it.securityLevel,
                        errorDescription = message,
                        errorUrl = uri ?: it.url
                    )
                }
                return null
            }
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                if (tabManager.activeTabId.value == tabId) {
                    toolbarScrollController.forceShowAndReset()
                }
                tabManager.updateTab(tabId) {
                    it.copy(
                        url = url,
                        isHomePage = false,
                        isLoading = true,
                        progress = 10,
                        errorDescription = null,
                        errorUrl = null
                    )
                }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                val tab = tabManager.getTab(tabId)
                tabManager.updateTab(tabId) {
                    it.copy(isLoading = false, progress = if (success) 100 else 0)
                }
                if (tab != null && !tab.isPrivate) {
                    tabManager.persistNormalTabsAsync()
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                tabManager.updateTab(tabId) { it.copy(progress = progress) }
            }

            override fun onSecurityChange(
                session: GeckoSession,
                securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
            ) {
                val level = if (securityInfo.isSecure) {
                    SecurityLevel.SECURE_HTTPS
                } else {
                    SecurityLevel.INSECURE_HTTP
                }
                tabManager.updateTab(tabId) {
                    it.copy(
                        securityLevel = level,
                        securityHost = securityInfo.host,
                        securityIssuer = securityInfo.certificate?.issuerX500Principal?.name ?: ""
                    )
                }
            }

            override fun onSessionStateChange(
                session: GeckoSession,
                sessionState: GeckoSession.SessionState
            ) {
                val tab = tabManager.getTab(tabId) ?: return
                if (!tab.isPrivate) {
                    tabManager.savedSessionStates[tabId] = sessionState.toString()
                    tabManager.persistNormalTabsAsync()
                }
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (title.isNullOrBlank()) return
                tabManager.updateTab(tabId) { it.copy(title = title) }
            }

            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                tabManager.updateTab(tabId) { it.copy(isFullScreen = fullScreen) }
            }

            override fun onContextMenu(
                session: GeckoSession,
                screenX: Int,
                screenY: Int,
                element: GeckoSession.ContentDelegate.ContextElement
            ) {
                if (element.linkUri != null || element.srcUri != null) {
                    promptBus.showContextMenu(
                        ContextMenuPayload(
                            linkUrl = element.linkUri,
                            srcUrl = element.srcUri,
                            title = element.title,
                            altText = element.altText,
                            isImage = element.type == GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE
                        )
                    )
                }
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val isPrivate = tabManager.getTab(tabId)?.isPrivate == true
                downloadManager.enqueueFromWebResponse(response, isPrivate = isPrivate)
            }

            override fun onCloseRequest(session: GeckoSession) {
                tabManager.closeTab(tabId)
            }

            override fun onShowDynamicToolbar(session: GeckoSession) {
                if (tabManager.activeTabId.value == tabId) {
                    toolbarScrollController.showWithoutReset()
                }
            }
        }

        session.scrollDelegate = object : GeckoSession.ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                if (tabManager.activeTabId.value == tabId) {
                    toolbarScrollController.onWebScrollChanged(scrollY)
                }
            }
        }

        session.compositorScrollDelegate = object : GeckoSession.CompositorScrollDelegate {
            override fun onScrollChanged(
                session: GeckoSession,
                update: GeckoSession.ScrollPositionUpdate
            ) {
                if (tabManager.activeTabId.value == tabId) {
                    val isUser = update.source == GeckoSession.ScrollPositionUpdate.SOURCE_USER_INTERACTION
                    toolbarScrollController.onCompositorScrollChanged(
                        scrollY = update.scrollY,
                        isUserInteraction = isUser
                    )
                }
            }
        }

        session.historyDelegate = object : GeckoSession.HistoryDelegate {
            override fun onVisited(
                session: GeckoSession,
                url: String,
                lastVisitedURL: String?,
                flags: Int
            ): GeckoResult<Boolean>? {
                val tab = tabManager.getTab(tabId)
                if (tab != null && !tab.isPrivate) {
                    val isTopLevel = (flags and GeckoSession.HistoryDelegate.VISIT_TOP_LEVEL) != 0
                    if (isTopLevel) {
                        scope.launch(Dispatchers.IO) {
                            historyRepository.recordVisit(
                                title = tab.title,
                                url = url,
                                isPrivate = false
                            )
                        }
                    }
                }
                return GeckoResult.fromValue(true)
            }
        }

        session.permissionDelegate = permissionManager.createDelegate(
            tabUrlProvider = { tabManager.getTab(tabId)?.url.orEmpty() },
            tabHostProvider = { tabManager.getTab(tabId)?.securityHost.orEmpty() },
            isPrivateProvider = { tabManager.getTab(tabId)?.isPrivate == true }
        )

        session.promptDelegate = object : GeckoSession.PromptDelegate {
            override fun onAlertPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.AlertPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                promptBus.showPrompt(
                    ActivePromptRequest.Alert(
                        id = UUID.randomUUID().toString(),
                        title = prompt.title ?: "Page Alert",
                        message = prompt.message ?: "",
                        prompt = prompt,
                        result = result
                    )
                )
                return result
            }

            override fun onButtonPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ButtonPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                promptBus.showPrompt(
                    ActivePromptRequest.Confirm(
                        id = UUID.randomUUID().toString(),
                        title = prompt.title ?: "Confirm",
                        message = prompt.message ?: "",
                        positiveLabel = "OK",
                        negativeLabel = "Cancel",
                        prompt = prompt,
                        result = result
                    )
                )
                return result
            }

            override fun onTextPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.TextPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                promptBus.showPrompt(
                    ActivePromptRequest.TextInput(
                        id = UUID.randomUUID().toString(),
                        title = prompt.title ?: "Prompt",
                        message = prompt.message ?: "",
                        defaultValue = prompt.defaultValue ?: "",
                        prompt = prompt,
                        result = result
                    )
                )
                return result
            }

            override fun onAuthPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.AuthPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                promptBus.showPrompt(
                    ActivePromptRequest.HttpAuth(
                        id = UUID.randomUUID().toString(),
                        title = prompt.title ?: "Authentication Required",
                        message = prompt.message ?: "",
                        usernameOnly = false,
                        prompt = prompt,
                        result = result
                    )
                )
                return result
            }

            override fun onChoicePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ChoicePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                promptBus.showPrompt(
                    ActivePromptRequest.Choice(
                        id = UUID.randomUUID().toString(),
                        title = prompt.title ?: "Select Option",
                        message = prompt.message ?: "",
                        multiple = prompt.type == GeckoSession.PromptDelegate.ChoicePrompt.Type.MULTIPLE,
                        choices = prompt.choices.toList(),
                        prompt = prompt,
                        result = result
                    )
                )
                return result
            }

            override fun onFilePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.FilePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                promptBus.showPrompt(
                    ActivePromptRequest.FileUpload(
                        id = UUID.randomUUID().toString(),
                        mimeTypes = prompt.mimeTypes?.toList().orEmpty(),
                        allowMultiple = prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE,
                        prompt = prompt,
                        result = result
                    )
                )
                return result
            }

            override fun onPopupPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.PopupPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                promptBus.showPrompt(
                    ActivePromptRequest.Popup(
                        id = UUID.randomUUID().toString(),
                        targetUri = prompt.targetUri ?: "",
                        prompt = prompt,
                        result = result
                    )
                )
                return result
            }
        }
    }
}
