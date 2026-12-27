package com.lumee.browser.domain.usecase

import android.content.Intent
import com.lumee.browser.browser.BrowserDownloadManager
import com.lumee.browser.browser.DownloadSpeedInfo
import com.lumee.browser.data.local.db.entities.DownloadEntity
import com.lumee.browser.data.repository.DownloadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ManageDownloadsUseCase @Inject constructor(
    private val repository: DownloadRepository,
    private val downloadManager: BrowserDownloadManager
) {
    fun observeAll(): Flow<List<DownloadEntity>> = repository.observeDownloads()
    fun observeSpeeds(): StateFlow<Map<Long, DownloadSpeedInfo>> = downloadManager.liveSpeeds
    fun startUrlDownload(url: String, isPrivate: Boolean = false) =
        downloadManager.startUrlDownload(url, isPrivate = isPrivate)
    fun pause(id: Long) = downloadManager.pauseDownload(id)
    fun resume(id: Long) = downloadManager.resumeDownload(id)
    fun cancel(id: Long) = downloadManager.cancelDownload(id)
    fun retry(id: Long) = downloadManager.retryDownload(id)
    suspend fun deleteRecord(id: Long) = repository.delete(id)
    suspend fun deleteRecordAndFile(download: DownloadEntity): Boolean =
        downloadManager.deleteRecordAndFile(download)
    suspend fun clearFinished() = repository.clearFinished()
    fun clearPrivateDownloads() = repository.clearPrivateDownloads()
    fun buildOpenIntent(download: DownloadEntity): Intent? = downloadManager.buildOpenIntent(download)
    fun buildShareIntent(download: DownloadEntity): Intent? = downloadManager.buildShareIntent(download)
}
