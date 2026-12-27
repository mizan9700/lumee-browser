package com.lumee.browser.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumee.browser.R

/**
 * Centralized official Lumee brand logo component backed by
 * `@drawable/lumee_logo_official`, preserving exact proportions and gradients.
 */
@Composable
fun LumeeLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    @Suppress("UNUSED_PARAMETER") isPrivate: Boolean = false
) {
    Image(
        painter = painterResource(id = R.drawable.lumee_logo_official),
        contentDescription = "Lumee logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
