package com.lumee.browser.browser

import com.lumee.browser.data.model.ContextMenuPayload
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrowserPromptBus @Inject constructor() {
    private val _activePrompt = MutableStateFlow<ActivePromptRequest?>(null)
    val activePrompt: StateFlow<ActivePromptRequest?> = _activePrompt.asStateFlow()

    private val _contextMenu = MutableStateFlow<ContextMenuPayload?>(null)
    val contextMenu: StateFlow<ContextMenuPayload?> = _contextMenu.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _externalLaunchEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val externalLaunchEvents: SharedFlow<String> = _externalLaunchEvents.asSharedFlow()

    fun showPrompt(request: ActivePromptRequest) {
        _activePrompt.value = request
    }

    fun dismissPrompt() {
        _activePrompt.value = null
    }

    fun showContextMenu(payload: ContextMenuPayload) {
        _contextMenu.value = payload
    }

    fun dismissContextMenu() {
        _contextMenu.value = null
    }

    fun emitMessage(message: String) {
        _toastMessages.tryEmit(message)
    }

    fun emitExternalLaunch(uri: String) {
        _externalLaunchEvents.tryEmit(uri)
    }
}
