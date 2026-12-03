package com.ivangarzab.kluvs.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Placement
import com.ivangarzab.kluvs.navigation.Tab

/**
 * Android's back stacks: the root one (auth screens, [RootKey.Main], and the [Placement.OverTabs]
 * screens above it) and one per [Tab], shown inside Main. Applies the shared Navigator's commands
 * and the app-level resets ([resetTo]).
 *
 * Every tab keeps its own stack across tab switches. An [Placement.InTab] move switches to its tab
 * and pushes there; system back then pops that tab's stack. A move into a tab leaves any
 * [Placement.OverTabs] screen (Join, Settings) first.
 */
class AppBackStacks(
    val root: MutableList<NavKey>,
    private val tabs: Map<Tab, MutableList<NavKey>>,
    currentTab: MutableState<Tab>
) {
    /** The tab showing inside Main. */
    var currentTab by currentTab
        private set

    // Moves into a tab sent before Main is on the root stack (an auto-join landing mid sign-in)
    private val pending = mutableListOf<Destination>()

    fun tab(tab: Tab): MutableList<NavKey> = tabs.getValue(tab)

    /** Main is the screen on top of the root stack. */
    val showsTabs: Boolean get() = root.lastOrNull() == RootKey.Main

    /** The bottom bar shows only on the first screen of the tab showing. */
    val showsBottomBar: Boolean get() = showsTabs && tab(currentTab).size == 1

    fun onTabSelected(tab: Tab) {
        currentTab = tab
    }

    fun apply(command: NavCommand) {
        when (command) {
            is NavCommand.Navigate -> navigate(command.destination)
            NavCommand.Back -> back()
        }
    }

    /** Opens [destination] where its placement says. */
    fun navigate(destination: Destination) {
        when (val placement = destination.placement) {
            Placement.OverTabs -> root.pushUnlessOnTop(destination)
            is Placement.InTab -> intoTab(destination, placement.tab)
            Placement.CurrentTab -> intoTab(destination, currentTab)
        }
    }

    /** Closes the innermost screen that can close. Returns false when there was none. */
    fun back(): Boolean {
        if (root.size > 1 && root.last() != RootKey.Main) {
            root.removeAt(root.lastIndex)
            return true
        }
        val stack = tab(currentTab)
        if (showsTabs && stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            return true
        }
        Bark.w("Nothing to go back from")
        return false
    }

    /**
     * Replaces the root stack with [key] alone, for an app-level change (signed in or out, an update
     * required). Signing in also starts every tab fresh, on Me, then applies any move into a tab
     * sent before Main showed (an auto-join after sign-in). Any other reset drops those moves.
     */
    fun resetTo(key: RootKey) {
        root.clear()
        root.add(key)
        if (key != RootKey.Main) {
            pending.clear()
            return
        }
        Tab.entries.forEach { tab -> tab(tab).retainOnly(TabRootKey(tab)) }
        currentTab = Tab.ME
        Bark.d("Navigation reset to Main")
        val held = pending.toList()
        pending.clear()
        held.forEach(::navigate)
    }

    private fun intoTab(destination: Destination, tab: Tab) {
        val mainIndex = root.indexOf(RootKey.Main)
        if (mainIndex < 0) {
            Bark.d("Holding a move into a tab until Main is shown")
            pending += destination
            return
        }
        // Leave any screen over the tabs (e.g. Join, after joining)
        while (root.lastIndex > mainIndex) root.removeAt(root.lastIndex)
        currentTab = tab
        tab(tab).pushUnlessOnTop(destination)
    }

    // A double tap sends the same move twice: open it once
    private fun MutableList<NavKey>.pushUnlessOnTop(destination: Destination) {
        if ((lastOrNull() as? ScreenKey)?.destination == destination) return
        add(ScreenKey(destination))
    }

    private fun MutableList<NavKey>.retainOnly(key: NavKey) {
        clear()
        add(key)
    }
}

/** The app's back stacks, saved across configuration changes and process death. */
@Composable
fun rememberAppBackStacks(): AppBackStacks {
    val root = rememberNavBackStack(RootKey.Login)
    val me = rememberNavBackStack(TabRootKey(Tab.ME))
    val clubs = rememberNavBackStack(TabRootKey(Tab.CLUBS))
    val books = rememberNavBackStack(TabRootKey(Tab.BOOKS))
    val currentTab = rememberSaveable { mutableStateOf(Tab.ME) }
    return remember(root, me, clubs, books, currentTab) {
        AppBackStacks(root, mapOf(Tab.ME to me, Tab.CLUBS to clubs, Tab.BOOKS to books), currentTab)
    }
}
