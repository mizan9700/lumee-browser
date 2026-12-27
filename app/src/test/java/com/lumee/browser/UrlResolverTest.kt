package com.lumee.browser

import com.lumee.browser.browser.ResolvedInput
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlResolverTest {

    @Test
    fun `valid domains without scheme resolve to https`() {
        val res = UrlResolver.resolve("mozilla.org/en-US/", SearchEngine.GOOGLE)
        assertEquals(ResolvedInput.LoadUrl("https://mozilla.org/en-US/"), res)
    }

    @Test
    fun `explicit http and https urls are preserved`() {
        assertEquals(
            ResolvedInput.LoadUrl("https://example.com/path?x=1"),
            UrlResolver.resolve("https://example.com/path?x=1", SearchEngine.BING)
        )
        assertEquals(
            ResolvedInput.LoadUrl("http://neverssl.com"),
            UrlResolver.resolve("http://neverssl.com", SearchEngine.BING)
        )
    }

    @Test
    fun `ordinary text and multi-word queries use selected search engine`() {
        val res = UrlResolver.resolve("how to build android browser", SearchEngine.DUCKDUCKGO)
        assertTrue(res is ResolvedInput.Search)
        assertEquals(
            "https://duckduckgo.com/?q=how+to+build+android+browser",
            (res as ResolvedInput.Search).searchUrl
        )
    }

    @Test
    fun `single non-domain word is treated as search query`() {
        val res = UrlResolver.resolve("kotlin", SearchEngine.YAHOO)
        assertEquals(
            ResolvedInput.Search("kotlin", "https://search.yahoo.com/search?p=kotlin"),
            res
        )
    }

    @Test
    fun `arbitrary javascript or data uri typed in address bar is neutralized to search`() {
        val js = UrlResolver.resolve("javascript:alert(1)", SearchEngine.GOOGLE)
        assertTrue(js is ResolvedInput.Search)
        val data = UrlResolver.resolve("data:text/html,<script>alert(1)</script>", SearchEngine.GOOGLE)
        assertTrue(data is ResolvedInput.Search)
    }

    @Test
    fun `localhost and local ip resolve safely`() {
        assertEquals(
            ResolvedInput.LoadUrl("http://localhost:8080/test"),
            UrlResolver.resolve("localhost:8080/test", SearchEngine.GOOGLE)
        )
        assertEquals(
            ResolvedInput.LoadUrl("http://127.0.0.1:3000"),
            UrlResolver.resolve("127.0.0.1:3000", SearchEngine.GOOGLE)
        )
    }

    @Test
    fun `tel and mailto resolve as external schemes`() {
        val tel = UrlResolver.resolve("tel:+15551234567", SearchEngine.GOOGLE)
        assertTrue(tel is ResolvedInput.ExternalScheme)
        val mail = UrlResolver.resolve("mailto:hello@lumee.app", SearchEngine.GOOGLE)
        assertTrue(mail is ResolvedInput.ExternalScheme)
    }
}
