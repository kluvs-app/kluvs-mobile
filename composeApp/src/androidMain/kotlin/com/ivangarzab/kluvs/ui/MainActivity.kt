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
import com.ivangarzab.kluvs.app.PendingJoinCoordinator
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.ui.navigation.MainNavHost
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    // Same singleton the root observes — injected here because intents arrive at the
    // Activity, potentially before any composition exists to receive them.
    private val pendingJoinCoordinator: PendingJoinCoordinator by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Handle OAuth callback or invite link if app was launched via deep link
        handleDeepLinkIntent(intent)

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val uri = intent?.data ?: return

        if (uri.scheme == "kluvs" && uri.host == "auth" && uri.path == "/callback") {
            Bark.d("Processing OAuth callback from deep link")
            OAuthCallbackHandler.handleCallback(uri.toString())
            return
        }

        // Invite links are routed through the coordinator rather than navigated to directly:
        // this can run before auth (and the root back stack) has resolved, and the token must survive
        // the navigation reset that every auth-state transition triggers.
        if (pendingJoinCoordinator.onInviteLinkOpened(uri.toString())) return

        Bark.d("Ignoring unrecognized deep link")
    }
}
