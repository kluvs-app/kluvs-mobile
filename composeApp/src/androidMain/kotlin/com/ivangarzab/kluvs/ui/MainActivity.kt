package com.ivangarzab.kluvs.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.app.AppCoordinator
import com.ivangarzab.kluvs.app.PendingJoinCoordinator
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.push.PushNotifications
import com.ivangarzab.kluvs.ui.navigation.MainNavHost
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    // Same singleton the root observes — injected here because intents arrive at the
    // Activity, potentially before any composition exists to receive them.
    private val pendingJoinCoordinator: PendingJoinCoordinator by inject()
    private val appCoordinator: AppCoordinator by inject()

    /**
     * Whether this Activity already opened a tapped notification. Kept across recreation, which
     * hands the launch intent back, so the notification doesn't open twice. Restored state alone
     * doesn't mean that: the launch intent may be a tap that was never handled.
     */
    private var notificationOpened = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Handle OAuth callback or invite link if app was launched via deep link
        handleDeepLinkIntent(intent)
        // A recreated Activity gets its launch intent again: open a tapped notification only once
        notificationOpened = savedInstanceState?.getBoolean(KEY_NOTIFICATION_OPENED) == true
        if (!notificationOpened) handleNotificationIntent(intent)

        setContent {
            KluvsTheme {
                MainNavHost(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = KluvsTheme.colors.background),
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_NOTIFICATION_OPENED, notificationOpened)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
        handleNotificationIntent(intent)
    }

    /**
     * A tapped push notification opens the app with its data as extras: on the launcher intent
     * when FCM showed it (app in the background), or on our own intent when the app showed it
     * (app in the foreground). The coordinator opens its screen once Home shows.
     */
    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val payload = PushNotifications.payloadFrom(intent.extras) ?: return
        Bark.i("Opened from a push notification (type: ${payload["type"]}, club ID: ${payload["club_id"]})")
        notificationOpened = true
        appCoordinator.onNotificationOpened(payload)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val uri = intent?.data ?: return

        if (uri.scheme == "kluvs" && uri.host == "auth" && uri.path == "/callback") {
            Bark.d("Processing OAuth callback from deep link")
            OAuthCallbackHandler.handleCallback(uri.toString())
            return
        }

        // Invite links go through the coordinator rather than navigating directly: this can run
        // during the splash or the update screen, so it holds the token until Login or Home shows.
        if (pendingJoinCoordinator.onInviteLinkOpened(uri.toString())) return

        Bark.d("Ignoring unrecognized deep link")
    }

    private companion object {
        const val KEY_NOTIFICATION_OPENED = "notification_opened"
    }
}
