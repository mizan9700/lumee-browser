package com.lumee.browser

import com.lumee.browser.browser.BrowserTabManager
import com.lumee.browser.data.local.db.dao.DownloadDao
import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.local.db.entities.DownloadEntity
import com.lumee.browser.data.local.db.entities.TabEntity
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.StartupBehavior
import com.lumee.browser.data.repository.DownloadRepository
import com.lumee.browser.data.repository.TabRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TabManagerAdvancedTest {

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
        var stored: List<TabEntity> = emptyList()
        override suspend fun getAllTabs(): List<TabEntity> = stored
        override suspend fun upsertAll(tabs: List<TabEntity>) {
            stored = tabs
        }
        override suspend fun upsert(tab: TabEntity) {
            stored = stored.filterNot { it.id == tab.id } + tab
        }
        override suspend fun deleteById(id: String) {
            stored = stored.filterNot { it.id == id }
        }
        override suspend fun clearAll() {
            stored = emptyList()
        }
    }

    private class InMemoryDownloadDao : DownloadDao {
        private val list = MutableStateFlow<List<DownloadEntity>>(emptyList())
        private var nextId = 1L
        override fun observeAll(): Flow<List<DownloadEntity>> = list
        override suspend fun getById(id: Long): DownloadEntity? = list.value.firstOrNull { it.id == id }
        override suspend fun insert(download: DownloadEntity): Long {
            val id = nextId++
            list.value = list.value + download.copy(id = id)
            return id
        }
        override suspend fun update(download: DownloadEntity) {
            list.value = list.value.map { if (it.id == download.id) download else it }
        }
        override suspend fun updateProgress(
            id: Long,
            downloadedBytes: Long,
            totalBytes: Long,
            status: String,
            updatedAt: Long
        ) {
            list.value = list.value.map {
                if (it.id == id) it.copy(downloadedBytes = downloadedBytes, totalBytes = totalBytes, status = status, updatedAt = updatedAt) else it
            }
        }
        override suspend fun updateCompletion(
            id: Long,
            status: String,
            localUri: String?,
            filePath: String?,
            errorMessage: String?,
            updatedAt: Long
        ) {
            list.value = list.value.map {
                if (it.id == id) it.copy(status = status, localUri = localUri, filePath = filePath, errorMessage = errorMessage, updatedAt = updatedAt) else it
            }
        }
        override suspend fun deleteById(id: Long) {
            list.value = list.value.filterNot { it.id == id }
        }
        override suspend fun clearFinished() {
            list.value = list.value.filterNot { it.status == "completed" || it.status == "failed" || it.status == "cancelled" }
        }
    }

    @Test
    fun `closeTabForUndo and restoreClosedTab restore normal tab index, active id, and session state`() = runTest {
        val manager = BrowserTabManager(TabRepository(InMemoryTabDao()))
        manager.initializeTabs(BrowserSettings(startupBehavior = StartupBehavior.OPEN_HOME))

        val homeTab = manager.tabs.value.first()
        val wikiTab = manager.openNewTab(url = "https://www.wikipedia.org", isPrivate = false)
        val gitTab = manager.openNewTab(url = "https://github.com", isPrivate = false)
        manager.savedSessionStates[wikiTab.id] = "{\"session\":\"wiki-back-stack\"}"
        manager.selectTab(wikiTab.id)

        val snapshot = manager.closeTabForUndo(wikiTab.id)
        assertNotNull(snapshot)
        assertEquals(listOf(homeTab.id, gitTab.id), manager.tabs.value.map { it.id })
        assertNull(manager.savedSessionStates[wikiTab.id])

        // Undo restores tab at original index 1, makes it active again, and restores its Gecko SessionState
        val restored = manager.restoreClosedTab(snapshot!!)
        assertTrue(restored)
        assertEquals(listOf(homeTab.id, wikiTab.id, gitTab.id), manager.tabs.value.map { it.id })
        assertEquals(wikiTab.id, manager.activeTabId.value)
        assertEquals("{\"session\":\"wiki-back-stack\"}", manager.savedSessionStates[wikiTab.id])
    }

    @Test
    fun `private session never stores sessionState or persists to Room and preserves both collections on mode clear`() = runTest {
        val tabDao = InMemoryTabDao()
        val downloadRepo = DownloadRepository(InMemoryDownloadDao())
        val manager = BrowserTabManager(TabRepository(tabDao))
        manager.onPrivateTabsCleared = { downloadRepo.clearPrivateDownloads() }
        manager.initializeTabs(BrowserSettings(startupBehavior = StartupBehavior.OPEN_HOME))

        val normal1 = manager.tabs.value.first()
        val normal2 = manager.openNewTab(url = "https://developer.mozilla.org", isPrivate = false)
        val priv1 = manager.openNewTab(url = "https://duckduckgo.com", isPrivate = true)
        val priv2 = manager.openNewTab(url = "https://example.org", isPrivate = true)

        // Private download stays out of Room DAO while still visible during session
        val normalDlId = downloadRepo.insert(
            DownloadEntity(fileName = "guide.pdf", url = "https://example.com/guide.pdf", mimeType = "application/pdf", status = "completed"),
            isPrivate = false
        )
        val privDlId = downloadRepo.insert(
            DownloadEntity(fileName = "secret.zip", url = "https://example.org/secret.zip", mimeType = "application/zip", status = "completed"),
            isPrivate = true
        )
        assertTrue(normalDlId > 0L)
        assertTrue(privDlId < 0L)
        assertEquals(2, downloadRepo.observeDownloads().first().size)

        // Private close snapshot captures no normalSessionStateJson
        val closedPriv = manager.closeTabForUndo(priv1.id)
        assertNotNull(closedPriv)
        assertNull(closedPriv!!.normalSessionStateJson)
        assertTrue(manager.restoreClosedTab(closedPriv))

        // Clearing ONLY Normal tabs keeps ALL Private tabs intact
        manager.closeAllTabs(privateOnly = false)
        assertEquals(2, manager.tabs.value.size)
        assertTrue(manager.tabs.value.all { it.isPrivate })
        assertFalse(manager.tabs.value.any { it.id == normal1.id || it.id == normal2.id })

        // Clearing ONLY Private tabs restores a Normal Home tab and destroys transient private downloads
        manager.closeAllTabs(privateOnly = true)
        assertFalse(manager.tabs.value.any { it.isPrivate })
        val remainingDownloads = downloadRepo.observeDownloads().first()
        assertEquals(1, remainingDownloads.size)
        assertEquals("guide.pdf", remainingDownloads.first().fileName)
        assertEquals(0, tabDao.getAllTabs().count { it.id == priv1.id || it.id == priv2.id })
    }

    @Test
    fun `duplicateTab stays in same mode and openTabInNormalMode opens isolated normal tab`() = runTest {
        val manager = BrowserTabManager(TabRepository(InMemoryTabDao()))
        manager.initializeTabs(BrowserSettings(startupBehavior = StartupBehavior.OPEN_HOME))

        val priv = manager.openNewTab(url = "https://news.ycombinator.com", isPrivate = true)
        manager.updateTab(priv.id) { it.copy(title = "Hacker News") }

        val duplicatedPriv = manager.duplicateTab(priv.id, select = false)
        assertNotNull(duplicatedPriv)
        assertTrue(duplicatedPriv!!.isPrivate)
        assertEquals("https://news.ycombinator.com", duplicatedPriv.url)
        assertEquals(2, manager.tabs.value.count { it.isPrivate })

        val normalFromPrivate = manager.openTabInNormalMode(priv.id, select = false)
        assertNotNull(normalFromPrivate)
        assertFalse(normalFromPrivate!!.isPrivate)
        assertEquals("https://news.ycombinator.com", normalFromPrivate.url)
        // Original private tabs remain untouched
        assertEquals(2, manager.tabs.value.count { it.isPrivate })
        assertEquals(2, manager.tabs.value.count { !it.isPrivate })
    }
}
