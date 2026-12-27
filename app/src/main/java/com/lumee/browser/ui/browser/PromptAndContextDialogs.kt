package com.lumee.browser.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.browser.ActivePromptRequest
import com.lumee.browser.data.model.ContextMenuPayload
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoSession

@Composable
fun ActivePromptHost(
    prompt: ActivePromptRequest?,
    onDismiss: () -> Unit,
    onLaunchExternalApp: (String) -> Unit
) {
    if (prompt == null) return

    when (prompt) {
        is ActivePromptRequest.Alert -> {
            AlertDialog(
                onDismissRequest = {
                    prompt.result.complete(prompt.prompt.dismiss())
                    onDismiss()
                },
                title = { Text(prompt.title) },
                text = { Text(prompt.message) },
                confirmButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.dismiss())
                        onDismiss()
                    }) { Text("OK") }
                }
            )
        }

        is ActivePromptRequest.Confirm -> {
            AlertDialog(
                onDismissRequest = {
                    prompt.result.complete(prompt.prompt.dismiss())
                    onDismiss()
                },
                title = { Text(prompt.title) },
                text = { Text(prompt.message) },
                confirmButton = {
                    TextButton(onClick = {
                        prompt.result.complete(
                            prompt.prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.POSITIVE)
                        )
                        onDismiss()
                    }) { Text(prompt.positiveLabel) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        prompt.result.complete(
                            prompt.prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.NEGATIVE)
                        )
                        onDismiss()
                    }) { Text(prompt.negativeLabel) }
                }
            )
        }

        is ActivePromptRequest.TextInput -> {
            var value by remember(prompt.id) { mutableStateOf(prompt.defaultValue) }
            AlertDialog(
                onDismissRequest = {
                    prompt.result.complete(prompt.prompt.dismiss())
                    onDismiss()
                },
                title = { Text(prompt.title) },
                text = {
                    Column {
                        if (prompt.message.isNotBlank()) {
                            Text(prompt.message)
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        OutlinedTextField(
                            value = value,
                            onValueChange = { value = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.confirm(value))
                        onDismiss()
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.dismiss())
                        onDismiss()
                    }) { Text("Cancel") }
                }
            )
        }

        is ActivePromptRequest.HttpAuth -> {
            var username by remember(prompt.id) { mutableStateOf("") }
            var password by remember(prompt.id) { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = {
                    prompt.result.complete(prompt.prompt.dismiss())
                    onDismiss()
                },
                title = { Text(prompt.title) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (prompt.message.isNotBlank()) {
                            Text(prompt.message)
                        }
                        if (!prompt.usernameOnly) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.confirm(username, password))
                        onDismiss()
                    }) { Text("Sign in") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.dismiss())
                        onDismiss()
                    }) { Text("Cancel") }
                }
            )
        }

        is ActivePromptRequest.Choice -> {
            val selectedIds = remember(prompt.id) {
                mutableStateListOf<String>().apply {
                    prompt.choices.filter { it.selected }.forEach { add(it.id) }
                }
            }
            AlertDialog(
                onDismissRequest = {
                    prompt.result.complete(prompt.prompt.dismiss())
                    onDismiss()
                },
                title = { Text(prompt.title) },
                text = {
                    LazyColumn {
                        itemsIndexed(prompt.choices) { _, choice ->
                            val isSelected = choice.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !choice.disabled) {
                                        if (prompt.multiple) {
                                            if (isSelected) selectedIds.remove(choice.id)
                                            else selectedIds.add(choice.id)
                                        } else {
                                            prompt.result.complete(prompt.prompt.confirm(choice.id))
                                            onDismiss()
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (prompt.multiple) {
                                    Checkbox(
                                        checked = isSelected,
                                        enabled = !choice.disabled,
                                        onCheckedChange = null
                                    )
                                } else {
                                    RadioButton(
                                        selected = isSelected,
                                        enabled = !choice.disabled,
                                        onClick = null
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = choice.label,
                                    color = if (choice.disabled) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    if (prompt.multiple) {
                        TextButton(onClick = {
                            prompt.result.complete(prompt.prompt.confirm(selectedIds.toTypedArray()))
                            onDismiss()
                        }) { Text("Done") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.dismiss())
                        onDismiss()
                    }) { Text("Cancel") }
                }
            )
        }

        is ActivePromptRequest.Popup -> {
            AlertDialog(
                onDismissRequest = {
                    prompt.result.complete(prompt.prompt.dismiss())
                    onDismiss()
                },
                title = { Text("Pop-up blocked") },
                text = {
                    Text(
                        "This site wants to open a pop-up window:\n${prompt.targetUri}",
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.confirm(AllowOrDeny.ALLOW))
                        onDismiss()
                    }) { Text("Allow") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        prompt.result.complete(prompt.prompt.confirm(AllowOrDeny.DENY))
                        onDismiss()
                    }) { Text("Block") }
                }
            )
        }

        is ActivePromptRequest.WebPermission -> {
            var rememberChoice by remember(prompt.id) { mutableStateOf(true) }
            AlertDialog(
                onDismissRequest = {
                    prompt.onDecision(false, false)
                    onDismiss()
                },
                title = { Text("Allow ${prompt.permissionLabel}?") },
                text = {
                    Column {
                        Text("${prompt.origin} is requesting access to ${prompt.permissionLabel}.")
                        if (prompt.permissionKey != "media") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { rememberChoice = !rememberChoice }
                            ) {
                                Checkbox(
                                    checked = rememberChoice,
                                    onCheckedChange = { rememberChoice = it }
                                )
                                Text("Remember my decision for this site")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        prompt.onDecision(true, rememberChoice)
                        onDismiss()
                    }) { Text("Allow") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        prompt.onDecision(false, rememberChoice)
                        onDismiss()
                    }) { Text("Block") }
                }
            )
        }

        is ActivePromptRequest.ExternalAppLaunch -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Open external app?") },
                text = {
                    Text(
                        "Lumee wants to open an external application for:\n${prompt.uri}",
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onLaunchExternalApp(prompt.uri)
                        onDismiss()
                    }) { Text("Open") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }

        // Handled via ActivityResultContracts in MainActivity
        is ActivePromptRequest.FileUpload,
        is ActivePromptRequest.AndroidRuntimePermission -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkContextMenuSheet(
    payload: ContextMenuPayload?,
    onDismiss: () -> Unit,
    onOpenNewTab: (String) -> Unit,
    onOpenPrivateTab: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onDownloadUrl: (String) -> Unit
) {
    if (payload == null) return
    val targetUrl = payload.linkUrl ?: payload.srcUrl ?: return

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = payload.title?.takeIf { it.isNotBlank() } ?: targetUrl,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            if (!payload.title.isNullOrBlank()) {
                Text(
                    text = targetUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            HorizontalDivider()
            if (payload.linkUrl != null) {
                ListItem(
                    headlineContent = { Text("Open in new tab") },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onOpenNewTab(payload.linkUrl)
                        onDismiss()
                    }
                )
                ListItem(
                    headlineContent = { Text("Open in private tab") },
                    leadingContent = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onOpenPrivateTab(payload.linkUrl)
                        onDismiss()
                    }
                )
            }
            ListItem(
                headlineContent = { Text("Copy link address") },
                leadingContent = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                modifier = Modifier.clickable {
                    onCopyUrl(targetUrl)
                    onDismiss()
                }
            )
            ListItem(
                headlineContent = { Text("Share") },
                leadingContent = { Icon(Icons.Rounded.Share, contentDescription = null) },
                modifier = Modifier.clickable {
                    onShareUrl(targetUrl)
                    onDismiss()
                }
            )
            if (payload.srcUrl != null || payload.linkUrl != null) {
                ListItem(
                    headlineContent = { Text(if (payload.isImage) "Download image" else "Download link") },
                    leadingContent = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onDownloadUrl(payload.srcUrl ?: payload.linkUrl!!)
                        onDismiss()
                    }
                )
            }
        }
    }
}
