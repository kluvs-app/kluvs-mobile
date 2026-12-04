package com.ivangarzab.kluvs.navigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalCoroutinesApi::class)
class NavigatorTest {

    private val clubDetails = Destination.ClubDetails(clubId = "c1")

    @Test
    fun `commands reach the listener in the order sent`() = runTest {
        val navigator = Navigator()
        val collected = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(collected) }

        navigator.navigate(clubDetails)
        navigator.back()

        assertEquals(listOf(NavCommand.Navigate(clubDetails), NavCommand.Back), collected)
    }

    @Test
    fun `a command sent before anyone listens is held until a listener starts`() = runTest {
        val navigator = Navigator()
        navigator.navigate(clubDetails)

        val collected = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(collected) }

        assertEquals(listOf<NavCommand>(NavCommand.Navigate(clubDetails)), collected)
    }

    @Test
    fun `a command is delivered only once across listener restarts`() = runTest {
        val navigator = Navigator()
        navigator.navigate(clubDetails)
        val first = mutableListOf<NavCommand>()
        val firstListener = launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(first) }
        firstListener.cancel()

        navigator.back()
        val second = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(second) }

        assertEquals(listOf<NavCommand>(NavCommand.Navigate(clubDetails)), first)
        assertEquals(listOf<NavCommand>(NavCommand.Back), second)
    }

    @Test
    fun `every move becomes its command`() = runTest {
        val navigator = Navigator()
        val collected = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(collected) }
        val join = Destination.Join(token = "t1")

        navigator.switchTo(Destination.Main)
        navigator.present(join)
        navigator.exit()
        navigator.open(clubDetails)

        assertEquals(
            listOf(NavCommand.SwitchTo(Destination.Main), NavCommand.Present(join), NavCommand.Exit, NavCommand.Open(clubDetails)),
            collected
        )
    }

    @Test
    fun `open refuses a destination with no parent`() {
        assertFailsWith<IllegalArgumentException> { Navigator().open(Destination.Join(token = "t1")) }
    }
}
