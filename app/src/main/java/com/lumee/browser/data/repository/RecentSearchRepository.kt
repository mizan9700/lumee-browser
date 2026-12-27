package com.lumee.browser.data.repository

import com.lumee.browser.data.local.db.dao.RecentSearchDao
import com.lumee.browser.data.local.db.entities.RecentSearchEntity
import kotlinx.coroutines.flow.Flow

class RecentSearchRepository(private val dao: RecentSearchDao) {

    fun observeRecent(limit: Int = 10): Flow<List<RecentSearchEntity>> = dao.observeRecent(limit)

    suspend fun findMatching(query: String, limit: Int = 4): List<RecentSearchEntity> {
        if (query.isBlank()) return emptyList()
        return dao.findMatching(query.trim(), limit)
    }

    suspend fun recordSearch(query: String, isPrivate: Boolean) {
        if (isPrivate) return
        val clean = query.trim()
        if (clean.isEmpty()) return
        // Remove case-insensitive duplicates before inserting so list stays tidy
        dao.deleteByQuery(clean)
        dao.upsert(RecentSearchEntity(query = clean, searchedAt = System.currentTimeMillis()))
    }

    suspend fun deleteSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        dao.deleteByQuery(clean)
    }

    suspend fun clearAll() = dao.clearAll()
}
