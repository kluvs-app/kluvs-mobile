package com.ivangarzab.kluvs.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand

/** The app root's children, which [AppBackStacks.root] switches between. */
val RootChildren: List<Destination> = listOf(Destination.Splash, Destination.Update, Destination.Login, Destination.Home)

/** [Destination.Home]'s children, in bottom bar order. */
val HomeTabs: List<Destination> = listOf(Destination.Me, Destination.Clubs, Destination.Books)

/**
 * Android's navigation state, which applies the shared Navigator's commands:
 * - [root]: the app root's child showing (Splash, Update, Login or Home). Switching it clears
 *   every stack.
 * - [auth]: Login's stack. [tab] gives each of Home's children its own, kept across tab switches.
 * - [presented]: a flow shown full screen over everything (Join), with its own stack. Empty when
 *   none shows.
 *
 * Moves push on the stack the user is in: the presented one when it shows, otherwise the root
 * child's (Home's: the tab showing).
 */
class AppBackStacks(
    root: MutableState<Destination>,
    val auth: MutableList<NavKey>,
    private val tabs: Map<Destination, MutableList<NavKey>>,
    currentTab: MutableState<Destination>,
    val presented: MutableList<NavKey>,
) {
    /** The app root's child showing. */
    var root by root
        private set

    /** The tab showing inside Home. */
    var currentTab by currentTab
        private set

    fun tab(tab: Destination): MutableList<NavKey> = tabs.getValue(tab)

    /** The bottom bar shows at every depth of Home, unless a flow is presented over it. */
    val showsBottomBar: Boolean get() = root == Destination.Home && presented.isEmpty()

    /** The stack moves push on, or null when the root child has none (Splash, Update). */
    private val currentStack: MutableList<NavKey>?
        get() = when {
            presented.isNotEmpty() -> presented
            root == Destination.Home -> tab(currentTab)
            root == Destination.Login -> auth
            else -> null
        }

    /** A bottom bar tap. Tapping the tab showing goes back to its first screen. */
    fun onTabSelected(tab: Destination) {
        if (tab == currentTab) tab(tab).popTo(0) else currentTab = tab
    }

    fun apply(command: NavCommand) {
        when (command) {
            is NavCommand.Navigate -> navigate(command.destination)
            NavCommand.Back -> back()
            NavCommand.Exit -> exit()
            is NavCommand.Present -> present(command.destination)
            is NavCommand.Open -> open(command.destination)
            is NavCommand.SwitchTo -> switchTo(command.destination)
        }
    }

    /** Pushes [destination] where the user is, or goes back to it if it's already there. */
    private fun navigate(destination: Destination) {
        val stack = currentStack ?: return Bark.w("Nowhere to push $destination on $root")
        val index = stack.indexOfFirst { (it as? ScreenKey)?.destination == destination }
        if (index >= 0) stack.popTo(index) else stack.add(ScreenKey(destination))
    }

    /** Closes the screen on top, or the presented flow on its first screen. */
    fun back(): Boolean {
        val stack = currentStack
        return when {
            stack != null && stack.size > 1 -> {
                stack.removeAt(stack.lastIndex)
                true
            }
            presented.isNotEmpty() -> {
                presented.clear()
                true
            }
            else -> {
                Bark.w("Nothing to go back from")
                false
            }
        }
    }

    private fun exit() {
        if (presented.isEmpty()) return Bark.w("No presented flow to exit")
        presented.clear()
    }

    /** Shows [destination]'s flow over everything, in place of any flow presented already. */
    private fun present(destination: Destination) {
        presented.clear()
        presented.add(ScreenKey(destination))
    }

    /**
     * Dismisses any presented flow and rebuilds [destination]'s parent chain under the root
     * child showing: switches Home to the tab it leads through, and resets that stack to the
     * chain. Never switches the root itself, which is the AppCoordinator's call.
     */
    private fun open(destination: Destination) {
        val chain = generateSequence(destination) { it.parent }.toList().reversed()
        if (chain.first() != root) return Bark.w("Can't open $destination while showing $root")
        presented.clear()
        // Home is a switcher, so its stacks start at the tab; Login's starts at Login
        val screens = if (root == Destination.Home) chain.drop(1) else chain
        val stack = if (root == Destination.Home) {
            currentTab = screens.first()
            tab(currentTab)
        } else {
            auth
        }
        // The stack's first screen is the chain's first: keep it and its state, rebuild the rest
        stack.popTo(0)
        screens.drop(1).forEach { stack.add(ScreenKey(it)) }
    }

    /** Shows [destination] as its parent switcher's child. Nothing happens if it already shows. */
    private fun switchTo(destination: Destination) {
        when (destination.parent) {
            null -> if (destination != root) {
                Bark.d("Navigation switched to $destination")
                root = destination
                reset()
            }
            Destination.Home -> currentTab = destination
            else -> Bark.e("$destination isn't a switcher's child")
        }
    }

    // The app root switched: every stack starts fresh
    private fun reset() {
        presented.clear()
        auth.retainOnly(ScreenKey(Destination.Login))
        HomeTabs.forEach { tab(it).retainOnly(ScreenKey(it)) }
        currentTab = Destination.Me
    }

    private fun MutableList<NavKey>.popTo(index: Int) {
        while (lastIndex > index) removeAt(lastIndex)
    }

    private fun MutableList<NavKey>.retainOnly(key: NavKey) {
        clear()
        add(key)
    }
}

/** Saves one of [children] by its position, since [Destination] isn't saveable as is. */
private fun childSaver(children: List<Destination>) = Saver<MutableState<Destination>, Int>(
    save = { children.indexOf(it.value) },
    restore = { mutableStateOf(children[it]) }
)

/**
 * The app's navigation state, saved across configuration changes and process death. With nothing
 * saved it starts on [startRoot]: a new Activity in a live process (after leaving with Back) isn't
 * sent the switch to the root child already showing.
 */
@Composable
fun rememberAppBackStacks(startRoot: Destination): AppBackStacks {
    val root = rememberSaveable(saver = childSaver(RootChildren)) { mutableStateOf(startRoot) }
    val auth = rememberNavBackStack(ScreenKey(Destination.Login))
    val me = rememberNavBackStack(ScreenKey(Destination.Me))
    val clubs = rememberNavBackStack(ScreenKey(Destination.Clubs))
    val books = rememberNavBackStack(ScreenKey(Destination.Books))
    val currentTab = rememberSaveable(saver = childSaver(HomeTabs)) { mutableStateOf(Destination.Me) }
    val presented = rememberNavBackStack()
    return remember(root, auth, me, clubs, books, currentTab, presented) {
        AppBackStacks(
            root = root,
            auth = auth,
            tabs = mapOf(Destination.Me to me, Destination.Clubs to clubs, Destination.Books to books),
            currentTab = currentTab,
            presented = presented,
        )
    }
}
