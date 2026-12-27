package com.lumee.browser.domain.usecase

import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ManageHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository
) {
    fun observeAll(): Flow<List<HistoryEntity>> = repository.observeHistory()
    fun observeRecentlyVisited(limit: Int = 8): Flow<List<HistoryEntity>> =
        repository.observeRecentlyVisited(limit)
    fun observeFrequentlyVisited(limit: Int = 8): Flow<List<HistoryEntity>> =
        repository.observeFrequentlyVisited(limit)

    suspend fun findSuggestions(query: String, limit: Int = 6): List<HistoryEntity> =
        repository.findSuggestions(query, limit)

    suspend fun recordVisit(title: String, url: String, isPrivate: Boolean) =
        repository.recordVisit(title, url, isPrivate)

    suspend fun deleteEntry(id: Long) = repository.deleteEntry(id)
    suspend fun deleteRange(fromMillis: Long, toMillis: Long) =
        repository.deleteByDateRange(fromMillis, toMillis)
    suspend fun clearAll() = repository.clearAll()
}
