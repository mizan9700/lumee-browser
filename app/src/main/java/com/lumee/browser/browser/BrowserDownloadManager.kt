package com.lumee.browser.browser

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.lumee.browser.data.local.db.entities.DownloadEntity
import com.lumee.browser.data.model.DownloadStatus
import com.lumee.browser.data.repository.DownloadRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.mozilla.geckoview.WebResponse
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

class BrowserDownloadManager(
    private val context: Context,
    private val repository: DownloadRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<Long>()
    private val notificationHelper = DownloadNotificationHelper(context.applicationContext)

    private val _liveSpeeds = MutableStateFlow<Map<Long, DownloadSpeedInfo>>(emptyMap())
    val liveSpeeds: StateFlow<Map<Long, DownloadSpeedInfo>> = _liveSpeeds.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun enqueueFromWebResponse(response: WebResponse, isPrivate: Boolean = false) {
        val url = response.uri
        val contentDisposition = response.headers["content-disposition"]
            ?: response.headers["Content-Disposition"]
        val contentType = response.headers["content-type"]
            ?: response.headers["Content-Type"]
            ?: guessMimeType(url)
        val contentLength = (response.headers["content-length"]
            ?: response.headers["Content-Length"])?.toLongOrNull() ?: -1L
        val acceptRanges = (response.headers["accept-ranges"]
            ?: response.headers["Accept-Ranges"])?.contains("bytes", ignoreCase = true) == true

        val fileName = sanitizeFileName(extractFileName(url, contentDisposition, contentType))
        val bodyStream = response.body

        scope.launch {
            val isHttpUrl = url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true)
            val supportsResume = isHttpUrl && (acceptRanges || contentLength > 0)

            val id = repository.insert(
                DownloadEntity(
                    fileName = fileName,
                    url = url,
                    mimeType = contentType,
                    totalBytes = contentLength,
                    downloadedBytes = 0L,
                    status = DownloadStatus.QUEUED.id,
                    supportsResume = supportsResume
                ),
                isPrivate = isPrivate
            )
            _events.tryEmit("Downloading $fileName")

            val job = launch {
                if (bodyStream != null) {
                    executeStreamDownload(id, fileName, contentType, contentLength, bodyStream)
                } else if (isHttpUrl) {
                    executeHttpDownload(id, url, fileName, contentType, resumeFrom = 0L)
                } else {
                    repository.updateCompletion(
                        id = id,
                        status = DownloadStatus.FAILED.id,
                        localUri = null,
                        filePath = null,
                        errorMessage = "Unsupported download source"
                    )
                }
            }
            activeJobs[id] = job
        }
    }

    fun startUrlDownload(
        url: String,
        suggestedMime: String = "application/octet-stream",
        isPrivate: Boolean = false
    ) {
        val fileName = sanitizeFileName(extractFileName(url, null, suggestedMime))
        scope.launch {
            val id = repository.insert(
                DownloadEntity(
                    fileName = fileName,
                    url = url,
                    mimeType = suggestedMime,
                    totalBytes = -1L,
                    downloadedBytes = 0L,
                    status = DownloadStatus.QUEUED.id,
                    supportsResume = url.startsWith("http", ignoreCase = true)
                ),
                isPrivate = isPrivate
            )
            _events.tryEmit("Downloading $fileName")
            val job = launch {
                executeHttpDownload(id, url, fileName, suggestedMime, resumeFrom = 0L)
            }
            activeJobs[id] = job
        }
    }

    fun pauseDownload(id: Long) {
        pausedIds.add(id)
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        _liveSpeeds.update { it - id }
        notificationHelper.cancel(id)
        scope.launch {
            val entity = repository.getById(id) ?: return@launch
            repository.updateProgress(
                id = id,
                downloadedBytes = entity.downloadedBytes,
                totalBytes = entity.totalBytes,
                status = DownloadStatus.PAUSED.id
            )
        }
    }

    fun resumeDownload(id: Long) {
        pausedIds.remove(id)
        scope.launch {
            val entity = repository.getById(id) ?: return@launch
            if (!entity.supportsResume || !entity.url.startsWith("http", ignoreCase = true)) {
                _events.tryEmit("This download source cannot be resumed")
                return@launch
            }
            val job = launch {
                executeHttpDownload(
                    id = id,
                    urlString = entity.url,
                    fileName = entity.fileName,
                    mimeType = entity.mimeType,
                    resumeFrom = entity.downloadedBytes,
                    existingFilePath = entity.filePath,
                    existingUri = entity.localUri
                )
            }
            activeJobs[id] = job
        }
    }

    fun cancelDownload(id: Long) {
        pausedIds.remove(id)
        activeJobs[id]?.cancel()
        activeJobs.remove(id)
        _liveSpeeds.update { it - id }
        notificationHelper.cancel(id)
        scope.launch {
            repository.updateCompletion(
                id = id,
                status = DownloadStatus.CANCELLED.id,
                localUri = null,
                filePath = null,
                errorMessage = "Cancelled by user"
            )
        }
    }

    fun retryDownload(id: Long) {
        scope.launch {
            val entity = repository.getById(id) ?: return@launch
            if (!entity.url.startsWith("http", ignoreCase = true)) return@launch
            val job = launch {
                executeHttpDownload(id, entity.url, entity.fileName, entity.mimeType, resumeFrom = 0L)
            }
            activeJobs[id] = job
        }
    }

    private suspend fun executeStreamDownload(
        id: Long,
        fileName: String,
        mimeType: String,
        totalBytes: Long,
        inputStream: InputStream
    ) {
        var target: DownloadTarget? = null
        try {
            target = createDownloadTarget(fileName, mimeType)
            repository.update(
                repository.getById(id)!!.copy(
                    status = DownloadStatus.DOWNLOADING.id,
                    localUri = target.contentUri?.toString(),
                    filePath = target.file?.absolutePath
                )
            )
            var downloaded = 0L
            var lastNotify = 0L
            val speedCalc = DownloadSpeedCalculator(minSampleIntervalMs = 550L)
            speedCalc.reset(0L, System.currentTimeMillis())
            target.outputStream.use { out ->
                inputStream.use { input ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastNotify >= 550L) {
                            val speedInfo = speedCalc.update(downloaded, totalBytes, now)
                            _liveSpeeds.update { it + (id to speedInfo) }
                            repository.updateProgress(id, downloaded, totalBytes, DownloadStatus.DOWNLOADING.id)
                            notificationHelper.notifyProgress(
                                id = id,
                                fileName = fileName,
                                progressPercent = speedInfo.progressPercent,
                                subtitle = "${DownloadSpeedCalculator.formatFileSize(downloaded)} • ${DownloadSpeedCalculator.formatSpeed(speedInfo.speedBytesPerSec)}"
                            )
                            lastNotify = now
                        }
                    }
                    out.flush()
                }
            }
            finalizeMediaStoreTarget(target)
            val completedEntity = repository.getById(id)
            _liveSpeeds.update { it - id }
            repository.updateProgress(id, downloaded, if (totalBytes > 0) totalBytes else downloaded, DownloadStatus.COMPLETED.id)
            repository.updateCompletion(
                id = id,
                status = DownloadStatus.COMPLETED.id,
                localUri = target.contentUri?.toString(),
                filePath = target.file?.absolutePath,
                errorMessage = null
            )
            val updated = repository.getById(id) ?: completedEntity
            notificationHelper.notifyCompleted(
                id = id,
                fileName = fileName,
                openIntent = updated?.let { buildOpenIntent(it) }
            )
            _events.tryEmit("Downloaded $fileName")
        } catch (ce: CancellationException) {
            _liveSpeeds.update { it - id }
            if (!pausedIds.contains(id)) {
                cleanupFailedTarget(target)
                notificationHelper.cancel(id)
            }
            throw ce
        } catch (e: Exception) {
            _liveSpeeds.update { it - id }
            cleanupFailedTarget(target)
            val errMsg = e.localizedMessage ?: "Download failed"
            repository.updateCompletion(
                id = id,
                status = DownloadStatus.FAILED.id,
                localUri = null,
                filePath = null,
                errorMessage = errMsg
            )
            notificationHelper.notifyFailed(id, fileName, errMsg)
            _events.tryEmit("Download failed: $fileName")
        } finally {
            activeJobs.remove(id)
        }
    }

    private suspend fun executeHttpDownload(
        id: Long,
        urlString: String,
        fileName: String,
        mimeType: String,
        resumeFrom: Long,
        existingFilePath: String? = null,
        existingUri: String? = null
    ) {
        var target: DownloadTarget? = null
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                if (resumeFrom > 0) {
                    setRequestProperty("Range", "bytes=$resumeFrom-")
                }
            }
            val code = connection.responseCode
            val isPartial = code == HttpURLConnection.HTTP_PARTIAL && resumeFrom > 0
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }

            val serverLength = connection.contentLengthLong
            val totalBytes = if (isPartial && serverLength > 0) {
                resumeFrom + serverLength
            } else {
                serverLength
            }
            val supportsRange = connection.getHeaderField("Accept-Ranges")
                ?.contains("bytes", ignoreCase = true) == true || isPartial

            target = if (isPartial) {
                if (existingFilePath != null && File(existingFilePath).exists()) {
                    val f = File(existingFilePath)
                    DownloadTarget(
                        outputStream = FileOutputStream(f, true),
                        file = f,
                        contentUri = existingUri?.let { Uri.parse(it) },
                        isPendingMediaStore = false
                    )
                } else if (existingUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val uri = Uri.parse(existingUri)
                    val stream = context.contentResolver.openOutputStream(uri, "wa")
                        ?: throw IllegalStateException("Unable to append to paused download")
                    DownloadTarget(stream, null, uri, isPendingMediaStore = true)
                } else {
                    createDownloadTarget(fileName, mimeType)
                }
            } else {
                createDownloadTarget(fileName, mimeType)
            }

            val startBytes = if (isPartial) resumeFrom else 0L
            repository.update(
                repository.getById(id)!!.copy(
                    status = DownloadStatus.DOWNLOADING.id,
                    totalBytes = totalBytes,
                    downloadedBytes = startBytes,
                    supportsResume = supportsRange,
                    localUri = target.contentUri?.toString(),
                    filePath = target.file?.absolutePath
                )
            )

            var downloaded = startBytes
            var lastNotify = 0L
            val speedCalc = DownloadSpeedCalculator(minSampleIntervalMs = 550L)
            speedCalc.reset(startBytes, System.currentTimeMillis())
            target.outputStream.use { out ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastNotify >= 550L) {
                            val speedInfo = speedCalc.update(downloaded, totalBytes, now)
                            _liveSpeeds.update { it + (id to speedInfo) }
                            repository.updateProgress(id, downloaded, totalBytes, DownloadStatus.DOWNLOADING.id)
                            notificationHelper.notifyProgress(
                                id = id,
                                fileName = fileName,
                                progressPercent = speedInfo.progressPercent,
                                subtitle = "${DownloadSpeedCalculator.formatFileSize(downloaded)} • ${DownloadSpeedCalculator.formatSpeed(speedInfo.speedBytesPerSec)}"
                            )
                            lastNotify = now
                        }
                    }
                    out.flush()
                }
            }
            finalizeMediaStoreTarget(target)
            _liveSpeeds.update { it - id }
            repository.updateProgress(id, downloaded, if (totalBytes > 0) totalBytes else downloaded, DownloadStatus.COMPLETED.id)
            repository.updateCompletion(
                id = id,
                status = DownloadStatus.COMPLETED.id,
                localUri = target.contentUri?.toString(),
                filePath = target.file?.absolutePath,
                errorMessage = null
            )
            val updated = repository.getById(id)
            notificationHelper.notifyCompleted(
                id = id,
                fileName = fileName,
                openIntent = updated?.let { buildOpenIntent(it) }
            )
            _events.tryEmit("Downloaded $fileName")
        } catch (ce: CancellationException) {
            _liveSpeeds.update { it - id }
            if (!pausedIds.contains(id)) {
                cleanupFailedTarget(target)
                notificationHelper.cancel(id)
            }
            throw ce
        } catch (e: Exception) {
            _liveSpeeds.update { it - id }
            cleanupFailedTarget(target)
            val errMsg = e.localizedMessage ?: "Download failed"
            repository.updateCompletion(
                id = id,
                status = DownloadStatus.FAILED.id,
                localUri = null,
                filePath = null,
                errorMessage = errMsg
            )
            notificationHelper.notifyFailed(id, fileName, errMsg)
            _events.tryEmit("Download failed: $fileName")
        } finally {
            connection?.disconnect()
            activeJobs.remove(id)
        }
    }

    suspend fun deleteRecordAndFile(download: DownloadEntity): Boolean {
        _liveSpeeds.update { it - download.id }
        notificationHelper.cancel(download.id)
        var fileRemoved = false
        runCatching {
            download.filePath?.let { path ->
                val f = File(path)
                if (f.exists()) fileRemoved = f.delete()
            }
            if (!fileRemoved && download.localUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val deleted = context.contentResolver.delete(Uri.parse(download.localUri), null, null)
                fileRemoved = deleted > 0
            }
        }
        repository.delete(download.id)
        return fileRemoved
    }

    fun buildOpenIntent(download: DownloadEntity): Intent? {
        val uri = resolveAccessibleUri(download) ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, download.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareIntent(download: DownloadEntity): Intent? {
        val uri = resolveAccessibleUri(download) ?: return null
        val share = Intent(Intent.ACTION_SEND).apply {
            type = download.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(share, "Share ${download.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun resolveAccessibleUri(download: DownloadEntity): Uri? {
        download.localUri?.let { return Uri.parse(it) }
        download.filePath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                return FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            }
        }
        return null
    }

    private data class DownloadTarget(
        val outputStream: OutputStream,
        val file: File?,
        val contentUri: Uri?,
        val isPendingMediaStore: Boolean
    )

    private fun createDownloadTarget(fileName: String, mimeType: String): DownloadTarget {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { "application/octet-stream" })
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Lumee")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore download entry")
            val stream = resolver.openOutputStream(uri)
                ?: throw IllegalStateException("Unable to open MediaStore output stream")
            return DownloadTarget(stream, null, uri, isPendingMediaStore = true)
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                "Lumee"
            ).apply { mkdirs() }
            val outFile = uniqueFile(dir, fileName)
            return DownloadTarget(
                outputStream = FileOutputStream(outFile),
                file = outFile,
                contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile),
                isPendingMediaStore = false
            )
        }
    }

    private fun finalizeMediaStoreTarget(target: DownloadTarget) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && target.isPendingMediaStore && target.contentUri != null) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            context.contentResolver.update(target.contentUri, values, null, null)
        }
    }

    private fun cleanupFailedTarget(target: DownloadTarget?) {
        if (target == null) return
        runCatching {
            if (target.isPendingMediaStore && target.contentUri != null) {
                context.contentResolver.delete(target.contentUri, null, null)
            } else {
                target.file?.delete()
            }
        }
    }

    private fun uniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val base = fileName.substringBeforeLast('.', fileName)
        val ext = fileName.substringAfterLast('.', "")
        var index = 1
        while (candidate.exists()) {
            val nextName = if (ext.isNotEmpty()) "$base ($index).$ext" else "$base ($index)"
            candidate = File(dir, nextName)
            index++
        }
        return candidate
    }

    companion object {
        fun extractFileName(url: String, contentDisposition: String?, mimeType: String?): String {
            if (!contentDisposition.isNullOrBlank()) {
                val utf8Match = Regex("""filename\*\s*=\s*UTF-8''([^;\r\n]+)""", RegexOption.IGNORE_CASE)
                    .find(contentDisposition)
                if (utf8Match != null) {
                    val decoded = runCatching {
                        URLDecoder.decode(utf8Match.groupValues[1], StandardCharsets.UTF_8.name())
                    }.getOrDefault(utf8Match.groupValues[1])
                    return decoded.trim('"', ' ')
                }
                val plainMatch = Regex("""filename\s*=\s*"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
                    .find(contentDisposition)
                if (plainMatch != null) {
                    return plainMatch.groupValues[1].trim('"', ' ')
                }
            }
            val parsed = runCatching {
                URI(url).path?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            }.getOrNull()
            if (!parsed.isNullOrBlank()) {
                return parsed
            }
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "bin"
            return "lumee_download_${System.currentTimeMillis()}.$ext"
        }

        fun sanitizeFileName(raw: String): String {
            val cleaned = raw.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_").trim()
            return cleaned.ifBlank { "download_${System.currentTimeMillis()}" }
        }

        fun guessMimeType(url: String): String {
            val ext = MimeTypeMap.getFileExtensionFromUrl(url)
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: "application/octet-stream"
        }

        /**
         * Pure stream download helper used both for runtime tests and direct HTTP range transfers.
         */
        fun transferHttpRange(
            urlString: String,
            outputFile: File,
            resumeFrom: Long = 0L,
            maxBytesToRead: Long = Long.MAX_VALUE
        ): Pair<Long, Boolean> {
            val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                if (resumeFrom > 0) {
                    setRequestProperty("Range", "bytes=$resumeFrom-")
                }
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("HTTP $code")
                val isPartial = code == HttpURLConnection.HTTP_PARTIAL && resumeFrom > 0
                val supportsRange = connection.getHeaderField("Accept-Ranges")
                    ?.contains("bytes", ignoreCase = true) == true || isPartial

                var totalWritten = if (isPartial) resumeFrom else 0L
                var sessionRead = 0L
                FileOutputStream(outputFile, isPartial).use { out ->
                    connection.inputStream.use { input ->
                        val buffer = ByteArray(4096)
                        while (sessionRead < maxBytesToRead) {
                            val toRead = minOf(buffer.size.toLong(), maxBytesToRead - sessionRead).toInt()
                            val read = input.read(buffer, 0, toRead)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            totalWritten += read
                            sessionRead += read
                        }
                        out.flush()
                    }
                }
                return totalWritten to supportsRange
            } finally {
                connection.disconnect()
            }
        }
    }
}
