package com.lumee.browser.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumee.browser.browser.UrlResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object FaviconCache {
    private val memoryCache = LruCache<String, Bitmap>(32)

    fun trimMemoryCache(maxSize: Int) {
        if (maxSize <= 0) {
            memoryCache.evictAll()
        } else {
            memoryCache.trimToSize(maxSize)
        }
    }

    suspend fun loadForUrl(context: Context, pageUrl: String): Bitmap? {
        val host = UrlResolver.extractHost(pageUrl).lowercase()
        if (host.isBlank()) return null

        memoryCache.get(host)?.let { return it }

        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "favicons").apply { mkdirs() }
            val diskFile = File(cacheDir, "${host.hashCode()}.png")
            if (diskFile.exists() && diskFile.length() > 0) {
                val decoded = BitmapFactory.decodeFile(diskFile.absolutePath)
                if (decoded != null) {
                    memoryCache.put(host, decoded)
                    return@withContext decoded
                }
            }

            val scheme = if (pageUrl.startsWith("http://", ignoreCase = true)) "http" else "https"
            val candidates = listOf(
                "$scheme://$host/apple-touch-icon.png",
                "$scheme://$host/favicon.ico"
            )
            for (iconUrl in candidates) {
                val decoded = fetchBitmap(iconUrl)
                if (decoded != null) {
                    val bmp = downscaleFavicon(decoded, maxPx = 96)
                    memoryCache.put(host, bmp)
                    runCatching {
                        FileOutputStream(diskFile).use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
                        }
                    }
                    return@withContext bmp
                }
            }
            null
        }
    }

    private fun downscaleFavicon(bitmap: Bitmap, maxPx: Int): Bitmap {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        if (maxDim <= maxPx || maxDim <= 0) return bitmap
        val scale = maxPx.toFloat() / maxDim.toFloat()
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val scaled = runCatching { Bitmap.createScaledBitmap(bitmap, w, h, true) }.getOrDefault(bitmap)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun fetchBitmap(iconUrl: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(iconUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "LumeeBrowser/1.0")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

@Composable
fun FaviconAvatar(
    url: String,
    badge: String,
    accentHex: Long,
    isPrivate: Boolean = false,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var favicon by remember(url) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(url) {
        favicon = FaviconCache.loadForUrl(context, url)
    }

    val containerBg = if (isPrivate) {
        Color(0xFF281C48)
    } else {
        Color(accentHex).copy(alpha = 0.13f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg),
        contentAlignment = Alignment.Center
    ) {
        val bmp = favicon
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Text(
                text = badge,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isPrivate) Color(0xFFC084FC) else Color(accentHex)
            )
        }
    }
}
