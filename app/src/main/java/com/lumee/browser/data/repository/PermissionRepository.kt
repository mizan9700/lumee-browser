package com.lumee.browser.data.repository

import com.lumee.browser.data.local.db.dao.SitePermissionDao
import com.lumee.browser.data.local.db.entities.SitePermissionEntity
import kotlinx.coroutines.flow.Flow

class PermissionRepository(private val dao: SitePermissionDao) {
    fun observeAll(): Flow<List<SitePermissionEntity>> = dao.observeAll()

    suspend fun find(origin: String, permissionType: String): SitePermissionEntity? =
        dao.find(origin, permissionType)

    suspend fun saveDecision(origin: String, permissionType: String, granted: Boolean) {
        dao.upsert(
            SitePermissionEntity(
                origin = origin,
                permissionType = permissionType,
                granted = granted,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
