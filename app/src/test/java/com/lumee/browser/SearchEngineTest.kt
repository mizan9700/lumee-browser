package com.lumee.browser

import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchEngineTest {

    @Test
    fun `search engine order puts Bing first then Google Yahoo DuckDuckGo`() {
        assertEquals(
            listOf(
                SearchEngine.BING,
                SearchEngine.GOOGLE,
                SearchEngine.YAHOO,
                SearchEngine.DUCKDUCKGO
            ),
            SearchEngine.entries
        )
        assertEquals(SearchEngine.BING, BrowserSettings().selectedSearchEngine)
    }

    @Test
    fun `search engine templates match specification and url encode queries`() {
        assertEquals(
            "https://www.bing.com/search?q=lumee+browser",
            SearchEngine.BING.buildSearchUrl("lumee browser")
        )
        assertEquals(
            "https://www.google.com/search?q=lumee+browser",
            SearchEngine.GOOGLE.buildSearchUrl("lumee browser")
        )
        assertEquals(
            "https://search.yahoo.com/search?p=lumee+browser",
            SearchEngine.YAHOO.buildSearchUrl("lumee browser")
        )
        assertEquals(
            "https://duckduckgo.com/?q=lumee+browser",
            SearchEngine.DUCKDUCKGO.buildSearchUrl("lumee browser")
        )
    }

    @Test
    fun `special characters in query are safely url encoded`() {
        val url = SearchEngine.DUCKDUCKGO.buildSearchUrl("c++ & rust? a=1")
        assertEquals("https://duckduckgo.com/?q=c%2B%2B+%26+rust%3F+a%3D1", url)
    }

    @Test
    fun `fromId defaults to Bing for fresh installs while preserving explicit saved engines`() {
        SearchEngine.entries.forEach { engine ->
            assertEquals(engine, SearchEngine.fromId(engine.id))
        }
        assertEquals(SearchEngine.BING, SearchEngine.fromId(null))
        assertEquals(SearchEngine.BING, SearchEngine.fromId("unknown"))
        // Existing explicitly chosen Google preference stays preserved
        assertEquals(SearchEngine.GOOGLE, SearchEngine.fromId("google"))
    }
}
