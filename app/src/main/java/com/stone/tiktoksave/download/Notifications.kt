package com.stone.tiktoksave.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import com.stone.tiktoksave.IntentKeys
import com.stone.tiktoksave.R
import java.util.UUID

/**
 * Builds the app's notifications. Every function takes a context whose resources use the app
 * language, so the text follows the language chosen in Settings.
 */
object Notifications {
    private const val CHANNEL_PROGRESS = "download_progress"
    private const val CHANNEL_RESULT = "download_result"

    /** Creates the channels, or renames them when the language changed (the same ids just update the names). */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PROGRESS,
                context.getString(R.string.channel_progress_name),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RESULT,
                context.getString(R.string.channel_result_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    /** Progress notification of the foreground service, with a Cancel button. percent = null: unknown. */
    fun foregroundInfo(
        context: Context,
        workId: UUID,
        notificationId: Int,
        text: String,
        percent: Int?
    ): ForegroundInfo {
        val cancel = WorkManager.getInstance(context).createCancelPendingIntent(workId)
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_downloading_title))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent(context))
            .addAction(0, context.getString(R.string.action_cancel), cancel)
        if (percent != null && percent >= 0) {
            builder.setProgress(100, percent, false)
        } else {
            builder.setProgress(0, 0, true)
        }
        return ForegroundInfo(notificationId, builder.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    /** Tapping opens the downloaded file. The "Open app" button opens the main screen. */
    fun notifyDone(context: Context, id: Int, title: String, uri: Uri, mime: String) {
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        val pending = PendingIntent.getActivity(
            context, id, view, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_done_title))
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .addAction(0, context.getString(R.string.notif_action_open_app), openAppIntent(context))
            .build()
        post(context, id, notification)
    }

    fun notifyFailed(context: Context, id: Int, message: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_failed_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .build()
        post(context, id, notification)
    }

    /**
     * A background share found a post with several photos. Tapping the notification opens the app with
     * the link already pasted and processed, so the user can pick photos or download them all.
     */
    fun notifyOpenApp(context: Context, id: Int, url: String, photoCount: Int) {
        val launch = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent())
            .putExtra(IntentKeys.SHARED_URL, url)
        val pending = PendingIntent.getActivity(
            context, id, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_photos_title))
            .setContentText(context.getString(R.string.notif_photos_text, photoCount))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        post(context, id, notification)
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()
        return PendingIntent.getActivity(
            context, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun post(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // Notification permission not granted: ignore, the download still completes.
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
