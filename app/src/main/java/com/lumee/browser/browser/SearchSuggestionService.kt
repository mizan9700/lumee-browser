package com.lumee.browser.browser

import com.lumee.browser.data.model.SearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchSuggestionService @Inject constructor() {

    suspend fun fetchSuggestions(
        query: String,
        engine: SearchEngine,
        limit: Int = 6
    ): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()

        val requestUrl = engine.buildSuggestionUrl(clean)
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "LumeeBrowser/1.0")
            }
            if (connection.responseCode !in 200..299) {
                return@withContext emptyList()
            }
            val body = connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            parseOpenSearchJson(body, limit)
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        /**
         * Pure-Kotlin OpenSearch JSON parser (`["query", ["s1", "s2", ...]]`) that runs
         * identically on Android devices and JVM unit tests without framework stubs.
         */
        fun parseOpenSearchJson(rawJson: String, limit: Int = 6): List<String> {
            val s = rawJson.trim()
            if (!s.startsWith("[")) return emptyList()
            return try {
                var idx = 1
                idx = skipWhitespace(s, idx)
                if (idx >= s.length) return emptyList()
                // Skip first element (echoed query string)
                if (s[idx] == '"') {
                    val (_, nextIdx) = readJsonString(s, idx)
                    idx = nextIdx
                } else {
                    return emptyList()
                }
                idx = skipWhitespace(s, idx)
                if (idx >= s.length || s[idx] != ',') return emptyList()
                idx = skipWhitespace(s, idx + 1)
                if (idx >= s.length || s[idx] != '[') return emptyList()
                idx++

                val results = mutableListOf<String>()
                while (idx < s.length && results.size < limit) {
                    idx = skipWhitespace(s, idx)
                    if (idx >= s.length || s[idx] == ']') break
                    if (s[idx] == '"') {
                        val (value, nextIdx) = readJsonString(s, idx)
                        val clean = value.trim()
                        if (clean.isNotEmpty() && clean !in results) {
                            results.add(clean)
                        }
                        idx = skipWhitespace(s, nextIdx)
                        if (idx < s.length && s[idx] == ',') idx++
                    } else if (s[idx] == ',') {
                        idx++
                    } else {
                        break
                    }
                }
                results
            } catch (_: Exception) {
                emptyList()
            }
        }

        private fun skipWhitespace(s: String, start: Int): Int {
            var i = start
            while (i < s.length && s[i].isWhitespace()) i++
            return i
        }

        private fun readJsonString(s: String, quoteStart: Int): Pair<String, Int> {
            val sb = StringBuilder()
            var i = quoteStart + 1
            while (i < s.length) {
                val c = s[i]
                if (c == '"') {
                    return sb.toString() to (i + 1)
                }
                if (c == '\\' && i + 1 < s.length) {
                    val next = s[i + 1]
                    when (next) {
                        '"', '\\', '/' -> {
                            sb.append(next)
                            i += 2
                        }
                        'b' -> { sb.append('\b'); i += 2 }
                        'f' -> { sb.append('\u000C'); i += 2 }
                        'n' -> { sb.append('\n'); i += 2 }
                        'r' -> { sb.append('\r'); i += 2 }
                        't' -> { sb.append('\t'); i += 2 }
                        'u' -> {
                            if (i + 5 < s.length) {
                                val hex = s.substring(i + 2, i + 6)
                                sb.append(hex.toInt(16).toChar())
                                i += 6
                            } else {
                                i += 2
                            }
                        }
                        else -> {
                            sb.append(next)
                            i += 2
                        }
                    }
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString() to i
        }
    }
}
