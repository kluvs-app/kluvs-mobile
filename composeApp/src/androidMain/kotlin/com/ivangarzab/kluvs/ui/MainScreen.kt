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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Tab
import com.ivangarzab.kluvs.ui.books.BookDetailScreen
import com.ivangarzab.kluvs.ui.books.BooksScreen
import com.ivangarzab.kluvs.ui.clubs.ClubDetailsScreen
import com.ivangarzab.kluvs.ui.clubs.ClubsScreen
import com.ivangarzab.kluvs.ui.clubs.DiscussionScreen
import com.ivangarzab.kluvs.ui.me.MeScreen
import com.ivangarzab.kluvs.ui.navigation.AppBackStacks
import com.ivangarzab.kluvs.ui.navigation.ScreenKey
import com.ivangarzab.kluvs.ui.navigation.TabRootKey

/**
 * The signed-in app: the tab showing, each with its own back stack in [stacks], and the bottom bar.
 * The bar shows only on a tab's first screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    userId: String,
    stacks: AppBackStacks,
    isOffline: Boolean = false,
) {
    // The wine banner sits under the status bar, so its icons must be light while it shows
    // (enableEdgeToEdge picks them from the system theme, which is dark-on-wine in light mode).
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(isOffline) {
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
                MainNavigationBar(currentTab = stacks.currentTab, onTabSelected = stacks::onTabSelected)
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
    val decorators = Tab.entries.associateWith {
        listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator<NavKey>(),
        )
    }
    val tab = stacks.currentTab
    key(tab) {
        val stack = stacks.tab(tab)
        NavDisplay(
            modifier = modifier,
            backStack = stack,
            onBack = { stack.removeAt(stack.lastIndex) },
            entryDecorators = decorators.getValue(tab),
            entryProvider = { key -> NavEntry(key) { TabEntry(key, userId) } },
        )
    }
}

@Composable
private fun TabEntry(key: NavKey, userId: String) {
    val contentModifier = Modifier.fillMaxSize()
    when (key) {
        is TabRootKey -> when (key.tab) {
            Tab.ME -> MeScreen(modifier = contentModifier, userId = userId)
            Tab.CLUBS -> ClubsScreen(modifier = contentModifier, userId = userId)
            Tab.BOOKS -> BooksScreen(modifier = contentModifier)
        }
        is ScreenKey -> when (val destination = key.destination) {
            is Destination.ClubDetails -> ClubDetailsScreen(
                modifier = contentModifier,
                clubId = destination.clubId,
                userId = userId,
            )
            is Destination.Discussion -> DiscussionScreen(
                modifier = contentModifier,
                discussionId = destination.discussionId,
            )
            is Destination.BookDetails -> BookDetailScreen(
                modifier = contentModifier,
                bookId = destination.bookId,
            )
            // Over the tabs, on the root stack: never on a tab's
            Destination.Settings, is Destination.Join -> Bark.e("$destination isn't a tab screen")
        }
        else -> Bark.e("Unknown tab screen: $key")
    }
}

@Composable
private fun MainNavigationBar(currentTab: Tab, onTabSelected: (Tab) -> Unit) {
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
        Tab.entries.forEach { tab ->
            val selected = tab == currentTab
            val scale by animateFloatAsState(
                targetValue = if (selected) 1f else 0.85f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "tab_${tab.name.lowercase()}"
            )
            NavigationBarItem(
                icon = {
                    Icon(
                        modifier = Modifier
                            .size(24.dp)
                            .scale(scale),
                        type = tab.icon,
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(tab.label)) },
                selected = selected,
                colors = itemColors,
                onClick = { onTabSelected(tab) }
            )
        }
    }
}

private val Tab.icon: IconType
    get() = when (this) {
        Tab.ME -> IconType.User
        Tab.CLUBS -> IconType.Club
        Tab.BOOKS -> IconType.Book
    }

private val Tab.label: Int
    get() = when (this) {
        Tab.ME -> R.string.me
        Tab.CLUBS -> R.string.clubs
        Tab.BOOKS -> R.string.books
    }

@PreviewLightDark
@Composable
fun Preview_MainNavigationBar() = KluvsTheme {
    var currentTab by remember { mutableStateOf(Tab.CLUBS) }
    MainNavigationBar(currentTab = currentTab, onTabSelected = { currentTab = it })
}
