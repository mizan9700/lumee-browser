package com.lumee.browser.domain.usecase

import com.lumee.browser.browser.GeckoRuntimeManager
import com.lumee.browser.data.local.db.entities.SitePermissionEntity
import com.lumee.browser.data.model.TrackingProtectionLevel
import com.lumee.browser.data.repository.HistoryRepository
import com.lumee.browser.data.repository.PermissionRepository
import com.lumee.browser.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ManagePrivacyUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val permissionRepository: PermissionRepository,
    private val runtimeManager: GeckoRuntimeManager
) {
    fun observeSitePermissions(): Flow<List<SitePermissionEntity>> = permissionRepository.observeAll()

    suspend fun setTrackingProtection(level: TrackingProtectionLevel) =
        settingsRepository.setTrackingProtectionLevel(level)

    suspend fun setBlockThirdPartyCookies(block: Boolean) =
        settingsRepository.setBlockThirdPartyCookies(block)

    suspend fun deleteSitePermission(id: Long) = permissionRepository.delete(id)

    suspend fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        clearPermissions: Boolean
    ) {
        if (clearHistory) historyRepository.clearAll()
        if (clearCookies) runtimeManager.clearCookies()
        if (clearCache) runtimeManager.clearCache()
        if (clearPermissions) {
            runtimeManager.clearPermissions()
            permissionRepository.clearAll()
        }
    }
}
