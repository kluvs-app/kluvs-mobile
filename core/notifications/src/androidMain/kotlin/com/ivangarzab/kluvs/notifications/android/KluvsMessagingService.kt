package com.ivangarzab.kluvs.notifications.android

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import org.koin.android.ext.android.inject

/**
 * Receives FCM events: a new token for this device, which goes to [PushNotificationManager], and
 * messages that arrive while the app is in the foreground (FCM shows background ones in the tray
 * itself), which [PushNotificationPresenter] shows.
 */
internal class KluvsMessagingService : FirebaseMessagingService() {

    private val pushNotificationManager: PushNotificationManager by inject()
    private val presenter: PushNotificationPresenter by inject()

    override fun onNewToken(token: String) {
        Bark.i("FCM issued a new push token")
        pushNotificationManager.onPushTokenChanged(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Bark.i("Push notification received in the foreground (type: ${message.data["type"]})")
        // The server sends the club name as the title and its own body: show what arrives
        presenter.show(
            title = message.notification?.title,
            body = message.notification?.body,
            channelId = message.notification?.channelId,
            data = message.data
        )
    }
}
