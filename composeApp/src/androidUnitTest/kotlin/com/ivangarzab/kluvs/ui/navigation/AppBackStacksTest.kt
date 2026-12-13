package com.ivangarzab.kluvs.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AppBackStacksTest {

    private lateinit var stacks: AppBackStacks

    private val club = Destination.ClubDetails("c1")
    private val discussion = Destination.Discussion("c1", "d1")
    private val book = Destination.BookDetails("b1")
    private val join = Destination.Join("token")

    @BeforeTest
    fun setup() {
        stacks = stacksStartingOn(Destination.Splash)
    }

    private fun stacksStartingOn(root: Destination) = AppBackStacks(
        root = mutableStateOf(root),
        auth = mutableListOf(ScreenKey(Destination.Login)),
        tabs = HomeTabs.associateWith { mutableListOf<NavKey>(ScreenKey(it)) },
        currentTab = mutableStateOf(Destination.Me),
        presented = mutableListOf(),
    )

    private fun List<NavKey>.destinations() = map { (it as ScreenKey).destination }

    private fun AppBackStacks.tabDestinations(tab: Destination) = tab(tab).destinations()

    private fun signIn() = stacks.apply(NavCommand.SwitchTo(Destination.Home))

    // Switching

    @Test
    fun `the app starts on the splash`() {
        assertEquals(Destination.Splash, stacks.root)
        assertFalse(stacks.showsBottomBar)
    }

    @Test
    fun `starting on Home shows the Me tab with the bottom bar`() {
        stacks = stacksStartingOn(Destination.Home)

        assertEquals(Destination.Home, stacks.root)
        assertEquals(Destination.Me, stacks.currentTab)
        assertTrue(stacks.showsBottomBar)
    }

    @Test
    fun `a switch to the root child the app started on does nothing`() {
        stacks = stacksStartingOn(Destination.Home)
        stacks.apply(NavCommand.Navigate(club))

        stacks.apply(NavCommand.SwitchTo(Destination.Home))

        assertEquals(Destination.Home, stacks.root)
        assertEquals(listOf(Destination.Me, club), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `signing in shows Home on the Me tab with the bottom bar`() {
        signIn()

        assertEquals(Destination.Home, stacks.root)
        assertEquals(Destination.Me, stacks.currentTab)
        assertTrue(stacks.showsBottomBar)
    }

    @Test
    fun `switching the app root starts every stack fresh`() {
        signIn()
        stacks.apply(NavCommand.Navigate(book))
        stacks.apply(NavCommand.Present(join))

        stacks.apply(NavCommand.SwitchTo(Destination.Login))
        signIn()

        assertEquals(Destination.Me, stacks.currentTab)
        assertTrue(stacks.presented.isEmpty())
        HomeTabs.forEach { assertEquals(listOf(it), stacks.tabDestinations(it)) }
    }

    @Test
    fun `switching to the root child already showing keeps its stacks`() {
        signIn()
        stacks.apply(NavCommand.Navigate(club))

        signIn()

        assertEquals(listOf(Destination.Me, club), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `switching to a tab shows it`() {
        signIn()

        stacks.apply(NavCommand.SwitchTo(Destination.Books))

        assertEquals(Destination.Books, stacks.currentTab)
    }

    // Navigate and back

    @Test
    fun `navigate pushes on the tab showing`() {
        signIn()

        stacks.apply(NavCommand.Navigate(club))
        stacks.apply(NavCommand.Navigate(discussion))

        assertEquals(Destination.Me, stacks.currentTab)
        assertEquals(listOf(Destination.Me, club, discussion), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `the bottom bar shows at every depth of Home`() {
        signIn()

        stacks.apply(NavCommand.Navigate(Destination.Settings))

        assertTrue(stacks.showsBottomBar)
    }

    @Test
    fun `navigating to a destination already on the stack goes back to it`() {
        signIn()
        stacks.apply(NavCommand.Navigate(club))
        stacks.apply(NavCommand.Navigate(discussion))

        stacks.apply(NavCommand.Navigate(club))

        assertEquals(listOf(Destination.Me, club), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `the same move twice opens one screen`() {
        signIn()

        stacks.apply(NavCommand.Navigate(Destination.Settings))
        stacks.apply(NavCommand.Navigate(Destination.Settings))

        assertEquals(listOf(Destination.Me, Destination.Settings), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `navigate pushes on Login's stack while signed out`() {
        stacks.apply(NavCommand.SwitchTo(Destination.Login))

        stacks.apply(NavCommand.Navigate(Destination.Signup))

        assertEquals(listOf(Destination.Login, Destination.Signup), stacks.auth.destinations())
    }

    @Test
    fun `sign in from Sign up goes back to Login`() {
        stacks.apply(NavCommand.SwitchTo(Destination.Login))
        stacks.apply(NavCommand.Navigate(Destination.Signup))

        stacks.apply(NavCommand.Navigate(Destination.Login))

        assertEquals(listOf(Destination.Login), stacks.auth.destinations())
    }

    @Test
    fun `navigate does nothing where there is no stack`() {
        stacks.apply(NavCommand.Navigate(club))

        assertEquals(Destination.Splash, stacks.root)
        assertEquals(listOf(Destination.Me), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `back pops the tab showing`() {
        signIn()
        stacks.apply(NavCommand.Navigate(club))

        stacks.apply(NavCommand.Back)

        assertEquals(listOf(Destination.Me), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `back on a tab's first screen does nothing`() {
        signIn()

        assertFalse(stacks.back())
    }

    // Tabs

    @Test
    fun `each tab keeps its own stack across tab switches`() {
        signIn()
        stacks.onTabSelected(Destination.Clubs)
        stacks.apply(NavCommand.Navigate(club))

        stacks.onTabSelected(Destination.Books)
        stacks.onTabSelected(Destination.Clubs)

        assertEquals(listOf(Destination.Clubs, club), stacks.tabDestinations(Destination.Clubs))
    }

    @Test
    fun `tapping the tab showing goes back to its first screen`() {
        signIn()
        stacks.onTabSelected(Destination.Clubs)
        stacks.apply(NavCommand.Navigate(club))
        stacks.apply(NavCommand.Navigate(discussion))

        stacks.onTabSelected(Destination.Clubs)

        assertEquals(listOf(Destination.Clubs), stacks.tabDestinations(Destination.Clubs))
    }

    // Presented flows

    @Test
    fun `present shows a flow over Home without the bottom bar`() {
        signIn()

        stacks.apply(NavCommand.Present(join))

        assertEquals(listOf<Destination>(join), stacks.presented.destinations())
        assertFalse(stacks.showsBottomBar)
    }

    @Test
    fun `navigate pushes on the presented flow`() {
        stacks.apply(NavCommand.SwitchTo(Destination.Login))
        stacks.apply(NavCommand.Present(join))

        stacks.apply(NavCommand.Navigate(Destination.Login))

        assertEquals(listOf(join, Destination.Login), stacks.presented.destinations())
        assertEquals(listOf(Destination.Login), stacks.auth.destinations())
    }

    @Test
    fun `back on the presented flow's first screen dismisses it`() {
        signIn()
        stacks.apply(NavCommand.Present(join))

        assertTrue(stacks.back())
        assertTrue(stacks.presented.isEmpty())
    }

    @Test
    fun `exit dismisses the presented flow`() {
        stacks.apply(NavCommand.SwitchTo(Destination.Login))
        stacks.apply(NavCommand.Present(join))
        stacks.apply(NavCommand.Navigate(Destination.Login))

        stacks.apply(NavCommand.Exit)

        assertTrue(stacks.presented.isEmpty())
    }

    @Test
    fun `signing in from the Join flow dismisses it`() {
        stacks.apply(NavCommand.SwitchTo(Destination.Login))
        stacks.apply(NavCommand.Present(join))
        stacks.apply(NavCommand.Navigate(Destination.Login))

        signIn()

        assertTrue(stacks.presented.isEmpty())
    }

    // Open

    @Test
    fun `open dismisses the presented flow and rebuilds the parent chain`() {
        signIn()
        stacks.apply(NavCommand.Present(join))

        stacks.apply(NavCommand.Open(discussion))

        assertTrue(stacks.presented.isEmpty())
        assertEquals(Destination.Clubs, stacks.currentTab)
        assertEquals(listOf(Destination.Clubs, club, discussion), stacks.tabDestinations(Destination.Clubs))
    }

    @Test
    fun `open replaces the tab's screens but keeps its first one`() {
        signIn()
        stacks.onTabSelected(Destination.Books)
        stacks.apply(NavCommand.Navigate(book))
        val firstScreen = stacks.tab(Destination.Books).first()

        stacks.apply(NavCommand.Open(Destination.BookDetails("b2")))

        assertEquals(listOf(Destination.Books, Destination.BookDetails("b2")), stacks.tabDestinations(Destination.Books))
        assertEquals(firstScreen, stacks.tab(Destination.Books).first())
    }

    @Test
    fun `open leaves the other tabs alone`() {
        signIn()
        stacks.apply(NavCommand.Navigate(Destination.Settings))

        stacks.apply(NavCommand.Open(club))

        assertEquals(listOf(Destination.Me, Destination.Settings), stacks.tabDestinations(Destination.Me))
    }

    @Test
    fun `open never switches the app root`() {
        stacks.apply(NavCommand.SwitchTo(Destination.Login))

        stacks.apply(NavCommand.Open(club))

        assertEquals(Destination.Login, stacks.root)
        assertEquals(listOf(Destination.Clubs), stacks.tabDestinations(Destination.Clubs))
    }

    @Test
    fun `opening a screen again makes a new entry`() {
        signIn()
        stacks.apply(NavCommand.Open(club))
        val first = stacks.tab(Destination.Clubs).last()

        stacks.apply(NavCommand.Open(club))

        assertNotEquals(first, stacks.tab(Destination.Clubs).last())
    }
}
