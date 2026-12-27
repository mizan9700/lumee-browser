package com.lumee.browser.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM shortcuts ORDER BY orderIndex ASC, id ASC")
    fun observeAll(): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts ORDER BY orderIndex ASC, id ASC")
    suspend fun getAll(): List<ShortcutEntity>

    @Query("SELECT * FROM shortcuts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ShortcutEntity?

    @Query("SELECT * FROM shortcuts WHERE LOWER(url) = LOWER(:url) LIMIT 1")
    suspend fun findByUrl(url: String): ShortcutEntity?

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM shortcuts")
    suspend fun maxOrderIndex(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(shortcut: ShortcutEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(shortcuts: List<ShortcutEntity>)

    @Update
    suspend fun update(shortcut: ShortcutEntity)

    @Update
    suspend fun updateAll(shortcuts: List<ShortcutEntity>)

    @Query("DELETE FROM shortcuts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    suspend fun applyOrder(orderedIds: List<Long>) {
        val existing = getAll().associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            existing[id]?.copy(orderIndex = idx, updatedAt = System.currentTimeMillis())
        }
        if (updated.isNotEmpty()) {
            updateAll(updated)
        }
    }
}
