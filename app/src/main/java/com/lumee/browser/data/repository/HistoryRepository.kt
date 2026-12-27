package com.lumee.browser.data.repository

import com.lumee.browser.data.local.db.dao.HistoryDao
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.model.BrowserSettings
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: HistoryDao) {

    fun observeHistory(): Flow<List<HistoryEntity>> = dao.observeAll()

    fun observeRecentlyVisited(limit: Int = 8): Flow<List<HistoryEntity>> =
        dao.observeRecentlyVisited(limit)

    fun observeFrequentlyVisited(limit: Int = 8): Flow<List<HistoryEntity>> =
        dao.observeFrequentlyVisited(limit)

    fun searchHistory(query: String): Flow<List<HistoryEntity>> = dao.search(query)

    suspend fun findSuggestions(query: String, limit: Int = 6): List<HistoryEntity> {
        if (query.isBlank()) return emptyList()
        return dao.findSuggestions(query.trim(), limit)
    }

    suspend fun recordVisit(title: String, url: String, isPrivate: Boolean) {
        if (isPrivate) return
        if (url.isBlank() || url == BrowserSettings.LUMEE_HOME_URL || url == "about:blank") return
        dao.insert(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url,
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteEntry(id: Long) = dao.deleteById(id)

    suspend fun deleteByDateRange(fromMillis: Long, toMillis: Long) =
        dao.deleteByRange(fromMillis, toMillis)

    suspend fun clearAll() = dao.clearAll()
}
