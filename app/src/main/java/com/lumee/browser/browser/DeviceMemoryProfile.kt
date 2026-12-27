package com.lumee.browser.browser

import android.app.ActivityManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class DeviceRamTier(
    val maxBackgroundSessions: Int,
    val thumbnailMaxWidthPx: Int,
    val maxThumbnailsInMemory: Int,
    val maxFaviconCacheEntries: Int
) {
    LOW_2GB(
        maxBackgroundSessions = 1,
        thumbnailMaxWidthPx = 280,
        maxThumbnailsInMemory = 6,
        maxFaviconCacheEntries = 16
    ),
    ENTRY_3GB(
        maxBackgroundSessions = 2,
        thumbnailMaxWidthPx = 320,
        maxThumbnailsInMemory = 10,
        maxFaviconCacheEntries = 24
    ),
    MID_4GB(
        maxBackgroundSessions = 4,
        thumbnailMaxWidthPx = 380,
        maxThumbnailsInMemory = 16,
        maxFaviconCacheEntries = 40
    ),
    HIGH_6GB_PLUS(
        maxBackgroundSessions = 8,
        thumbnailMaxWidthPx = 440,
        maxThumbnailsInMemory = 24,
        maxFaviconCacheEntries = 64
    );

    companion object {
        private const val GB = 1024L * 1024L * 1024L

        fun classify(totalMemoryBytes: Long, isLowRamDevice: Boolean): DeviceRamTier {
            if (isLowRamDevice || totalMemoryBytes <= (2.5 * GB).toLong()) {
                return LOW_2GB
            }
            if (totalMemoryBytes <= (3.5 * GB).toLong()) {
                return ENTRY_3GB
            }
            if (totalMemoryBytes <= (5.0 * GB).toLong()) {
                return MID_4GB
            }
            return HIGH_6GB_PLUS
        }
    }
}

@Singleton
class DeviceMemoryProfile @Inject constructor(
    @ApplicationContext context: Context
) {
    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

    val ramTier: DeviceRamTier by lazy {
        val info = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(info)
        val total = if (info.totalMem > 0L) info.totalMem else 4L * 1024L * 1024L * 1024L
        val isLowRam = activityManager?.isLowRamDevice == true
        DeviceRamTier.classify(total, isLowRam)
    }

    fun isCurrentlyUnderMemoryPressure(): Boolean {
        val info = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(info)
        return info.lowMemory || (info.threshold > 0L && info.availMem <= info.threshold * 1.25)
    }
}
