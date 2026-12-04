package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class NavigatorHelperTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = CoroutineScope(testDispatcher + Job())
    private val navigator = Navigator()
    private lateinit var helper: NavigatorHelper

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        startKoin {
            modules(
                module {
                    single { navigator }
                    single<CoroutineScope> { testScope }
                }
            )
        }
        helper = NavigatorHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `observeCommands delivers commands sent before it started then new ones in order`() {
        val received = mutableListOf<NavCommand>()
        navigator.navigate(Destination.ClubDetails("club-1"))

        val closeable = helper.observeCommands { received.add(it) }
        navigator.back()

        assertEquals(
            listOf(NavCommand.Navigate(Destination.ClubDetails("club-1")), NavCommand.Back),
            received
        )
        closeable.close()
    }

    @Test
    fun `closing stops delivery and holds later commands for the next listener`() {
        val first = mutableListOf<NavCommand>()
        helper.observeCommands { first.add(it) }.close()

        navigator.navigate(Destination.Settings)

        val second = mutableListOf<NavCommand>()
        val closeable = helper.observeCommands { second.add(it) }

        assertEquals(emptyList(), first)
        assertEquals(listOf<NavCommand>(NavCommand.Navigate(Destination.Settings)), second)
        closeable.close()
    }
}
