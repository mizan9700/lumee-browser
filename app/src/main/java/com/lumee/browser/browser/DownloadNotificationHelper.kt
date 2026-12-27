package com.lumee.browser.browser

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lumee.browser.R

class DownloadNotificationHelper(private val context: Context) {

    private val channelId = "lumee_downloads"
    private val manager: NotificationManagerCompat by lazy { NotificationManagerCompat.from(context) }

    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val sysMgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (sysMgr != null && sysMgr.getNotificationChannel(channelId) == null) {
                val channel = NotificationChannel(
                    channelId,
                    "Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows progress and completion status for Lumee file downloads."
                }
                sysMgr.createNotificationChannel(channel)
            }
        }
    }

    private fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        return runCatching { manager.areNotificationsEnabled() }.getOrDefault(true)
    }

    fun notifyProgress(id: Long, fileName: String, progressPercent: Int?, subtitle: String) {
        if (!canNotify()) return
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.lumee_logo_official)
            .setContentTitle(fileName)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(100, progressPercent ?: 0, progressPercent == null)

        runCatching { manager.notify(notificationIdFor(id), builder.build()) }
    }

    fun notifyCompleted(id: Long, fileName: String, openIntent: Intent?) {
        if (!canNotify()) return
        val pendingOpen = openIntent?.let { intent ->
            PendingIntent.getActivity(
                context,
                notificationIdFor(id),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.lumee_logo_official)
            .setContentTitle(fileName)
            .setContentText("Download complete")
            .setOngoing(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setProgress(0, 0, false)
            .apply {
                if (pendingOpen != null) setContentIntent(pendingOpen)
            }

        runCatching { manager.notify(notificationIdFor(id), builder.build()) }
    }

    fun notifyFailed(id: Long, fileName: String, reason: String) {
        if (!canNotify()) return
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.lumee_logo_official)
            .setContentTitle(fileName)
            .setContentText("Download failed: $reason")
            .setOngoing(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setProgress(0, 0, false)

        runCatching { manager.notify(notificationIdFor(id), builder.build()) }
    }

    fun cancel(id: Long) {
        runCatching { manager.cancel(notificationIdFor(id)) }
    }

    private fun notificationIdFor(id: Long): Int = 40_000 + (kotlin.math.abs(id) % 10_000).toInt()
}
