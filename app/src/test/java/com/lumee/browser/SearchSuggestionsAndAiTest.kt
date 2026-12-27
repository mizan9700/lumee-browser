package com.lumee.browser

import com.lumee.browser.browser.SearchSuggestionService
import com.lumee.browser.browser.VisualSearchResolver
import com.lumee.browser.browser.VisualSearchTempStorage
import com.lumee.browser.data.local.db.dao.HistoryDao
import com.lumee.browser.data.local.db.dao.RecentSearchDao
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.local.db.entities.RecentSearchEntity
import com.lumee.browser.data.model.AiAssistantProvider
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.data.model.VisualSearchProvider
import com.lumee.browser.data.repository.HistoryRepository
import com.lumee.browser.data.repository.RecentSearchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SearchSuggestionsAndAiTest {

    private class FakeRecentSearchDao : RecentSearchDao {
        private val items = MutableStateFlow<List<RecentSearchEntity>>(emptyList())
        private var nextId = 1L

        override fun observeRecent(limit: Int): Flow<List<RecentSearchEntity>> = items
        override suspend fun findMatching(query: String, limit: Int): List<RecentSearchEntity> =
            items.value.filter { it.query.contains(query, ignoreCase = true) }.take(limit)

        override suspend fun upsert(entry: RecentSearchEntity) {
            items.value = items.value.filterNot { it.query.equals(entry.query, ignoreCase = true) } +
                entry.copy(id = nextId++)
        }

        override suspend fun deleteByQuery(query: String) {
            val clean = query.trim()
            items.value = items.value.filterNot { it.query.trim().equals(clean, ignoreCase = true) }
        }

        override suspend fun clearAll() {
            items.value = emptyList()
        }
    }

    @Test
    fun `openSearch parser extracts up to limit suggestions and ignores malformed json`() {
        val raw = """["lumee",["lumee browser","lumee android","lumee search","lumee app","lumee download","lumee wiki","lumee extra"]]"""
        val parsed = SearchSuggestionService.parseOpenSearchJson(raw, limit = 6)
        assertEquals(6, parsed.size)
        assertEquals("lumee browser", parsed.first())
        assertEquals(emptyList<String>(), SearchSuggestionService.parseOpenSearchJson("not-json"))
    }

    @Test
    fun `all four search engines provide valid suggestion url templates`() {
        assertTrue(SearchEngine.GOOGLE.buildSuggestionUrl("kotlin").startsWith("https://suggestqueries.google.com/"))
        assertTrue(SearchEngine.YAHOO.buildSuggestionUrl("kotlin").startsWith("https://search.yahoo.com/"))
        assertTrue(SearchEngine.BING.buildSuggestionUrl("kotlin").startsWith("https://api.bing.com/"))
        assertTrue(SearchEngine.DUCKDUCKGO.buildSuggestionUrl("kotlin").startsWith("https://duckduckgo.com/ac/"))
    }

    @Test
    fun `ai assistant providers match exact official urls and default to chatgpt`() {
        assertEquals(AiAssistantProvider.CHATGPT, AiAssistantProvider.fromId(null))
        assertEquals("https://chatgpt.com/", AiAssistantProvider.CHATGPT.url)
        assertEquals("https://copilot.microsoft.com/", AiAssistantProvider.COPILOT.url)
        assertEquals("https://claude.ai/", AiAssistantProvider.CLAUDE.url)
        assertEquals("https://www.perplexity.ai/", AiAssistantProvider.PERPLEXITY.url)
        AiAssistantProvider.entries.forEach { provider ->
            assertEquals(provider, AiAssistantProvider.fromId(provider.id))
        }
    }

    @Test
    fun `recent searches exclude private mode, support individual deletion, and preserve normal browsing history`() = runTest {
        val dao = FakeRecentSearchDao()
        val repo = RecentSearchRepository(dao)
        val historyDao = object : HistoryDao {
            private val hist = MutableStateFlow<List<HistoryEntity>>(emptyList())
            override fun observeAll(): Flow<List<HistoryEntity>> = hist
            override fun observeRecentlyVisited(limit: Int): Flow<List<HistoryEntity>> = hist
            override fun observeFrequentlyVisited(limit: Int): Flow<List<HistoryEntity>> = hist
            override fun search(query: String, limit: Int): Flow<List<HistoryEntity>> = hist
            override suspend fun findSuggestions(query: String, limit: Int): List<HistoryEntity> = hist.value
            override suspend fun insert(entry: HistoryEntity): Long {
                hist.value = hist.value + entry.copy(id = hist.value.size + 1L)
                return hist.value.size.toLong()
            }
            override suspend fun deleteById(id: Long) {}
            override suspend fun deleteByRange(fromMillis: Long, toMillis: Long) {}
            override suspend fun clearAll() { hist.value = emptyList() }
        }
        val historyRepo = HistoryRepository(historyDao)
        historyRepo.recordVisit("Wikipedia", "https://www.wikipedia.org", isPrivate = false)

        repo.recordSearch("private query", isPrivate = true)
        assertEquals(0, repo.observeRecent().first().size)

        repo.recordSearch("Java installer", isPrivate = false)
        repo.recordSearch("Kotlin compose", isPrivate = false)
        assertEquals(2, repo.observeRecent().first().size)

        // Individual delete removes only that entry case-insensitively and preserves history
        repo.deleteSearch("java installer")
        val remaining = repo.observeRecent().first()
        assertEquals(1, remaining.size)
        assertEquals("Kotlin compose", remaining.first().query)
        assertEquals(1, historyRepo.observeHistory().first().size)

        repo.clearAll()
        assertEquals(0, repo.observeRecent().first().size)
        // Browsing history must remain untouched when recent searches are cleared
        assertEquals(1, historyRepo.observeHistory().first().size)
    }

    @Test
    fun `all theme modes including Light, Dark, Dark Grey, Orange round-trip cleanly`() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromId("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromId("dark"))
        assertEquals(ThemeMode.GREY, ThemeMode.fromId("grey"))
        assertEquals("Dark Grey", ThemeMode.GREY.label)
        assertEquals(ThemeMode.ORANGE, ThemeMode.fromId("orange"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("system"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("nonexistent"))
    }

    @Test
    fun `visual search defaults to Bing, handles Yahoo and DuckDuckGo disclosure, and cleans temp files`() {
        assertEquals(VisualSearchProvider.BING, VisualSearchProvider.fromId(null))
        assertEquals(VisualSearchProvider.BING, BrowserSettings().visualSearchProvider)
        assertEquals("https://www.bing.com/visualsearch", VisualSearchProvider.BING.webUrl)
        assertEquals("https://lens.google.com/", VisualSearchProvider.GOOGLE.webUrl)

        assertNull(VisualSearchResolver.fallbackDisclosure(SearchEngine.BING, VisualSearchProvider.BING))
        assertNull(VisualSearchResolver.fallbackDisclosure(SearchEngine.GOOGLE, VisualSearchProvider.GOOGLE))
        assertNotNull(VisualSearchResolver.fallbackDisclosure(SearchEngine.YAHOO, VisualSearchProvider.BING))
        assertNotNull(VisualSearchResolver.fallbackDisclosure(SearchEngine.DUCKDUCKGO, VisualSearchProvider.GOOGLE))

        val temp = File.createTempFile("lumee_vs_test", ".jpg")
        assertTrue(temp.exists())
        VisualSearchTempStorage.deleteTempFile(temp.absolutePath)
        assertFalse(temp.exists())
    }
}
