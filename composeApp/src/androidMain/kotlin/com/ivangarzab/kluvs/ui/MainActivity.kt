package com.ivangarzab.kluvs.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.ui.components.LocalRootSnackbars
import com.ivangarzab.kluvs.ui.components.rememberRootSnackbars
import androidx.compose.material3.SnackbarHost
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbar
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbarVisuals
import com.ivangarzab.kluvs.designsystem.components.SnackbarVariant
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.app.AppCoordinator
import com.ivangarzab.kluvs.app.ConnectivityCoordinator
import com.ivangarzab.kluvs.app.NavigationState
import com.ivangarzab.kluvs.app.PendingJoinCoordinator
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.ui.navigation.AppBackStacks
import com.ivangarzab.kluvs.ui.navigation.RootKey
import com.ivangarzab.kluvs.ui.navigation.ScreenKey
import com.ivangarzab.kluvs.ui.navigation.rememberAppBackStacks
import com.ivangarzab.kluvs.ui.auth.ForgotPasswordScreen
import com.ivangarzab.kluvs.ui.auth.LoginScreen
import com.ivangarzab.kluvs.ui.auth.SignupScreen
import com.ivangarzab.kluvs.ui.join.JoinScreen
import com.ivangarzab.kluvs.ui.settings.SettingsScreen
import com.ivangarzab.kluvs.ui.update.ForceUpdateScreen
import org.koin.android.ext.android.inject
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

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

// Material 3's NavigationBar height (not public in Material 3 1.3)
private val BottomBarHeight = 80.dp

/**
 * The app's root: the root back stack (auth screens, the tabs, and the screens over them), kept in
 * step with [NavigationState], and the one listener that applies the shared Navigator's commands.
 */
@Composable
fun MainNavHost(modifier: Modifier = Modifier) {
    val appCoordinator: AppCoordinator = koinViewModel()
    val pendingJoinCoordinator: PendingJoinCoordinator = koinViewModel()
    val connectivityCoordinator: ConnectivityCoordinator = koinViewModel()
    val navigator: Navigator = koinInject()
    val navState by appCoordinator.navigationState.collectAsState()
    // Lifecycle-aware on purpose: observing this is what keeps the background connectivity probe
    // running, so it must stop when the app is no longer started (plain collectAsState would keep
    // probing while backgrounded).
    val isOffline by connectivityCoordinator.isOffline.collectAsStateWithLifecycle()
    val snackbars = rememberRootSnackbars()
    val stacks = rememberAppBackStacks()

    // Every screen-to-screen move the ViewModels decide. Signed out too: the Join screen opened
    // from an invite link has a back button.
    LaunchedEffect(stacks) {
        navigator.commands.collect(stacks::apply)
    }

    // Navigate based on app-level state. The back stacks are saved, so after a configuration
    // change this reruns against the stack the user was on and must leave it alone.
    LaunchedEffect(navState) {
        val top = stacks.root.lastOrNull()
        when (navState) {
            is NavigationState.Unauthenticated -> {
                // Never off the Join screen: it's a legitimate signed-out destination when opened
                // from an invite link. The recipient previews the club there first and hands off to
                // Login themselves (onNeedsSignIn); yanking them to Login would lose the invite.
                // Forgot Password stays so an auth-state emission doesn't pull the user off it
                // mid-reset. Sign Up is reset to Login, as before.
                val staysSignedOut = top == RootKey.Login || top == RootKey.ForgotPassword ||
                    (top as? ScreenKey)?.destination is Destination.Join
                if (!staysSignedOut) stacks.resetTo(RootKey.Login)
            }
            is NavigationState.Authenticated -> {
                // Already in the signed-in app (on the tabs or a screen over them): stay there
                val signedIn = RootKey.Main in stacks.root && (top == RootKey.Main || top is ScreenKey)
                if (!signedIn) stacks.resetTo(RootKey.Main)
            }
            NavigationState.Initializing -> {
                // Do nothing - show splash/loading
            }
            NavigationState.UpdateRequired -> {
                // Hard block: clear the whole back stack so Back exits the app instead of
                // returning to a screen the outdated app can no longer use.
                if (top != RootKey.Update) stacks.resetTo(RootKey.Update)
            }
        }
    }

    val incomingInviteToken by pendingJoinCoordinator.incomingInviteToken.collectAsState()

    // Deep-linked invite: wait for auth to resolve (the effect above resets the back stack on
    // every auth transition, so navigating sooner would just get undone), then open Join with
    // the token pre-filled. Works signed in or out — JoinScreen handles both.
    LaunchedEffect(incomingInviteToken, navState) {
        val token = incomingInviteToken ?: return@LaunchedEffect
        if (navState is NavigationState.Initializing) return@LaunchedEffect
        // Leave the token pending: an outdated app can't open Join
        if (navState is NavigationState.UpdateRequired) return@LaunchedEffect

        stacks.navigate(Destination.Join(token))
        pendingJoinCoordinator.onConsumeIncomingInviteToken()
    }

    // A successful auto-join navigates through the Navigator; only failures land here
    LaunchedEffect(Unit) {
        pendingJoinCoordinator.autoJoinFailures.collect { message ->
            snackbars.show(
                KluvsSnackbarVisuals(
                    message = message ?: "Failed to join club",
                    variant = SnackbarVariant.DANGER,
                )
            )
        }
    }

    CompositionLocalProvider(LocalRootSnackbars provides snackbars) {
        Box(modifier = modifier) {
            NavDisplay(
                modifier = Modifier.fillMaxSize(),
                backStack = stacks.root,
                onBack = { stacks.root.removeAt(stacks.root.lastIndex) },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = { key ->
                    NavEntry(key) {
                        RootEntry(
                            key = key,
                            navState = navState,
                            isOffline = isOffline,
                            stacks = stacks,
                            appCoordinator = appCoordinator,
                            pendingJoinCoordinator = pendingJoinCoordinator,
                        )
                    }
                },
            )
            // The app's one snackbar host: above the bottom bar while it shows, above the keyboard
            // and the system bar otherwise
            val barPadding by animateDpAsState(
                targetValue = if (stacks.showsBottomBar) BottomBarHeight else 0.dp,
                label = "snackbar_bottom_bar_padding"
            )
            SnackbarHost(
                hostState = snackbars.hostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = barPadding),
                snackbar = { KluvsSnackbar(it) }
            )
        }
    }
}

@Composable
private fun RootEntry(
    key: NavKey,
    navState: NavigationState,
    isOffline: Boolean,
    stacks: AppBackStacks,
    appCoordinator: AppCoordinator,
    pendingJoinCoordinator: PendingJoinCoordinator,
) {
    val userId = (navState as? NavigationState.Authenticated)?.userId
    when (key) {
        RootKey.Login -> LoginScreen(
            onNavigateToSignUp = { stacks.root.add(RootKey.Signup) },
            onNavigateToForgotPassword = { stacks.root.add(RootKey.ForgotPassword) },
        )
        // Both are opened from Login, so going back to it is a pop
        RootKey.Signup -> SignupScreen(onNavigateToLogIn = { stacks.back() })
        RootKey.ForgotPassword -> ForgotPasswordScreen(onNavigateBack = { stacks.back() })
        RootKey.Update -> ForceUpdateScreen(onUpdate = appCoordinator::onUpdateApp)
        RootKey.Main -> if (userId != null) {
            MainScreen(userId = userId, stacks = stacks, isOffline = isOffline)
        }
        is ScreenKey -> when (val destination = key.destination) {
            Destination.Settings -> if (userId != null) SettingsScreen(userId = userId)
            // Reached only from an invite App Link (see handleDeepLinkIntent). "Join with a code"
            // inside the Clubs tab opens JoinBottomSheet in place instead: a deep link needs a full
            // screen it can land on before auth resolves, plus the hand-off to Login below.
            is Destination.Join -> JoinScreen(
                initialToken = destination.token,
                onNeedsSignIn = { token ->
                    pendingJoinCoordinator.setPendingToken(token)
                    stacks.root.add(RootKey.Login)
                }
            )
            // On a tab's stack: never the root's
            is Destination.ClubDetails, is Destination.Discussion, is Destination.BookDetails ->
                Bark.e("$destination isn't a root screen")
        }
        else -> Bark.e("Unknown root screen: $key")
    }
}
