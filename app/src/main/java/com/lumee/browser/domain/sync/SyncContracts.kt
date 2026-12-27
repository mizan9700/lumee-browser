package com.lumee.browser.domain.sync

/**
 * Local-first sync metadata contracts prepared for future v2.0 cloud synchronization
 * (bookmarks, history, and preferences) without introducing any backend or account
 * dependency in v1.0.
 */
enum class SyncStatus {
    LOCAL_ONLY,
    PENDING_UPLOAD,
    SYNCED
}

interface SyncableRecord {
    val syncId: String
    val updatedAt: Long
}

interface CloudSyncCapability {
    val isAvailableInCurrentVersion: Boolean
        get() = false
}
