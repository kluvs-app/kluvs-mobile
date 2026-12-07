package com.ivangarzab.kluvs.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.ui.MainActivity

/**
 * The app's push notifications on Android: its one channel, showing a notification that arrives
 * while the app is in the foreground, and reading a tapped notification's data back from the
 * intent that opens [MainActivity].
 *
 * A notification that arrives in the background is shown by FCM itself, on [CHANNEL_ID] (set as
 * the default channel in the manifest), and its data keys come back as extras on the launcher
 * intent. A foreground one is shown by [show] with the same keys as extras, so [MainActivity]
 * reads both the same way, through [payloadFrom].
 */
internal object PushNotifications {

    const val CHANNEL_ID = "kluvs_default"

    /** The data keys a notification carries for its tap: all string values. */
    private val PAYLOAD_KEYS = listOf("type", "club_id", "session_id", "discussion_id")

    /** Creates the notification channel. Safe to call on every app start. */
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Shows a notification that arrived while the app is in the foreground. Tapping it opens [MainActivity] with [data]. */
    fun show(context: Context, title: String?, body: String?, data: Map<String, String>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Bark.d("Not showing notification: permission not granted (type: ${data["type"]})")
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.filterKeys { it in PAYLOAD_KEYS }.forEach { (key, value) -> putExtra(key, value) }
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

    /** A tapped notification's data from the intent's extras, or null when the intent isn't from one. */
    fun payloadFrom(extras: Bundle?): Map<String, String>? {
        if (extras == null) return null
        val payload = PAYLOAD_KEYS.mapNotNull { key -> extras.getString(key)?.let { key to it } }.toMap()
        return payload.takeIf { it.containsKey("type") }
    }
}
