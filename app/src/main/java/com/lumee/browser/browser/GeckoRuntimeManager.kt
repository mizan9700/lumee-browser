package com.lumee.browser.browser

import android.content.Context
import com.lumee.browser.data.model.BrowserSettings
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.data.model.TrackingProtectionLevel
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.StorageController
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class GeckoRuntimeManager(context: Context) {

    private val appContext = context.applicationContext

    val runtime: GeckoRuntime by lazy {
        val settings = GeckoRuntimeSettings.Builder()
            .javaScriptEnabled(true)
            .webFontsEnabled(true)
            .automaticFontSizeAdjustment(false)
            .fontSizeFactor(1.0f)
            .aboutConfigEnabled(false)
            .consoleOutput(false)
            .contentBlocking(buildContentBlockingSettings(TrackingProtectionLevel.STANDARD, blockThirdPartyCookies = true))
            .build()
        GeckoRuntime.create(appContext, settings)
    }

    fun applySettings(settings: BrowserSettings) {
        val runtimeSettings = runtime.settings

        val colorScheme = when (settings.themeMode) {
            ThemeMode.LIGHT, ThemeMode.GREY, ThemeMode.ORANGE -> GeckoRuntimeSettings.COLOR_SCHEME_LIGHT
            ThemeMode.DARK -> GeckoRuntimeSettings.COLOR_SCHEME_DARK
            ThemeMode.SYSTEM -> GeckoRuntimeSettings.COLOR_SCHEME_SYSTEM
        }
        runtimeSettings.preferredColorScheme = colorScheme
        runtimeSettings.fontSizeFactor = (settings.pageZoomPercent / 100f).coerceIn(0.5f, 2.0f)

        val cb = buildContentBlockingSettings(
            level = settings.trackingProtectionLevel,
            blockThirdPartyCookies = settings.blockThirdPartyCookies
        )
        runtimeSettings.contentBlocking.setEnhancedTrackingProtectionLevel(cb.enhancedTrackingProtectionLevel)
        runtimeSettings.contentBlocking.setAntiTracking(cb.antiTrackingCategories)
        runtimeSettings.contentBlocking.setCookieBehavior(cb.cookieBehavior)
    }

    suspend fun clearCookies(): Unit = suspendCancellableCoroutine { cont ->
        runtime.storageController.clearData(StorageController.ClearFlags.COOKIES).then<Void>(
            {
                if (cont.isActive) cont.resume(Unit)
                null
            },
            { error ->
                if (cont.isActive) cont.resumeWithException(error)
                null
            }
        )
    }

    suspend fun clearCache(): Unit = suspendCancellableCoroutine { cont ->
        runtime.storageController.clearData(StorageController.ClearFlags.ALL_CACHES).then<Void>(
            {
                if (cont.isActive) cont.resume(Unit)
                null
            },
            { error ->
                if (cont.isActive) cont.resumeWithException(error)
                null
            }
        )
    }

    suspend fun clearSiteDataAndCookies(): Unit = suspendCancellableCoroutine { cont ->
        runtime.storageController.clearData(
            StorageController.ClearFlags.COOKIES or
                StorageController.ClearFlags.SITE_DATA or
                StorageController.ClearFlags.ALL_CACHES
        ).then<Void>(
            {
                if (cont.isActive) cont.resume(Unit)
                null
            },
            { error ->
                if (cont.isActive) cont.resumeWithException(error)
                null
            }
        )
    }

    suspend fun clearPermissions(): Unit = suspendCancellableCoroutine { cont ->
        runtime.storageController.clearData(StorageController.ClearFlags.PERMISSIONS).then<Void>(
            {
                if (cont.isActive) cont.resume(Unit)
                null
            },
            { error ->
                if (cont.isActive) cont.resumeWithException(error)
                null
            }
        )
    }

    private fun buildContentBlockingSettings(
        level: TrackingProtectionLevel,
        blockThirdPartyCookies: Boolean
    ): ContentBlocking.Settings {
        val etpLevel = when (level) {
            TrackingProtectionLevel.STANDARD -> ContentBlocking.EtpLevel.DEFAULT
            TrackingProtectionLevel.STRICT -> ContentBlocking.EtpLevel.STRICT
            TrackingProtectionLevel.OFF -> ContentBlocking.EtpLevel.NONE
        }

        val antiTracking = when (level) {
            TrackingProtectionLevel.STANDARD -> ContentBlocking.AntiTracking.DEFAULT
            TrackingProtectionLevel.STRICT -> ContentBlocking.AntiTracking.STRICT
            TrackingProtectionLevel.OFF -> ContentBlocking.AntiTracking.NONE
        }

        val cookieBehavior = if (blockThirdPartyCookies) {
            ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS
        } else {
            ContentBlocking.CookieBehavior.ACCEPT_ALL
        }

        return ContentBlocking.Settings.Builder()
            .enhancedTrackingProtectionLevel(etpLevel)
            .antiTracking(antiTracking)
            .cookieBehavior(cookieBehavior)
            .build()
    }
}
