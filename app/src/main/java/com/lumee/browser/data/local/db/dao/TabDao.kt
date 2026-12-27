package com.lumee.browser.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.lumee.browser.data.local.db.entities.TabEntity

@Dao
interface TabDao {
    @Query("SELECT * FROM tabs ORDER BY orderIndex ASC, lastAccessedAt ASC")
    suspend fun getAllTabs(): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tabs: List<TabEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tab: TabEntity)

    @Query("DELETE FROM tabs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tabs")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(tabs: List<TabEntity>) {
        clearAll()
        if (tabs.isNotEmpty()) {
            upsertAll(tabs)
        }
    }
}
