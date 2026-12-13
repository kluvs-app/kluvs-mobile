package com.ivangarzab.kluvs.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.app.PendingJoinCoordinator
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.app.AppCoordinator
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.ui.navigation.MainNavHost
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    // Same singleton the root observes — injected here because intents arrive at the
    // Activity, potentially before any composition exists to receive them.
    private val pendingJoinCoordinator: PendingJoinCoordinator by inject()
    private val pushNotificationManager: PushNotificationManager by inject()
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
            val theme by appCoordinator.themePreference.collectAsState()
            val darkTheme = when (theme) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
            }
            // The app has its own theme setting, so the system bar icons follow it, not the device
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme },
                )
                onDispose {}
            }
            KluvsTheme(darkTheme = darkTheme) {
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
     * Hands a tapped push notification's data to the manager, which opens its screen once Home
     * shows. A tap opens this Activity with the notification's data as string extras: on the
     * launcher intent when FCM showed it (app in the background), or the presenter's own intent
     * (app in the foreground). The manager ignores extras that aren't a notification's.
     */
    private fun handleNotificationIntent(intent: Intent?) {
        // A launcher intent replayed from Recents still carries the old tap's extras
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val extras = intent.extras ?: return
        @Suppress("DEPRECATION") // Bundle.get: the typed getters log a warning for every non-String extra
        val data = extras.keySet().mapNotNull { key -> (extras.get(key) as? String)?.let { key to it } }.toMap()
        if (data.isEmpty()) return
        notificationOpened = true
        pushNotificationManager.onNotificationOpened(data)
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

        // enableEdgeToEdge's own navigation bar scrims, which it keeps private
        val LIGHT_SCRIM = Color.argb(0xe6, 0xff, 0xff, 0xff)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
