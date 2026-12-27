package com.lumee.browser.browser

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.lumee.browser.data.model.SearchEngine
import com.lumee.browser.data.model.VisualSearchProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class VisualSearchTempCapture(
    val file: File,
    val contentUri: Uri
)

data class VisualSearchSelection(
    val imageUri: Uri,
    val tempFilePath: String?,
    val fromCamera: Boolean,
    val previewBitmap: Bitmap?
)

data class VisualSearchUploadSession(
    val tabId: String,
    val imageUri: Uri,
    val tempFilePath: String?,
    val provider: VisualSearchProvider,
    val isPrivate: Boolean,
    val previewBitmap: Bitmap?
)

/**
 * Pure provider resolution & disclosure logic for Visual Search.
 * Preserves the user's text search engine untouched while supporting Bing Visual Search
 * and Google Lens honestly, with clear fallback disclosures for Yahoo/DuckDuckGo.
 */
object VisualSearchResolver {
    fun effectiveProvider(
        textSearchEngine: SearchEngine,
        configuredVisualProvider: VisualSearchProvider
    ): VisualSearchProvider {
        return when (textSearchEngine) {
            SearchEngine.BING,
            SearchEngine.GOOGLE,
            SearchEngine.YAHOO,
            SearchEngine.DUCKDUCKGO -> configuredVisualProvider
        }
    }

    fun fallbackDisclosure(
        textSearchEngine: SearchEngine,
        effectiveProvider: VisualSearchProvider
    ): String? {
        return when (textSearchEngine) {
            SearchEngine.YAHOO, SearchEngine.DUCKDUCKGO ->
                "${textSearchEngine.displayName} does not provide a direct web image-upload workflow; using ${effectiveProvider.displayName} instead."
            else -> null
        }
    }
}

object VisualSearchTempStorage {
    private const val DIR_NAME = "visual_search"

    fun isCameraCaptureAvailable(context: Context): Boolean {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val matches = context.packageManager.queryIntentActivities(
            intent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        return matches.isNotEmpty()
    }

    fun createTempCapture(context: Context): VisualSearchTempCapture {
        val dir = File(context.cacheDir, DIR_NAME).apply { mkdirs() }
        val file = File(dir, "capture_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return VisualSearchTempCapture(file = file, contentUri = uri)
    }

    fun deleteTempFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    fun cleanupAllTempFiles(context: Context, maxAgeMs: Long = 0L) {
        val dir = File(context.cacheDir, DIR_NAME)
        if (!dir.exists()) return
        val cutoff = if (maxAgeMs <= 0L) Long.MAX_VALUE else System.currentTimeMillis() - maxAgeMs
        dir.listFiles()?.forEach { file ->
            if (maxAgeMs <= 0L || file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    suspend fun decodePreviewBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 720
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDimensionPx * 2 ||
                (bounds.outHeight / sampleSize) > maxDimensionPx * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { exifStream ->
                val exif = ExifInterface(exifStream)
                when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            val oriented = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                val rotated = Bitmap.createBitmap(
                    decoded, 0, 0, decoded.width, decoded.height, matrix, true
                )
                if (rotated !== decoded) decoded.recycle()
                rotated
            } else {
                decoded
            }

            val maxDim = maxOf(oriented.width, oriented.height)
            if (maxDim > maxDimensionPx) {
                val scale = maxDimensionPx.toFloat() / maxDim.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    oriented,
                    (oriented.width * scale).toInt().coerceAtLeast(1),
                    (oriented.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== oriented) oriented.recycle()
                scaled
            } else {
                oriented
            }
        }.getOrNull()
    }
}
