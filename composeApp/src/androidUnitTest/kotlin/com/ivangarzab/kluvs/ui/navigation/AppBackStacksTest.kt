package com.ivangarzab.kluvs.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Tab
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppBackStacksTest {

    private lateinit var stacks: AppBackStacks

    @BeforeTest
    fun setup() {
        stacks = AppBackStacks(
            root = mutableListOf(RootKey.Login),
            tabs = Tab.entries.associateWith { mutableListOf<NavKey>(TabRootKey(it)) },
            currentTab = mutableStateOf(Tab.ME)
        )
    }

    private fun AppBackStacks.destinations(tab: Tab) = tab(tab).map { (it as? ScreenKey)?.destination ?: it }

    private fun AppBackStacks.rootDestinations() = root.map { (it as? ScreenKey)?.destination ?: it }

    @Test
    fun `signing in shows Main on the Me tab`() {
        stacks.resetTo(RootKey.Main)

        assertEquals(listOf<NavKey>(RootKey.Main), stacks.root)
        assertEquals(Tab.ME, stacks.currentTab)
        assertTrue(stacks.showsBottomBar)
    }

    @Test
    fun `an in-tab move switches to its tab and pushes there`() {
        stacks.resetTo(RootKey.Main)

        stacks.apply(NavCommand.Navigate(Destination.ClubDetails("c1")))

        assertEquals(Tab.CLUBS, stacks.currentTab)
        assertEquals(listOf(TabRootKey(Tab.CLUBS), Destination.ClubDetails("c1")), stacks.destinations(Tab.CLUBS))
        assertEquals(listOf<Any>(TabRootKey(Tab.ME)), stacks.destinations(Tab.ME))
    }

    @Test
    fun `a discussion opens on the tab that is showing`() {
        stacks.resetTo(RootKey.Main)

        stacks.apply(NavCommand.Navigate(Destination.Discussion("c1", "d1")))

        assertEquals(Tab.ME, stacks.currentTab)
        assertEquals(listOf(TabRootKey(Tab.ME), Destination.Discussion("c1", "d1")), stacks.destinations(Tab.ME))
    }

    @Test
    fun `the bottom bar hides below a tab's first screen`() {
        stacks.resetTo(RootKey.Main)

        stacks.apply(NavCommand.Navigate(Destination.BookDetails("b1")))

        assertFalse(stacks.showsBottomBar)
    }

    @Test
    fun `each tab keeps its own history across tab switches`() {
        stacks.resetTo(RootKey.Main)
        stacks.apply(NavCommand.Navigate(Destination.ClubDetails("c1")))

        stacks.onTabSelected(Tab.BOOKS)
        stacks.onTabSelected(Tab.CLUBS)

        assertEquals(listOf(TabRootKey(Tab.CLUBS), Destination.ClubDetails("c1")), stacks.destinations(Tab.CLUBS))
    }

    @Test
    fun `settings opens over the tabs and back closes it`() {
        stacks.resetTo(RootKey.Main)

        stacks.apply(NavCommand.Navigate(Destination.Settings))
        assertFalse(stacks.showsTabs)

        assertTrue(stacks.back())
        assertEquals(listOf<NavKey>(RootKey.Main), stacks.root)
    }

    @Test
    fun `back pops the tab showing`() {
        stacks.resetTo(RootKey.Main)
        stacks.apply(NavCommand.Navigate(Destination.ClubDetails("c1")))

        stacks.apply(NavCommand.Back)

        assertEquals(listOf<Any>(TabRootKey(Tab.CLUBS)), stacks.destinations(Tab.CLUBS))
    }

    @Test
    fun `back on a tab's first screen does nothing`() {
        stacks.resetTo(RootKey.Main)

        assertFalse(stacks.back())
        assertEquals(listOf<NavKey>(RootKey.Main), stacks.root)
    }

    @Test
    fun `joining from the Join screen leaves it for the club`() {
        stacks.resetTo(RootKey.Main)
        stacks.apply(NavCommand.Navigate(Destination.Join("token")))

        stacks.apply(NavCommand.Navigate(Destination.ClubDetails("c1")))

        assertEquals(listOf<NavKey>(RootKey.Main), stacks.root)
        assertEquals(Tab.CLUBS, stacks.currentTab)
        assertEquals(Destination.ClubDetails("c1"), (stacks.tab(Tab.CLUBS).last() as ScreenKey).destination)
    }

    @Test
    fun `the same move twice opens one screen`() {
        stacks.resetTo(RootKey.Main)

        stacks.apply(NavCommand.Navigate(Destination.Settings))
        stacks.apply(NavCommand.Navigate(Destination.Settings))

        assertEquals(listOf(RootKey.Main, Destination.Settings), stacks.rootDestinations())
    }

    @Test
    fun `a move into a tab before Main shows is held until it does`() {
        stacks.apply(NavCommand.Navigate(Destination.ClubDetails("c1")))
        assertEquals(listOf<NavKey>(RootKey.Login), stacks.root)

        stacks.resetTo(RootKey.Main)

        assertEquals(Tab.CLUBS, stacks.currentTab)
        assertEquals(Destination.ClubDetails("c1"), (stacks.tab(Tab.CLUBS).last() as ScreenKey).destination)
    }

    @Test
    fun `a held move is dropped when Main never shows`() {
        stacks.apply(NavCommand.Navigate(Destination.ClubDetails("c1")))

        stacks.resetTo(RootKey.Login)
        stacks.resetTo(RootKey.Main)

        assertEquals(listOf<Any>(TabRootKey(Tab.CLUBS)), stacks.destinations(Tab.CLUBS))
    }

    @Test
    fun `signing in again starts every tab fresh`() {
        stacks.resetTo(RootKey.Main)
        stacks.apply(NavCommand.Navigate(Destination.BookDetails("b1")))

        stacks.resetTo(RootKey.Login)
        stacks.resetTo(RootKey.Main)

        assertEquals(Tab.ME, stacks.currentTab)
        Tab.entries.forEach { assertEquals(listOf<Any>(TabRootKey(it)), stacks.destinations(it)) }
    }

    @Test
    fun `back from Join opened signed out returns to Login`() {
        stacks.root.add(ScreenKey(Destination.Join("token")))

        stacks.apply(NavCommand.Back)

        assertEquals(listOf<NavKey>(RootKey.Login), stacks.root)
    }
}
