package com.ivangarzab.kluvs.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.app.AppCoordinator
import com.ivangarzab.kluvs.app.ConnectivityCoordinator
import com.ivangarzab.kluvs.app.PendingJoinCoordinator
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbar
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbarVisuals
import com.ivangarzab.kluvs.designsystem.components.SnackbarVariant
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.ui.MainScreen
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.LocalRootSnackbars
import com.ivangarzab.kluvs.ui.components.rememberRootSnackbars
import com.ivangarzab.kluvs.ui.update.ForceUpdateScreen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

// Material 3's NavigationBar height (not public in Material 3 1.3)
private val BottomBarHeight = 80.dp

/**
 * The app's root: the app root's child showing (see [AppBackStacks.root]), any flow presented over
 * it, and the one listener that applies the shared Navigator's commands.
 */
@Composable
fun MainNavHost(modifier: Modifier = Modifier) {
    val appCoordinator: AppCoordinator = koinViewModel()
    val pendingJoinCoordinator: PendingJoinCoordinator = koinViewModel()
    val connectivityCoordinator: ConnectivityCoordinator = koinViewModel()
    val navigator: Navigator = koinInject()
    val userId by appCoordinator.userId.collectAsState()
    // Lifecycle-aware on purpose: observing this is what keeps the background connectivity probe
    // running, so it must stop when the app is no longer started (plain collectAsState would keep
    // probing while backgrounded).
    val isOffline by connectivityCoordinator.isOffline.collectAsStateWithLifecycle()
    val snackbars = rememberRootSnackbars()
    val stacks = rememberAppBackStacks()

    // Every move, the app root's switches included
    LaunchedEffect(stacks) {
        navigator.commands.collect(stacks::apply)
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
            when (stacks.root) {
                Destination.Update -> ForceUpdateScreen(onUpdate = appCoordinator::onUpdateApp)
                Destination.Login -> StackDisplay(stack = stacks.auth, stacks = stacks, userId = userId)
                Destination.Main -> userId?.let {
                    MainScreen(userId = it, stacks = stacks, isOffline = isOffline)
                }
                // Session restore and the update check
                else -> LoadingScreen()
            }
            if (stacks.presented.isNotEmpty()) {
                StackDisplay(
                    stack = stacks.presented,
                    stacks = stacks,
                    userId = userId,
                    modifier = Modifier.background(KluvsTheme.colors.background),
                )
                // On the flow's first screen, back dismisses it
                BackHandler(enabled = stacks.presented.size == 1) { stacks.back() }
            }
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

/** One stack of [ScreenKey]s, with native and predictive back. */
@Composable
private fun StackDisplay(
    stack: List<NavKey>,
    stacks: AppBackStacks,
    userId: String?,
    modifier: Modifier = Modifier,
) {
    NavDisplay(
        modifier = modifier.fillMaxSize(),
        backStack = stack,
        onBack = { stacks.back() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = { key ->
            NavEntry(key) {
                if (key is ScreenKey) {
                    DestinationScreen(key, userId)
                } else {
                    Bark.e("Unknown screen: $key")
                }
            }
        },
    )
}
