package com.lumee.browser.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.ui.theme.LocalLumeeGlassPalette
import com.lumee.browser.ui.theme.PrivateAccent
import com.lumee.browser.ui.theme.lumeePressScale

@Composable
fun LumeeSearchBar(
    searchEngine: SearchEngine,
    isPrivate: Boolean,
    isVoiceSearchAvailable: Boolean,
    onSearchClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onVisualSearchClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalLumeeGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .lumeePressScale(interactionSource, pressedScale = 0.985f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onSearchClick
            ),
        shape = RoundedCornerShape(28.dp),
        color = if (isPrivate) Color(0xCC22183C) else glass.floatingFill,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPrivate) PrivateAccent.copy(alpha = 0.45f) else glass.glassBorder
        ),
        shadowElevation = 4.dp,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(searchEngine.accentHex).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = searchEngine.shortBadge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(searchEngine.accentHex)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Search ${searchEngine.displayName} or enter URL",
                style = MaterialTheme.typography.bodyLarge,
                color = if (isPrivate) Color(0xFFD8CCFF)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isVoiceSearchAvailable) {
                IconButton(
                    onClick = onVoiceSearchClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice search",
                        tint = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = onVisualSearchClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = "Visual Search",
                    tint = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
