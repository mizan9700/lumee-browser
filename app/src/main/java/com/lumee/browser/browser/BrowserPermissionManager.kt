package com.lumee.browser.browser

import com.lumee.browser.data.repository.PermissionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrowserPermissionManager @Inject constructor(
    private val permissionRepository: PermissionRepository,
    private val promptBus: BrowserPromptBus
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun createDelegate(
        tabUrlProvider: () -> String,
        tabHostProvider: () -> String,
        isPrivateProvider: () -> Boolean
    ): GeckoSession.PermissionDelegate = object : GeckoSession.PermissionDelegate {

        override fun onAndroidPermissionsRequest(
            session: GeckoSession,
            permissions: Array<out String>?,
            callback: GeckoSession.PermissionDelegate.Callback
        ) {
            if (permissions.isNullOrEmpty()) {
                callback.grant()
                return
            }
            val origin = tabHostProvider().ifBlank { UrlResolver.extractHost(tabUrlProvider()) }
            promptBus.showPrompt(
                ActivePromptRequest.AndroidRuntimePermission(
                    id = UUID.randomUUID().toString(),
                    origin = origin,
                    permissions = permissions.map { it }.toTypedArray(),
                    callback = callback
                )
            )
        }

        override fun onContentPermissionRequest(
            session: GeckoSession,
            perm: GeckoSession.PermissionDelegate.ContentPermission
        ): GeckoResult<Int> {
            val result = GeckoResult<Int>()
            val origin = UrlResolver.extractHost(perm.uri).ifBlank { perm.uri }
            val typeLabel = permissionTypeLabel(perm.permission)
            val typeKey = "content_${perm.permission}"

            scope.launch {
                val isPrivate = isPrivateProvider()
                if (!isPrivate) {
                    val saved = permissionRepository.find(origin, typeKey)
                    if (saved != null) {
                        result.complete(
                            if (saved.granted) GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                            else GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        )
                        return@launch
                    }
                }

                promptBus.showPrompt(
                    ActivePromptRequest.WebPermission(
                        id = UUID.randomUUID().toString(),
                        origin = origin,
                        permissionLabel = typeLabel,
                        permissionKey = typeKey
                    ) { granted, remember ->
                        if (remember && !isPrivate) {
                            scope.launch(Dispatchers.IO) {
                                permissionRepository.saveDecision(origin, typeKey, granted)
                            }
                        }
                        result.complete(
                            if (granted) GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                            else GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        )
                    }
                )
            }
            return result
        }

        override fun onMediaPermissionRequest(
            session: GeckoSession,
            uri: String,
            video: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
            audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
            callback: GeckoSession.PermissionDelegate.MediaCallback
        ) {
            val origin = UrlResolver.extractHost(uri).ifBlank { uri }
            val label = buildString {
                if (!video.isNullOrEmpty()) append("Camera")
                if (!video.isNullOrEmpty() && !audio.isNullOrEmpty()) append(" and ")
                if (!audio.isNullOrEmpty()) append("Microphone")
            }.ifBlank { "Media devices" }

            promptBus.showPrompt(
                ActivePromptRequest.WebPermission(
                    id = UUID.randomUUID().toString(),
                    origin = origin,
                    permissionLabel = label,
                    permissionKey = "media"
                ) { granted, _ ->
                    if (granted) {
                        callback.grant(video?.firstOrNull(), audio?.firstOrNull())
                    } else {
                        callback.reject()
                    }
                }
            )
        }
    }

    private fun permissionTypeLabel(permission: Int): String {
        return when (permission) {
            GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "Location"
            GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "Notifications"
            GeckoSession.PermissionDelegate.PERMISSION_PERSISTENT_STORAGE -> "Persistent storage"
            GeckoSession.PermissionDelegate.PERMISSION_XR -> "Virtual Reality / WebXR"
            GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE,
            GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE -> "Media autoplay"
            GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS -> "Protected media playback"
            else -> "Site permission ($permission)"
        }
    }
}
