package com.ivangarzab.kluvs.notifications.android

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.notifications.NotificationType
import com.ivangarzab.kluvs.notifications.R

/**
 * Shows the app's push notifications on Android: its channels, and a notification that arrives
 * while the app is in the foreground. What a notification does when tapped is the
 * `PushNotificationManager`'s job; this only deals with Android's notification APIs.
 *
 * The server names the channel of each notification. One that arrives in the background is shown by
 * FCM itself, and its data comes back as extras on the launcher intent. [show] opens the launcher
 * activity the same way, so the app reads both alike.
 */
internal class PushNotificationPresenter(private val context: Context) {

    /**
     * Creates the notification channels, one per [NotificationType], and deletes 0.3.0's
     * single one. Safe to call on every app start.
     */
    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannelGroups(
            listOf(
                NotificationChannelGroup(GROUP_POSTS, context.getString(R.string.notification_group_posts)),
                NotificationChannelGroup(GROUP_REMINDERS, context.getString(R.string.notification_group_reminders)),
                NotificationChannelGroup(GROUP_CLUB, context.getString(R.string.notification_group_club))
            )
        )
        manager.createNotificationChannels(
            listOf(
                channel(
                    NotificationType.NEW_DISCUSSION_POST,
                    GROUP_POSTS,
                    R.string.notification_channel_discussion_posts,
                    R.string.notification_channel_discussion_posts_description
                ),
                channel(
                    NotificationType.DISCUSSION_REMINDER_24H,
                    GROUP_REMINDERS,
                    R.string.notification_channel_reminder_24h,
                    R.string.notification_channel_reminder_24h_description,
                    NotificationManager.IMPORTANCE_HIGH
                ),
                channel(
                    NotificationType.DISCUSSION_REMINDER_1H,
                    GROUP_REMINDERS,
                    R.string.notification_channel_reminder_1h,
                    R.string.notification_channel_reminder_1h_description,
                    NotificationManager.IMPORTANCE_HIGH
                ),
                channel(
                    NotificationType.NEW_DISCUSSION,
                    GROUP_CLUB,
                    R.string.notification_channel_new_discussions,
                    R.string.notification_channel_new_discussions_description
                ),
                channel(
                    NotificationType.SESSION_STARTED,
                    GROUP_CLUB,
                    R.string.notification_channel_new_book,
                    R.string.notification_channel_new_book_description
                ),
                channel(
                    NotificationType.MEMBER_JOINED,
                    GROUP_CLUB,
                    R.string.notification_channel_new_members,
                    R.string.notification_channel_new_members_description
                )
            )
        )
        manager.deleteNotificationChannel(LEGACY_CHANNEL)
    }

    /** A channel in [groupId]: Android's settings list channels without a group under "Other". */
    @RequiresApi(Build.VERSION_CODES.O)
    private fun channel(
        id: String,
        groupId: String,
        @StringRes nameRes: Int,
        @StringRes descriptionRes: Int,
        importance: Int = NotificationManager.IMPORTANCE_DEFAULT
    ) = NotificationChannel(id, context.getString(nameRes), importance).apply {
        group = groupId
        description = context.getString(descriptionRes)
    }

    /**
     * Shows a notification that arrived while the app is in the foreground, on [channelId], or on
     * [FALLBACK_CHANNEL] if that's missing or the app has no such channel. Tapping it opens
     * the app with [data].
     */
    fun show(title: String?, body: String?, channelId: String?, data: Map<String, String>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Bark.d("Not showing notification: permission not granted (type: ${data["type"]})")
            return
        }
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.forEach { (key, value) -> putExtra(key, value) }
        }
        if (intent == null) {
            Bark.w("Not showing notification: the app has no launcher activity (type: ${data["type"]})")
            return
        }
        val notificationId = System.currentTimeMillis().toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificationManager = NotificationManagerCompat.from(context)
        val channel = channelId?.takeIf { notificationManager.getNotificationChannelCompat(it) != null } ?: FALLBACK_CHANNEL
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_kluvs_mark_white)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            notificationManager.notify(notificationId, notification)
            Bark.d("Showed foreground notification (type: ${data["type"]}, club ID: ${data["club_id"]}, channel: $channel)")
        } catch (e: SecurityException) {
            Bark.w("Failed to show notification: permission revoked meanwhile. Dropping it.", e)
        }
    }

    private companion object {
        /** For a notification that names no channel the app has. Also the default channel in the manifest. */
        const val FALLBACK_CHANNEL = NotificationType.NEW_DISCUSSION

        const val GROUP_POSTS = "posts"
        const val GROUP_REMINDERS = "reminders"
        const val GROUP_CLUB = "club"

        /** The only channel in 0.3.0. */
        const val LEGACY_CHANNEL = "kluvs_default"
    }
}
