package com.lumee.browser.browser

import android.graphics.Bitmap
import com.lumee.browser.data.local.db.entities.TabEntity
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.BrowserTab
import com.lumee.browser.data.model.NewTabBehavior
import com.lumee.browser.data.model.SecurityLevel
import com.lumee.browser.data.model.StartupBehavior
import com.lumee.browser.data.repository.TabRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class ClosedTabSnapshot(
    val tab: BrowserTab,
    val index: Int,
    val wasActive: Boolean,
    val normalSessionStateJson: String?,
    val fallbackHomeTabId: String? = null
)

@Singleton
class BrowserTabManager @Inject constructor(
    private val tabRepository: TabRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    val savedSessionStates = ConcurrentHashMap<String, String>()

    @Volatile
    var currentSettings: BrowserSettings = BrowserSettings()

    private var initialized = false
    internal var onSessionCloseRequested: ((String) -> Unit)? = null
    internal var onSessionActivateRequested: ((String, Boolean) -> Unit)? = null
    internal var onSessionOpenRequested: ((String) -> Unit)? = null
    internal var onToolbarShowRequested: (() -> Unit)? = null
    internal var onPrivateTabsCleared: (() -> Unit)? = null

    suspend fun initializeTabs(settings: BrowserSettings, initialExternalUrl: String? = null) {
        if (initialized) {
            if (!initialExternalUrl.isNullOrBlank()) {
                openNewTab(url = initialExternalUrl, isPrivate = false, select = true)
            }
            return
        }
        initialized = true
        currentSettings = settings

        val restoredEntities = if (settings.startupBehavior == StartupBehavior.RESTORE_TABS) {
            tabRepository.loadSavedTabs()
        } else {
            emptyList()
        }

        if (restoredEntities.isNotEmpty()) {
            val restoredTabs = restoredEntities.mapIndexed { idx, entity ->
                entity.sessionStateJson?.let { savedSessionStates[entity.id] = it }
                BrowserTab(
                    id = entity.id,
                    url = entity.url,
                    title = entity.title,
                    isPrivate = false,
                    isHomePage = entity.isHomePage,
                    isDesktopMode = entity.isDesktopMode,
                    securityLevel = if (entity.isHomePage) SecurityLevel.HOME else inferSecurityLevel(entity.url),
                    securityHost = UrlResolver.extractHost(entity.url),
                    lastAccessedAt = entity.lastAccessedAt,
                    orderIndex = idx
                )
            }
            _tabs.value = restoredTabs
            val active = restoredEntities.firstOrNull { it.isActive }?.id ?: restoredTabs.first().id
            _activeTabId.value = active
        } else {
            val initialUrl = when (settings.startupBehavior) {
                StartupBehavior.OPEN_HOMEPAGE_URL -> settings.homepageUrl
                else -> BrowserSettings.LUMEE_HOME_URL
            }
            createTabInternal(
                url = initialUrl,
                isPrivate = false,
                select = true,
                parentTabId = null
            )
        }

        if (!initialExternalUrl.isNullOrBlank()) {
            openNewTab(url = initialExternalUrl, isPrivate = false, select = true)
        }
    }

    fun getTab(tabId: String): BrowserTab? = _tabs.value.firstOrNull { it.id == tabId }

    fun getActiveTab(): BrowserTab? {
        val id = _activeTabId.value ?: return _tabs.value.firstOrNull()
        return _tabs.value.firstOrNull { it.id == id } ?: _tabs.value.firstOrNull()
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.none { it.id == tabId }) return
        val prevId = _activeTabId.value
        if (prevId != null && prevId != tabId) {
            onSessionActivateRequested?.invoke(prevId, false)
        }
        _activeTabId.value = tabId
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) it.copy(lastAccessedAt = System.currentTimeMillis()) else it
            }
        }
        onSessionActivateRequested?.invoke(tabId, true)
        onToolbarShowRequested?.invoke()
        persistNormalTabsAsync()
    }

    fun openNewTab(
        url: String? = null,
        isPrivate: Boolean = false,
        select: Boolean = true,
        parentTabId: String? = null
    ): BrowserTab {
        val targetUrl = url ?: when (currentSettings.newTabBehavior) {
            NewTabBehavior.LUMEE_HOME -> BrowserSettings.LUMEE_HOME_URL
            NewTabBehavior.CUSTOM_HOMEPAGE -> currentSettings.homepageUrl
            NewTabBehavior.BLANK_PAGE -> "about:blank"
        }
        return createTabInternal(targetUrl, isPrivate, select, parentTabId)
    }

    private fun createTabInternal(
        url: String,
        isPrivate: Boolean,
        select: Boolean,
        parentTabId: String?
    ): BrowserTab {
        val id = UUID.randomUUID().toString()
        val isHome = url == BrowserSettings.LUMEE_HOME_URL || url.isBlank()
        val newTab = BrowserTab(
            id = id,
            url = if (isHome) BrowserSettings.LUMEE_HOME_URL else url,
            title = if (isHome) {
                if (isPrivate) "Private Tab" else "Lumee Home"
            } else {
                UrlResolver.displayHostOrUrl(url)
            },
            isPrivate = isPrivate,
            isHomePage = isHome,
            isDesktopMode = currentSettings.desktopModeDefault,
            isLoading = !isHome,
            securityLevel = if (isHome) SecurityLevel.HOME else inferSecurityLevel(url),
            securityHost = if (isHome) "" else UrlResolver.extractHost(url),
            parentTabId = parentTabId,
            orderIndex = _tabs.value.size
        )
        _tabs.update { it + newTab }
        if (select) {
            _activeTabId.value = id
            onToolbarShowRequested?.invoke()
        }
        if (!isHome) {
            onSessionOpenRequested?.invoke(id)
        }
        if (!isPrivate) {
            persistNormalTabsAsync()
        }
        return newTab
    }

    fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) transform(it) else it }
        }
    }

    fun updateTabThumbnail(
        tabId: String,
        bitmap: Bitmap,
        maxWidthPx: Int = 360,
        maxThumbnailsInMemory: Int = 12
    ) {
        val scaled = if (bitmap.width > maxWidthPx) {
            val targetHeight = (bitmap.height * (maxWidthPx.toFloat() / bitmap.width)).toInt().coerceAtLeast(1)
            runCatching { Bitmap.createScaledBitmap(bitmap, maxWidthPx, targetHeight, true) }.getOrDefault(bitmap)
        } else {
            bitmap
        }
        updateTab(tabId) { it.copy(previewBitmap = scaled) }
        evictExcessThumbnails(maxThumbnailsInMemory)
    }

    fun clearBackgroundThumbnails(keepActiveCount: Int = 1) {
        val activeId = _activeTabId.value
        val keepIds = if (keepActiveCount <= 1) {
            setOfNotNull(activeId)
        } else {
            _tabs.value
                .sortedByDescending { if (it.id == activeId) Long.MAX_VALUE else it.lastAccessedAt }
                .take(keepActiveCount)
                .map { it.id }
                .toSet()
        }
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id !in keepIds && tab.previewBitmap != null) {
                    tab.copy(previewBitmap = null)
                } else {
                    tab
                }
            }
        }
    }

    private fun evictExcessThumbnails(maxThumbnailsInMemory: Int) {
        val withPreviews = _tabs.value.filter { it.previewBitmap != null }
        if (withPreviews.size <= maxThumbnailsInMemory) return
        val activeId = _activeTabId.value
        val keepIds = withPreviews
            .sortedByDescending { if (it.id == activeId) Long.MAX_VALUE else it.lastAccessedAt }
            .take(maxThumbnailsInMemory)
            .map { it.id }
            .toSet()
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id !in keepIds && tab.previewBitmap != null) tab.copy(previewBitmap = null) else tab
            }
        }
    }

    fun closeTab(tabId: String) {
        closeTabForUndo(tabId)
    }

    fun closeTabForUndo(tabId: String): ClosedTabSnapshot? {
        val currentList = _tabs.value
        val target = currentList.firstOrNull { it.id == tabId } ?: return null
        val targetIdx = currentList.indexOf(target)
        val wasActive = _activeTabId.value == tabId
        // Only capture Gecko SessionState for Normal tabs; never preserve private state beyond explicit session life.
        val capturedSessionState = if (!target.isPrivate) savedSessionStates[tabId] else null

        onSessionCloseRequested?.invoke(tabId)
        savedSessionStates.remove(tabId)

        val remaining = currentList.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            _tabs.value = emptyList()
            val fallbackHome = createTabInternal(
                url = BrowserSettings.LUMEE_HOME_URL,
                isPrivate = false,
                select = true,
                parentTabId = null
            )
            if (target.isPrivate) {
                onPrivateTabsCleared?.invoke()
            }
            return ClosedTabSnapshot(
                tab = target,
                index = targetIdx,
                wasActive = wasActive,
                normalSessionStateJson = capturedSessionState,
                fallbackHomeTabId = fallbackHome.id
            )
        }

        _tabs.value = remaining
        if (wasActive) {
            val sameModeRemaining = remaining.filter { it.isPrivate == target.isPrivate }
            val nextTab = if (sameModeRemaining.isNotEmpty()) {
                sameModeRemaining.last()
            } else {
                remaining.getOrElse(targetIdx.coerceAtMost(remaining.lastIndex)) { remaining.last() }
            }
            selectTab(nextTab.id)
        }
        if (!target.isPrivate) {
            persistNormalTabsAsync()
        } else if (remaining.none { it.isPrivate }) {
            onPrivateTabsCleared?.invoke()
        }

        return ClosedTabSnapshot(
            tab = target,
            index = targetIdx,
            wasActive = wasActive,
            normalSessionStateJson = capturedSessionState,
            fallbackHomeTabId = null
        )
    }

    fun restoreClosedTab(snapshot: ClosedTabSnapshot): Boolean {
        val currentList = _tabs.value
        if (currentList.any { it.id == snapshot.tab.id }) return false

        val cleanedList = if (snapshot.fallbackHomeTabId != null) {
            val fallback = currentList.firstOrNull { it.id == snapshot.fallbackHomeTabId }
            if (
                currentList.size == 1 &&
                fallback != null &&
                fallback.isHomePage &&
                fallback.url == BrowserSettings.LUMEE_HOME_URL &&
                !fallback.canGoForward
            ) {
                emptyList()
            } else {
                currentList
            }
        } else {
            currentList
        }

        val insertAt = snapshot.index.coerceIn(0, cleanedList.size)
        val restoredTab = snapshot.tab.copy(
            isLoading = false,
            lastAccessedAt = System.currentTimeMillis()
        )
        val updated = cleanedList.toMutableList().apply { add(insertAt, restoredTab) }
            .mapIndexed { idx, t -> t.copy(orderIndex = idx) }
        _tabs.value = updated

        if (!restoredTab.isPrivate && !snapshot.normalSessionStateJson.isNullOrBlank()) {
            savedSessionStates[restoredTab.id] = snapshot.normalSessionStateJson
        }

        if (snapshot.wasActive) {
            selectTab(restoredTab.id)
        }
        if (!restoredTab.isHomePage && (snapshot.wasActive || !restoredTab.isPrivate)) {
            onSessionOpenRequested?.invoke(restoredTab.id)
        }
        if (!restoredTab.isPrivate) {
            persistNormalTabsAsync()
        }
        return true
    }

    fun duplicateTab(tabId: String, select: Boolean = false): BrowserTab? {
        val currentList = _tabs.value
        val sourceIdx = currentList.indexOfFirst { it.id == tabId }
        if (sourceIdx < 0) return null
        val src = currentList[sourceIdx]
        val newId = UUID.randomUUID().toString()
        val duplicated = src.copy(
            id = newId,
            canGoBack = false,
            canGoForward = false,
            isLoading = !src.isHomePage,
            progress = if (src.isHomePage) 0 else 10,
            errorDescription = null,
            errorUrl = null,
            parentTabId = src.id,
            lastAccessedAt = System.currentTimeMillis()
        )
        val updated = currentList.toMutableList().apply { add(sourceIdx + 1, duplicated) }
            .mapIndexed { idx, t -> t.copy(orderIndex = idx) }
        _tabs.value = updated

        if (select) {
            selectTab(newId)
        }
        if (!duplicated.isHomePage) {
            onSessionOpenRequested?.invoke(newId)
        }
        if (!duplicated.isPrivate) {
            persistNormalTabsAsync()
        }
        return duplicated
    }

    fun openTabInNormalMode(tabId: String, select: Boolean = false): BrowserTab? {
        val src = _tabs.value.firstOrNull { it.id == tabId } ?: return null
        // Creates an isolated Normal tab from the URL without copying private cookies or session state.
        return createTabInternal(
            url = src.url,
            isPrivate = false,
            select = select,
            parentTabId = null
        )
    }

    fun closeOtherTabs(keepTabId: String) {
        val current = _tabs.value
        val keepTab = current.firstOrNull { it.id == keepTabId } ?: return
        val sameScopeToClose = current.filter { it.isPrivate == keepTab.isPrivate && it.id != keepTabId }
        sameScopeToClose.forEach { tab ->
            onSessionCloseRequested?.invoke(tab.id)
            savedSessionStates.remove(tab.id)
        }
        val closedIds = sameScopeToClose.map { it.id }.toSet()
        _tabs.value = current.filterNot { it.id in closedIds }
        selectTab(keepTabId)
        if (!keepTab.isPrivate) {
            persistNormalTabsAsync()
        }
    }

    fun closeAllTabs(privateOnly: Boolean = false) {
        val current = _tabs.value
        val toClose = current.filter { it.isPrivate == privateOnly }
        toClose.forEach { tab ->
            onSessionCloseRequested?.invoke(tab.id)
            savedSessionStates.remove(tab.id)
        }
        if (privateOnly) {
            onPrivateTabsCleared?.invoke()
        }

        val remaining = current.filter { it.isPrivate != privateOnly }
        if (remaining.isEmpty()) {
            _tabs.value = emptyList()
            createTabInternal(
                url = BrowserSettings.LUMEE_HOME_URL,
                isPrivate = false,
                select = true,
                parentTabId = null
            )
        } else {
            _tabs.value = remaining
            if (remaining.none { it.id == _activeTabId.value }) {
                selectTab(remaining.first().id)
            }
        }
        persistNormalTabsAsync()
    }

    fun persistNormalTabsAsync() {
        val activeId = _activeTabId.value
        val normalTabs = _tabs.value.filter { !it.isPrivate }
        scope.launch(Dispatchers.IO) {
            val entities = normalTabs.mapIndexed { idx, tab ->
                TabEntity(
                    id = tab.id,
                    url = tab.url,
                    title = tab.title,
                    isDesktopMode = tab.isDesktopMode,
                    isHomePage = tab.isHomePage,
                    orderIndex = idx,
                    lastAccessedAt = tab.lastAccessedAt,
                    sessionStateJson = savedSessionStates[tab.id],
                    isActive = tab.id == activeId
                )
            }
            tabRepository.saveAllNormalTabs(entities)
        }
    }

    fun inferSecurityLevel(url: String): SecurityLevel {
        val lower = url.lowercase()
        return when {
            url == BrowserSettings.LUMEE_HOME_URL || url.isBlank() -> SecurityLevel.HOME
            lower.startsWith("https://") -> SecurityLevel.SECURE_HTTPS
            lower.startsWith("http://") -> SecurityLevel.INSECURE_HTTP
            else -> SecurityLevel.LOCAL_OR_ABOUT
        }
    }
}
