package com.lumee.browser.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.lumee.browser.data.local.db.entities.HistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query(
        """
        SELECT h.* FROM history h
        INNER JOIN (
            SELECT url, MAX(visitedAt) AS maxTime
            FROM history
            GROUP BY url
        ) latest ON h.url = latest.url AND h.visitedAt = latest.maxTime
        ORDER BY h.visitedAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentlyVisited(limit: Int = 8): Flow<List<HistoryEntity>>

    @Query(
        """
        SELECT url, title, MAX(visitedAt) AS visitedAt, COUNT(*) AS visitCount,
               MAX(id) AS id, MAX(syncId) AS syncId, MAX(updatedAt) AS updatedAt
        FROM history
        GROUP BY url
        ORDER BY COUNT(*) DESC, MAX(visitedAt) DESC
        LIMIT :limit
        """
    )
    fun observeFrequentlyVisited(limit: Int = 8): Flow<List<HistoryEntity>>

    @Query(
        """
        SELECT * FROM history
        WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%'
        ORDER BY visitedAt DESC
        LIMIT :limit
        """
    )
    fun search(query: String, limit: Int = 50): Flow<List<HistoryEntity>>

    @Query(
        """
        SELECT h.* FROM history h
        INNER JOIN (
            SELECT url, MAX(visitedAt) AS maxTime
            FROM history
            WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%'
            GROUP BY url
        ) latest ON h.url = latest.url AND h.visitedAt = latest.maxTime
        ORDER BY h.visitedAt DESC
        LIMIT :limit
        """
    )
    suspend fun findSuggestions(query: String, limit: Int = 6): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history WHERE visitedAt BETWEEN :fromMillis AND :toMillis")
    suspend fun deleteByRange(fromMillis: Long, toMillis: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}
