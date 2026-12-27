package com.lumee.browser.data.repository

import com.lumee.browser.browser.ResolvedInput
import com.lumee.browser.browser.UrlResolver
import com.lumee.browser.data.local.datastore.SettingsDataStore
import com.lumee.browser.data.local.db.dao.ShortcutDao
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.data.model.SearchEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.net.URI
import kotlin.math.abs

sealed interface ShortcutResult {
    data class Success(val id: Long) : ShortcutResult
    data class Error(val message: String) : ShortcutResult
}

class ShortcutRepository(
    private val dao: ShortcutDao,
    private val settingsDataStore: SettingsDataStore
) {
    fun observeShortcuts(): Flow<List<ShortcutEntity>> = dao.observeAll()

    suspend fun seedDefaultsIfNeeded() {
        val alreadySeeded = settingsDataStore.isShortcutsSeeded()
        if (alreadySeeded) return
        if (dao.count() == 0) {
            dao.insertAll(defaultShortcuts())
        }
        settingsDataStore.markShortcutsSeeded()
    }

    suspend fun addShortcut(rawName: String, rawUrl: String): ShortcutResult {
        val cleanName = rawName.trim()
        if (cleanName.isEmpty()) {
            return ShortcutResult.Error("Please enter a website name.")
        }
        val normalizedUrl = normalizeAndValidateUrl(rawUrl)
            ?: return ShortcutResult.Error("Please enter a valid website URL (for example, example.com).")

        val existing = findDuplicate(normalizedUrl)
        if (existing != null) {
            return ShortcutResult.Error("A shortcut for ${UrlResolver.displayHostOrUrl(normalizedUrl)} already exists.")
        }

        val nextOrder = dao.maxOrderIndex() + 1
        val id = dao.insert(
            ShortcutEntity(
                title = cleanName,
                url = normalizedUrl,
                badge = generateBadge(cleanName, normalizedUrl),
                accentHex = pickAccentHex(normalizedUrl),
                orderIndex = nextOrder,
                isDefault = false
            )
        )
        return ShortcutResult.Success(id)
    }

    suspend fun updateShortcut(id: Long, rawName: String, rawUrl: String): ShortcutResult {
        val existing = dao.getById(id) ?: return ShortcutResult.Error("Shortcut no longer exists.")
        val cleanName = rawName.trim()
        if (cleanName.isEmpty()) {
            return ShortcutResult.Error("Please enter a website name.")
        }
        val normalizedUrl = normalizeAndValidateUrl(rawUrl)
            ?: return ShortcutResult.Error("Please enter a valid website URL.")

        val duplicate = findDuplicate(normalizedUrl)
        if (duplicate != null && duplicate.id != id) {
            return ShortcutResult.Error("Another shortcut already points to this website.")
        }

        dao.update(
            existing.copy(
                title = cleanName,
                url = normalizedUrl,
                badge = generateBadge(cleanName, normalizedUrl),
                updatedAt = System.currentTimeMillis()
            )
        )
        return ShortcutResult.Success(id)
    }

    suspend fun deleteShortcut(id: Long) {
        dao.deleteById(id)
    }

    suspend fun reorderShortcuts(orderedIds: List<Long>) {
        dao.applyOrder(orderedIds)
    }

    private suspend fun findDuplicate(normalizedUrl: String): ShortcutEntity? {
        val canonicalTarget = canonicalCompareKey(normalizedUrl)
        return dao.getAll().firstOrNull { canonicalCompareKey(it.url) == canonicalTarget }
    }

    companion object {
        private val palette = listOf(
            0xFF2563EB,
            0xFF0284C7,
            0xFF0F766E,
            0xFF4F46E5,
            0xFF0369A1,
            0xFFD97706,
            0xFFDC2626,
            0xFF334155
        )

        fun normalizeAndValidateUrl(rawInput: String): String? {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
            val resolved = UrlResolver.resolve(trimmed, SearchEngine.GOOGLE)
            val candidate = when (resolved) {
                is ResolvedInput.LoadUrl -> resolved.url
                else -> return null
            }
            if (!UrlResolver.isHttpOrHttps(candidate)) return null
            return try {
                val uri = URI(candidate)
                val host = uri.host
                if (host.isNullOrBlank()) null else candidate
            } catch (_: Exception) {
                null
            }
        }

        private fun canonicalCompareKey(url: String): String {
            return try {
                val uri = URI(url)
                val host = uri.host?.lowercase()?.removePrefix("www.") ?: url.lowercase()
                val path = uri.rawPath.orEmpty().trimEnd('/')
                val query = uri.rawQuery?.let { "?$it" }.orEmpty()
                "$host$path$query"
            } catch (_: Exception) {
                url.lowercase().trimEnd('/')
            }
        }

        fun generateBadge(title: String, url: String): String {
            val words = title.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
                words.size == 1 && words[0].length >= 2 -> words[0].take(2).uppercase()
                words.size == 1 -> words[0].uppercase()
                else -> UrlResolver.displayHostOrUrl(url).take(2).uppercase().ifBlank { "W" }
            }
        }

        fun pickAccentHex(url: String): Long {
            val host = UrlResolver.extractHost(url).ifBlank { url }
            return palette[abs(host.hashCode()) % palette.size]
        }

        fun defaultShortcuts(): List<ShortcutEntity> = listOf(
            ShortcutEntity(title = "Wikipedia", url = "https://www.wikipedia.org", badge = "W", accentHex = 0xFF2563EB, orderIndex = 0, isDefault = true),
            ShortcutEntity(title = "MDN Web Docs", url = "https://developer.mozilla.org", badge = "MDN", accentHex = 0xFF1E3A8A, orderIndex = 1, isDefault = true),
            ShortcutEntity(title = "GitHub", url = "https://github.com", badge = "GH", accentHex = 0xFF1F2937, orderIndex = 2, isDefault = true),
            ShortcutEntity(title = "BBC News", url = "https://www.bbc.com/news", badge = "BBC", accentHex = 0xFFB91C1C, orderIndex = 3, isDefault = true),
            ShortcutEntity(title = "OpenStreetMap", url = "https://www.openstreetmap.org", badge = "OSM", accentHex = 0xFF0F766E, orderIndex = 4, isDefault = true),
            ShortcutEntity(title = "Internet Archive", url = "https://archive.org", badge = "IA", accentHex = 0xFF475569, orderIndex = 5, isDefault = true),
            ShortcutEntity(title = "Hacker News", url = "https://news.ycombinator.com", badge = "HN", accentHex = 0xFFEA580C, orderIndex = 6, isDefault = true),
            ShortcutEntity(title = "DuckDuckGo", url = "https://duckduckgo.com", badge = "DDG", accentHex = 0xFFDE5833, orderIndex = 7, isDefault = true)
        )
    }
}
