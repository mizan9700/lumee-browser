package com.lumee.browser.data.local.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val isDesktopMode: Boolean = false,
    val isHomePage: Boolean = true,
    val orderIndex: Int = 0,
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val sessionStateJson: String? = null,
    val isActive: Boolean = false
)
