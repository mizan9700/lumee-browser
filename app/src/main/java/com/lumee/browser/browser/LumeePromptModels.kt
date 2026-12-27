package com.lumee.browser.browser

import android.net.Uri
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession

sealed interface ActivePromptRequest {
    val id: String

    data class Alert(
        override val id: String,
        val title: String,
        val message: String,
        val prompt: GeckoSession.PromptDelegate.AlertPrompt,
        val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
    ) : ActivePromptRequest

    data class Confirm(
        override val id: String,
        val title: String,
        val message: String,
        val positiveLabel: String,
        val negativeLabel: String,
        val prompt: GeckoSession.PromptDelegate.ButtonPrompt,
        val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
    ) : ActivePromptRequest

    data class TextInput(
        override val id: String,
        val title: String,
        val message: String,
        val defaultValue: String,
        val prompt: GeckoSession.PromptDelegate.TextPrompt,
        val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
    ) : ActivePromptRequest

    data class HttpAuth(
        override val id: String,
        val title: String,
        val message: String,
        val usernameOnly: Boolean,
        val prompt: GeckoSession.PromptDelegate.AuthPrompt,
        val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
    ) : ActivePromptRequest

    data class Choice(
        override val id: String,
        val title: String,
        val message: String,
        val multiple: Boolean,
        val choices: List<GeckoSession.PromptDelegate.ChoicePrompt.Choice>,
        val prompt: GeckoSession.PromptDelegate.ChoicePrompt,
        val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
    ) : ActivePromptRequest

    data class Popup(
        override val id: String,
        val targetUri: String,
        val prompt: GeckoSession.PromptDelegate.PopupPrompt,
        val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
    ) : ActivePromptRequest

    data class FileUpload(
        override val id: String,
        val mimeTypes: List<String>,
        val allowMultiple: Boolean,
        val prompt: GeckoSession.PromptDelegate.FilePrompt,
        val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
    ) : ActivePromptRequest

    data class WebPermission(
        override val id: String,
        val origin: String,
        val permissionLabel: String,
        val permissionKey: String,
        val onDecision: (granted: Boolean, remember: Boolean) -> Unit
    ) : ActivePromptRequest

    data class AndroidRuntimePermission(
        override val id: String,
        val origin: String,
        val permissions: Array<String>,
        val callback: GeckoSession.PermissionDelegate.Callback
    ) : ActivePromptRequest

    data class ExternalAppLaunch(
        override val id: String,
        val uri: String,
        val scheme: String
    ) : ActivePromptRequest
}

data class FileUploadCompletion(
    val uris: Array<Uri>
)
