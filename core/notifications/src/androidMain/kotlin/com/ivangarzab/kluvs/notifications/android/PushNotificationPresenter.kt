package com.ivangarzab.kluvs.notifications.android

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
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.notifications.R

/**
 * Shows the app's push notifications on Android: its one channel, and a notification that arrives
 * while the app is in the foreground. What a notification does when tapped is the
 * `PushNotificationManager`'s job; this only deals with Android's notification APIs.
 *
 * A notification that arrives in the background is shown by FCM itself, on [CHANNEL_ID] (the
 * default channel in this module's manifest), and its data comes back as extras on the launcher
 * intent. [show] opens the launcher activity the same way, so the app reads both alike.
 */
internal class PushNotificationPresenter(private val context: Context) {

    /** Creates the notification channel. Safe to call on every app start. */
    fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Shows a notification that arrived while the app is in the foreground. Tapping it opens the app with [data]. */
    fun show(title: String?, body: String?, data: Map<String, String>) {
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
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kluvs_mark_white)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            Bark.d("Showed foreground notification (type: ${data["type"]}, club ID: ${data["club_id"]})")
        } catch (e: SecurityException) {
            Bark.w("Failed to show notification: permission revoked meanwhile. Dropping it.", e)
        }
    }

    private companion object {
        /** Must match the default channel in the manifest, which FCM shows background notifications on. */
        const val CHANNEL_ID = "kluvs_default"
    }
}
