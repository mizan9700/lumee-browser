package com.lumee.browser.data.local.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "site_permissions",
    indices = [Index(value = ["origin", "permissionType"], unique = true)]
)
data class SitePermissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val origin: String,
    val permissionType: String,
    val granted: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)
