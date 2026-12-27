package com.lumee.browser.data.repository

import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.local.db.entities.TabEntity

class TabRepository(private val dao: TabDao) {
    suspend fun loadSavedTabs(): List<TabEntity> = dao.getAllTabs()

    suspend fun saveTab(tab: TabEntity) = dao.upsert(tab)

    suspend fun saveAllNormalTabs(tabs: List<TabEntity>) = dao.replaceAll(tabs)

    suspend fun deleteTab(id: String) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
