package com.ivangarzab.kluvs.ui

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.OfflineBanner
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.ui.navigation.AppBackStacks
import com.ivangarzab.kluvs.ui.navigation.ScreenKey
import com.ivangarzab.kluvs.ui.navigation.DestinationScreen
import com.ivangarzab.kluvs.ui.navigation.HomeTabs

/**
 * The signed-in app: the tab showing, each with its own back stack in [stacks], and the bottom bar,
 * which shows at every depth.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    userId: String,
    stacks: AppBackStacks,
    isOffline: Boolean = false,
) {
    // The wine banner sits under the status bar, so its icons must be light while it shows
    // (MainActivity picks them from the app theme, which is dark-on-wine in light mode). Keyed on
    // the theme too, so hiding the banner restores the current theme's icons.
    val view = LocalView.current
    val background = KluvsTheme.colors.background
    if (!view.isInEditMode) {
        DisposableEffect(isOffline, background) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val previous = controller?.isAppearanceLightStatusBars
            if (isOffline) controller?.isAppearanceLightStatusBars = false
            onDispose {
                if (previous != null) controller.isAppearanceLightStatusBars = previous
            }
        }
    }

    Scaffold(
        modifier = modifier,
        // The status-bar inset is applied below instead, so the offline banner can extend under it.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.statusBars),
        bottomBar = {
            if (stacks.showsBottomBar) {
                HomeNavigationBar(currentTab = stacks.currentTab, onTabSelected = stacks::onTabSelected)
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                // So screens that pad for the keyboard don't pad again for the bars
                .consumeWindowInsets(paddingValues)
        ) {
            // Status-bar area: transparent online (same layout as before), wine while offline so
            // the banner and the status bar read as one band.
            val statusBarFill by animateColorAsState(
                targetValue = if (isOffline) KluvsTheme.colors.offline else Color.Transparent,
                animationSpec = tween(durationMillis = 250),
                label = "status_bar_offline_fill"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(statusBarFill)
                    .windowInsetsPadding(WindowInsets.statusBars)
            )
            OfflineBanner(
                visible = isOffline,
                text = stringResource(R.string.offline_banner),
            )
            TabContent(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                userId = userId,
                stacks = stacks,
            )
        }
    }
}

/**
 * The tab showing, with its own back stack. Each tab's entry decorators are remembered here, above
 * the tab switch, so a tab switched away from keeps its screens' saved state and ViewModels:
 * leaving composition isn't popping them.
 */
@Composable
private fun TabContent(
    modifier: Modifier,
    userId: String,
    stacks: AppBackStacks,
) {
    val decorators = HomeTabs.associateWith {
        listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator<NavKey>(),
        )
    }
    val tab = stacks.currentTab
    key(tab) {
        NavDisplay(
            modifier = modifier,
            backStack = stacks.tab(tab),
            onBack = { stacks.back() },
            entryDecorators = decorators.getValue(tab),
            entryProvider = { key ->
                NavEntry(key) {
                    if (key is ScreenKey) DestinationScreen(key, userId) else Bark.e("Unknown tab screen: $key")
                }
            },
        )
    }
}

@Composable
private fun HomeNavigationBar(currentTab: Destination, onTabSelected: (Destination) -> Unit) {
    NavigationBar(
        containerColor = KluvsTheme.colors.card
    ) {
        val itemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = KluvsTheme.colors.accent,
            unselectedIconColor = KluvsTheme.colors.contentMuted,
            selectedTextColor = KluvsTheme.colors.accent,
            unselectedTextColor = KluvsTheme.colors.contentMuted,
            indicatorColor = KluvsTheme.colors.accent.copy(alpha = 0.2f)
        )
        HomeTabs.forEach { tab ->
            val selected = tab == currentTab
            val scale by animateFloatAsState(
                targetValue = if (selected) 1f else 0.85f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "tab_${tab.toString().lowercase()}"
            )
            NavigationBarItem(
                icon = {
                    Icon(
                        modifier = Modifier
                            .size(24.dp)
                            .scale(scale),
                        type = tab.tabIcon(selected),
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(tab.tabLabel)) },
                selected = selected,
                colors = itemColors,
                onClick = { onTabSelected(tab) }
            )
        }
    }
}

@PreviewLightDark
@Composable
fun Preview_HomeNavigationBar() = KluvsTheme {
    var currentTab by remember { mutableStateOf<Destination>(Destination.Clubs) }
    HomeNavigationBar(currentTab = currentTab, onTabSelected = { currentTab = it })
}
