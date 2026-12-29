package com.ivangarzab.kluvs.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.app.AppCoordinator
import com.ivangarzab.kluvs.app.ConnectivityCoordinator
import com.ivangarzab.kluvs.app.PendingJoinCoordinator
import com.ivangarzab.kluvs.designsystem.components.Snackbar
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.ui.HomeScreen
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.LocalRootSnackbars
import com.ivangarzab.kluvs.ui.components.rememberRootSnackbars
import com.ivangarzab.kluvs.ui.components.resolve
import com.ivangarzab.kluvs.ui.update.ForceUpdateScreen
import org.koin.compose.koinInject

// Material 3's NavigationBar height (not public in Material 3 1.3)
private val BottomBarHeight = 80.dp

// Space between a snackbar and whatever is below it, same as iOS
private val SnackbarBottomGap = 24.dp

/**
 * The app's root: the app root's child showing (see [AppBackStacks.root]), any flow presented over
 * it, and the one listener that applies the shared Navigator's commands.
 */
@Composable
fun MainNavHost(modifier: Modifier = Modifier) {
    // Injected, not koinViewModel(): the Activity would own these singletons and cancel their scopes
    // for the rest of the process when Back destroys it
    val appCoordinator: AppCoordinator = koinInject()
    val pendingJoinCoordinator: PendingJoinCoordinator = koinInject()
    val connectivityCoordinator: ConnectivityCoordinator = koinInject()
    val navigator: Navigator = koinInject()
    val userId by appCoordinator.userId.collectAsState()
    // Lifecycle-aware on purpose: observing this is what keeps the background connectivity probe
    // running, so it must stop when the app is no longer started (plain collectAsState would keep
    // probing while backgrounded).
    val isOffline by connectivityCoordinator.isOffline.collectAsStateWithLifecycle()
    val snackbars = rememberRootSnackbars()
    val stacks = rememberAppBackStacks(startRoot = appCoordinator.currentRoot.value)

    // Every move, the app root's switches included
    LaunchedEffect(stacks) {
        navigator.commands.collect(stacks::apply)
    }

    // A successful auto-join navigates through the Navigator; only failures land here
    val resources = LocalResources.current
    LaunchedEffect(resources) {
        pendingJoinCoordinator.autoJoinFailures.collect { message ->
            snackbars.show(
                Snackbar.Visuals(
                    message = message?.resolve(resources) ?: resources.getString(R.string.join_failed),
                    variant = Snackbar.Variant.DANGER,
                )
            )
        }
    }

    CompositionLocalProvider(LocalRootSnackbars provides snackbars) {
        Box(modifier = modifier) {
            when (stacks.root) {
                Destination.Update -> ForceUpdateScreen(onUpdate = appCoordinator::onUpdateApp)
                Destination.Login -> StackDisplay(stack = stacks.auth, stacks = stacks, userId = userId)
                Destination.Home -> userId?.let {
                    HomeScreen(userId = it, stacks = stacks, isOffline = isOffline)
                }
                // Session restore and the update check
                else -> LoadingScreen()
            }
            PresentedFlow(stacks = stacks, userId = userId)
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
                    .padding(bottom = barPadding + SnackbarBottomGap),
                snackbar = { Snackbar(it) }
            )
        }
    }
}

/**
 * The flow presented over everything (see [AppBackStacks.presented]), sliding up from the bottom
 * edge as it opens and back down as it closes, like a full-screen cover on iOS.
 */
@Composable
private fun PresentedFlow(stacks: AppBackStacks, userId: String?) {
    val isPresented = stacks.presented.isNotEmpty()
    // Closing the flow empties its stack at once, so keep its last screens on screen while it
    // slides out
    var closingFlow by remember { mutableStateOf<List<NavKey>>(emptyList()) }
    SideEffect { if (isPresented) closingFlow = stacks.presented.toList() }

    AnimatedVisibility(
        visible = isPresented,
        enter = slideInVertically { fullHeight -> fullHeight },
        exit = slideOutVertically { fullHeight -> fullHeight },
    ) {
        val stack = if (isPresented) stacks.presented else closingFlow
        if (stack.isNotEmpty()) {
            StackDisplay(
                stack = stack,
                stacks = stacks,
                userId = userId,
                modifier = Modifier.background(KluvsTheme.colors.background),
            )
        }
    }
    // On the flow's first screen, back dismisses it
    BackHandler(enabled = stacks.presented.size == 1) { stacks.back() }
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
