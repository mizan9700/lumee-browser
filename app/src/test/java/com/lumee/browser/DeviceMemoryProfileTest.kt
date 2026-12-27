package com.lumee.browser

import com.lumee.browser.browser.BrowserTabManager
import com.lumee.browser.browser.DeviceRamTier
import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.local.db.entities.TabEntity
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.StartupBehavior
import com.lumee.browser.data.repository.TabRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceMemoryProfileTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupMain() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownMain() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ram tiers adapt correctly across 2GB, 3GB, 4GB, and 6GB device profiles`() {
        val gb = 1024L * 1024L * 1024L
        assertEquals(DeviceRamTier.LOW_2GB, DeviceRamTier.classify(2L * gb, isLowRamDevice = false))
        assertEquals(DeviceRamTier.LOW_2GB, DeviceRamTier.classify(6L * gb, isLowRamDevice = true))
        assertEquals(DeviceRamTier.ENTRY_3GB, DeviceRamTier.classify(3L * gb, isLowRamDevice = false))
        assertEquals(DeviceRamTier.MID_4GB, DeviceRamTier.classify(4L * gb, isLowRamDevice = false))
        assertEquals(DeviceRamTier.HIGH_6GB_PLUS, DeviceRamTier.classify(6L * gb, isLowRamDevice = false))

        assertTrue(DeviceRamTier.LOW_2GB.maxBackgroundSessions < DeviceRamTier.MID_4GB.maxBackgroundSessions)
        assertTrue(DeviceRamTier.LOW_2GB.thumbnailMaxWidthPx < DeviceRamTier.HIGH_6GB_PLUS.thumbnailMaxWidthPx)
    }

    @Test
    fun `restored tabs preserve metadata lazily without eagerly opening background sessions`() = runTest {
        val fakeDao = object : TabDao {
            private var stored = listOf(
                TabEntity(id = "t1", url = "https://wikipedia.org", title = "Wikipedia", isHomePage = false, orderIndex = 0, isActive = false),
                TabEntity(id = "t2", url = "https://bing.com", title = "Bing", isHomePage = false, orderIndex = 1, isActive = true),
                TabEntity(id = "t3", url = "https://github.com", title = "GitHub", isHomePage = false, orderIndex = 2, isActive = false)
            )
            override suspend fun getAllTabs(): List<TabEntity> = stored
            override suspend fun upsertAll(tabs: List<TabEntity>) { stored = tabs }
            override suspend fun upsert(tab: TabEntity) { stored = stored.filterNot { it.id == tab.id } + tab }
            override suspend fun deleteById(id: String) { stored = stored.filterNot { it.id == id } }
            override suspend fun clearAll() { stored = emptyList() }
        }

        val openedSessions = mutableListOf<String>()
        val manager = BrowserTabManager(TabRepository(fakeDao))
        manager.onSessionOpenRequested = { openedSessions.add(it) }
        manager.initializeTabs(BrowserSettings(startupBehavior = StartupBehavior.RESTORE_TABS))

        assertEquals(3, manager.tabs.value.size)
        assertEquals("t2", manager.activeTabId.value)
        // Restored tabs keep metadata ready; GeckoSessions are never eagerly spawned for inactive tabs on boot
        assertEquals(0, openedSessions.size)
    }
}
