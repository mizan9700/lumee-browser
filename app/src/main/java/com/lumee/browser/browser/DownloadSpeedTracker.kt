package com.lumee.browser.browser

import java.util.Locale
import kotlin.math.roundToLong

data class DownloadSpeedInfo(
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long? = null,
    val progressPercent: Int? = null
)

/**
 * Computes real smoothed download speed (bytes/sec) and remaining time (ETA) from
 * monotonic downloaded byte deltas over elapsed time. Never fabricates percentage or ETA
 * when total size is unknown (`totalBytes <= 0`).
 */
class DownloadSpeedCalculator(
    private val minSampleIntervalMs: Long = 500L,
    private val smoothingAlpha: Double = 0.35
) {
    private var lastBytes: Long = 0L
    private var lastTimestampMs: Long = -1L
    private var smoothedSpeedBps: Double = 0.0
    private var currentInfo: DownloadSpeedInfo = DownloadSpeedInfo()

    fun reset(initialBytes: Long = 0L, nowMs: Long = System.currentTimeMillis()) {
        lastBytes = initialBytes.coerceAtLeast(0L)
        lastTimestampMs = nowMs
        smoothedSpeedBps = 0.0
        currentInfo = DownloadSpeedInfo()
    }

    fun update(downloadedBytes: Long, totalBytes: Long, nowMs: Long): DownloadSpeedInfo {
        val safeBytes = downloadedBytes.coerceAtLeast(0L)
        val pct = if (totalBytes > 0L) {
            ((safeBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else {
            null
        }

        if (lastTimestampMs < 0L) {
            lastBytes = safeBytes
            lastTimestampMs = nowMs
            currentInfo = DownloadSpeedInfo(
                speedBytesPerSec = 0L,
                etaSeconds = null,
                progressPercent = pct
            )
            return currentInfo
        }

        val elapsedMs = nowMs - lastTimestampMs
        if (elapsedMs < minSampleIntervalMs) {
            currentInfo = currentInfo.copy(progressPercent = pct)
            return currentInfo
        }

        val deltaBytes = (safeBytes - lastBytes).coerceAtLeast(0L)
        val instantBps = (deltaBytes.toDouble() * 1000.0) / elapsedMs.toDouble()

        smoothedSpeedBps = when {
            deltaBytes == 0L && elapsedMs >= 1500L -> 0.0
            smoothedSpeedBps <= 0.0 -> instantBps
            else -> smoothingAlpha * instantBps + (1.0 - smoothingAlpha) * smoothedSpeedBps
        }

        lastBytes = safeBytes
        lastTimestampMs = nowMs

        val roundedBps = smoothedSpeedBps.roundToLong().coerceAtLeast(0L)
        val eta = if (totalBytes > 0L && roundedBps > 0L && safeBytes < totalBytes) {
            ((totalBytes - safeBytes) / roundedBps).coerceAtLeast(1L)
        } else {
            null
        }

        currentInfo = DownloadSpeedInfo(
            speedBytesPerSec = roundedBps,
            etaSeconds = eta,
            progressPercent = pct
        )
        return currentInfo
    }

    companion object {
        fun formatSpeed(bytesPerSec: Long): String {
            if (bytesPerSec <= 0L) return "Waiting..."
            return when {
                bytesPerSec < 1024L -> "$bytesPerSec B/s"
                bytesPerSec < 1024L * 1024L ->
                    String.format(Locale.US, "%.1f KB/s", bytesPerSec / 1024.0)
                else ->
                    String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024.0 * 1024.0))
            }
        }

        fun formatFileSize(bytes: Long): String {
            val safe = bytes.coerceAtLeast(0L)
            return when {
                safe < 1024L -> "$safe B"
                safe < 1024L * 1024L ->
                    String.format(Locale.US, "%.1f KB", safe / 1024.0)
                safe < 1024L * 1024L * 1024L ->
                    String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
                else ->
                    String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            }
        }

        fun formatRemainingTime(seconds: Long): String {
            val clamped = seconds.coerceAtLeast(0L)
            val hours = clamped / 3600L
            val mins = (clamped % 3600L) / 60L
            val secs = clamped % 60L
            return if (hours > 0L) {
                String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
            } else {
                String.format(Locale.US, "%02d:%02d", mins, secs)
            }
        }
    }
}
