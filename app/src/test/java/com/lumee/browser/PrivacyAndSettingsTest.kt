package com.lumee.browser

import com.lumee.browser.browser.BrowserTabManager
import com.lumee.browser.data.local.db.dao.HistoryDao
import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.local.db.entities.TabEntity
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.LinkOpeningBehavior
import com.lumee.browser.data.model.NewTabBehavior
import com.lumee.browser.data.model.StartupBehavior
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.data.model.ToolbarPosition
import com.lumee.browser.data.model.TrackingProtectionLevel
import com.lumee.browser.data.repository.HistoryRepository
import com.lumee.browser.data.repository.TabRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacyAndSettingsTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupMain() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownMain() {
        Dispatchers.resetMain()
    }

    private class FakeHistoryDao : HistoryDao {
        val inserted = mutableListOf<HistoryEntity>()
        override fun observeAll(): Flow<List<HistoryEntity>> = flowOf(inserted)
        override fun observeRecentlyVisited(limit: Int): Flow<List<HistoryEntity>> = flowOf(inserted.take(limit))
        override fun observeFrequentlyVisited(limit: Int): Flow<List<HistoryEntity>> = flowOf(inserted.take(limit))
        override fun search(query: String, limit: Int): Flow<List<HistoryEntity>> = flowOf(emptyList())
        override suspend fun findSuggestions(query: String, limit: Int): List<HistoryEntity> = emptyList()
        override suspend fun insert(entry: HistoryEntity): Long {
            inserted.add(entry)
            return inserted.size.toLong()
        }
        override suspend fun deleteById(id: Long) {
            inserted.removeAll { it.id == id }
        }
        override suspend fun deleteByRange(fromMillis: Long, toMillis: Long) {
            inserted.removeAll { it.visitedAt in fromMillis..toMillis }
        }
        override suspend fun clearAll() {
            inserted.clear()
        }
    }

    private class FakeTabDao : TabDao {
        var stored = emptyList<TabEntity>()
        override suspend fun getAllTabs(): List<TabEntity> = stored
        override suspend fun upsertAll(tabs: List<TabEntity>) { stored = tabs }
        override suspend fun upsert(tab: TabEntity) { stored = stored.filterNot { it.id == tab.id } + tab }
        override suspend fun deleteById(id: String) { stored = stored.filterNot { it.id == id } }
        override suspend fun clearAll() { stored = emptyList() }
    }

    @Test
    fun `private browsing visits are never recorded to history`() = runTest {
        val dao = FakeHistoryDao()
        val repo = HistoryRepository(dao)

        repo.recordVisit("Secret Site", "https://example.com", isPrivate = true)
        assertEquals(0, dao.inserted.size)

        repo.recordVisit("Home", BrowserSettings.LUMEE_HOME_URL, isPrivate = false)
        assertEquals(0, dao.inserted.size)

        repo.recordVisit("Normal Site", "https://mozilla.org", isPrivate = false)
        assertEquals(1, dao.inserted.size)
        assertEquals("https://mozilla.org", dao.inserted.first().url)
    }

    @Test
    fun `tab manager isolates private tabs and supports closeOtherTabs`() = runTest {
        val tabDao = FakeTabDao()
        val manager = BrowserTabManager(TabRepository(tabDao))
        manager.initializeTabs(BrowserSettings(startupBehavior = StartupBehavior.OPEN_HOME))

        val n1 = manager.tabs.value.first()
        val n2 = manager.openNewTab(url = "https://wikipedia.org", isPrivate = false)
        val n3 = manager.openNewTab(url = "https://github.com", isPrivate = false)
        val p1 = manager.openNewTab(url = "https://duckduckgo.com", isPrivate = true)

        assertEquals(4, manager.tabs.value.size)

        // Close other normal tabs while keeping n2 and preserving p1
        manager.closeOtherTabs(n2.id)
        val afterCloseOthers = manager.tabs.value
        assertEquals(2, afterCloseOthers.size)
        assertTrue(afterCloseOthers.any { it.id == n2.id })
        assertTrue(afterCloseOthers.any { it.id == p1.id })
        assertFalse(afterCloseOthers.any { it.id == n1.id || it.id == n3.id })

        // Close all private tabs only
        manager.closeAllTabs(privateOnly = true)
        assertEquals(1, manager.tabs.value.size)
        assertFalse(manager.tabs.value.first().isPrivate)
    }

    @Test
    fun `settings enums round-trip cleanly from ids`() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromId(it.id)) }
        ToolbarPosition.entries.forEach { assertEquals(it, ToolbarPosition.fromId(it.id)) }
        TrackingProtectionLevel.entries.forEach { assertEquals(it, TrackingProtectionLevel.fromId(it.id)) }
        StartupBehavior.entries.forEach { assertEquals(it, StartupBehavior.fromId(it.id)) }
        NewTabBehavior.entries.forEach { assertEquals(it, NewTabBehavior.fromId(it.id)) }
        LinkOpeningBehavior.entries.forEach { assertEquals(it, LinkOpeningBehavior.fromId(it.id)) }
    }
}
