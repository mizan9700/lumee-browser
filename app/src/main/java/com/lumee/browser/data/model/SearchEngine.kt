package com.lumee.browser.data.model

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class SearchEngine(
    val id: String,
    val displayName: String,
    val urlTemplate: String,
    val suggestionUrlTemplate: String,
    val subtitle: String,
    val shortBadge: String,
    val accentHex: Long
) {
    BING(
        id = "bing",
        displayName = "Bing",
        urlTemplate = "https://www.bing.com/search?q=%s",
        suggestionUrlTemplate = "https://api.bing.com/osjson.aspx?query=%s",
        subtitle = "Visual and intelligent web search",
        shortBadge = "B",
        accentHex = 0xFF008373
    ),
    GOOGLE(
        id = "google",
        displayName = "Google",
        urlTemplate = "https://www.google.com/search?q=%s",
        suggestionUrlTemplate = "https://suggestqueries.google.com/complete/search?client=firefox&q=%s",
        subtitle = "Fast, comprehensive web search",
        shortBadge = "G",
        accentHex = 0xFF4285F4
    ),
    YAHOO(
        id = "yahoo",
        displayName = "Yahoo",
        urlTemplate = "https://search.yahoo.com/search?p=%s",
        suggestionUrlTemplate = "https://search.yahoo.com/sugg/gossip/gossip-us-ura/?output=fxjson&command=%s",
        subtitle = "Web search with news & finance",
        shortBadge = "Y!",
        accentHex = 0xFF6001D2
    ),
    DUCKDUCKGO(
        id = "duckduckgo",
        displayName = "DuckDuckGo",
        urlTemplate = "https://duckduckgo.com/?q=%s",
        suggestionUrlTemplate = "https://duckduckgo.com/ac/?q=%s&type=list",
        subtitle = "Private search without tracking",
        shortBadge = "DDG",
        accentHex = 0xFFDE5833
    );

    fun buildSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        return urlTemplate.replace("%s", encoded)
    }

    fun buildSuggestionUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        return suggestionUrlTemplate.replace("%s", encoded)
    }

    companion object {
        fun fromId(id: String?): SearchEngine {
            return entries.firstOrNull { it.id == id } ?: BING
        }
    }
}
