package com.lumee.browser

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.lumee.browser.browser.BrowserTabManager
import com.lumee.browser.browser.DeviceMemoryProfile
import com.lumee.browser.browser.GeckoSessionManager
import com.lumee.browser.ui.components.FaviconCache
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LumeeApplication : Application() {

    @Inject
    lateinit var sessionManager: GeckoSessionManager

    @Inject
    lateinit var tabManager: BrowserTabManager

    @Inject
    lateinit var memoryProfile: DeviceMemoryProfile

    private val processObserver = object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            if (!::memoryProfile.isInitialized) return
            val tier = memoryProfile.ramTier
            FaviconCache.trimMemoryCache(tier.maxFaviconCacheEntries / 2)
            if (::tabManager.isInitialized) {
                tabManager.clearBackgroundThumbnails(keepActiveCount = 2)
            }
            if (::sessionManager.isInitialized && tier.maxBackgroundSessions <= 2) {
                sessionManager.trimBackgroundSessions()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(processObserver)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!::sessionManager.isInitialized) return
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                FaviconCache.trimMemoryCache(0)
                if (::tabManager.isInitialized) {
                    tabManager.clearBackgroundThumbnails(keepActiveCount = 1)
                }
                sessionManager.trimBackgroundSessions()
            }

            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                val halfFav = if (::memoryProfile.isInitialized) {
                    memoryProfile.ramTier.maxFaviconCacheEntries / 2
                } else 12
                FaviconCache.trimMemoryCache(halfFav)
                if (::tabManager.isInitialized) {
                    tabManager.clearBackgroundThumbnails(keepActiveCount = 2)
                }
                sessionManager.enforceBackgroundSessionBudget()
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        FaviconCache.trimMemoryCache(0)
        if (::tabManager.isInitialized) {
            tabManager.clearBackgroundThumbnails(keepActiveCount = 1)
        }
        if (::sessionManager.isInitialized) {
            sessionManager.trimBackgroundSessions()
        }
    }
}
