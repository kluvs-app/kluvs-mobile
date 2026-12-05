package com.ivangarzab.kluvs.presentation.viewmodel

import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.NoticeKey
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelTest {

    private data class TestState(val count: Int = 0)

    private sealed class TestModal {
        data object First : TestModal()
        data object Second : TestModal()
    }

    private class TestViewModel : BaseViewModel<TestState, TestModal>(TestState()) {
        val opened = mutableListOf<TestModal>()
        val closed = mutableListOf<TestModal>()

        fun increment() = updateState { it.copy(count = currentState.count + 1) }
        fun openUrl(url: String) = send(PlatformEffect.OpenUrl(url))
        fun notify(effect: ScreenEffect) = send(effect)
        fun saveSucceeded(from: TestModal) = closeModal(ifShowing = from)
        fun goTo(destination: Destination) = navigate(destination)
        fun leave() = back()
        fun leaveFlow() = exit()
        fun showOver(destination: Destination) = present(destination)
        fun openFromOutside(destination: Destination) = open(destination)

        override fun onModalOpened(modal: TestModal) {
            opened += modal
        }

        override fun onModalClosed(modal: TestModal) {
            closed += modal
        }
    }

    private class RecordingHandler : PlatformEffectHandler {
        val handled = mutableListOf<PlatformEffect>()
        override fun handle(effect: PlatformEffect) {
            handled += effect
        }
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun `updateState changes state`() {
        val viewModel = TestViewModel()

        viewModel.increment()
        viewModel.increment()

        assertEquals(TestState(count = 2), viewModel.state.value)
    }

    @Test
    fun `platform effects go to the handler from Koin`() {
        val handler = RecordingHandler()
        startKoin { modules(module { single<PlatformEffectHandler> { handler } }) }
        val viewModel = TestViewModel()

        viewModel.openUrl("https://example.com")

        assertEquals(listOf<PlatformEffect>(PlatformEffect.OpenUrl("https://example.com")), handler.handled)
    }

    @Test
    fun `a ViewModel that never sends a platform effect doesn't need Koin`() {
        // No startKoin: building and using the ViewModel must not look up the handler
        val viewModel = TestViewModel()

        viewModel.increment()

        assertEquals(1, viewModel.state.value.count)
    }

    @Test
    fun `screen effects reach the collector`() = runTest {
        val viewModel = TestViewModel()
        val collected = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(collected) }
        val first = ScreenEffect.ShowSnackbar(SnackbarMessage.Text("first"))
        val second = ScreenEffect.ShowSnackbar(SnackbarMessage.Notice(NoticeKey.SAVE_SUCCESS))

        viewModel.notify(first)
        viewModel.notify(second)

        assertEquals(listOf<ScreenEffect>(first, second), collected)
    }

    @Test
    fun `screen effects sent while nobody listens are dropped`() = runTest {
        val viewModel = TestViewModel()
        viewModel.notify(ScreenEffect.ShowSnackbar(SnackbarMessage.Text("missed")))

        val collected = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(collected) }

        assertEquals(emptyList(), collected)
    }

    @Test
    fun `no modal is open at first`() {
        assertNull(TestViewModel().activeModal.value)
    }

    @Test
    fun `onOpenModal opens the modal and runs the open hook`() {
        val viewModel = TestViewModel()

        viewModel.onOpenModal(TestModal.First)

        assertEquals(TestModal.First, viewModel.activeModal.value)
        assertEquals(listOf<TestModal>(TestModal.First), viewModel.opened)
    }

    @Test
    fun `onOpenModal replaces the open modal without running its close hook`() {
        val viewModel = TestViewModel()
        viewModel.onOpenModal(TestModal.First)

        viewModel.onOpenModal(TestModal.Second)

        assertEquals(TestModal.Second, viewModel.activeModal.value)
        assertEquals(emptyList(), viewModel.closed)
    }

    @Test
    fun `onDismissModal closes the modal and runs the close hook`() {
        val viewModel = TestViewModel()
        viewModel.onOpenModal(TestModal.First)

        viewModel.onDismissModal()

        assertNull(viewModel.activeModal.value)
        assertEquals(listOf<TestModal>(TestModal.First), viewModel.closed)
    }

    @Test
    fun `onDismissModal with nothing open does nothing`() {
        val viewModel = TestViewModel()

        viewModel.onDismissModal()

        assertNull(viewModel.activeModal.value)
        assertEquals(emptyList(), viewModel.closed)
    }

    @Test
    fun `closeModal closes the modal it was given`() {
        val viewModel = TestViewModel()
        viewModel.onOpenModal(TestModal.First)

        viewModel.saveSucceeded(from = TestModal.First)

        assertNull(viewModel.activeModal.value)
        assertEquals(listOf<TestModal>(TestModal.First), viewModel.closed)
    }

    @Test
    fun `closeModal leaves alone a modal the user switched to`() {
        val viewModel = TestViewModel()
        viewModel.onOpenModal(TestModal.Second)

        viewModel.saveSucceeded(from = TestModal.First)

        assertEquals(TestModal.Second, viewModel.activeModal.value)
        assertEquals(emptyList(), viewModel.closed)
    }

    @Test
    fun `navigate and back go to the Navigator from Koin`() = runTest {
        val navigator = Navigator()
        startKoin { modules(module { single { navigator } }) }
        val viewModel = TestViewModel()
        val collected = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(collected) }
        val destination = Destination.ClubDetails(clubId = "c1")

        viewModel.goTo(destination)
        viewModel.leave()

        assertEquals(listOf(NavCommand.Navigate(destination), NavCommand.Back), collected)
    }

    @Test
    fun `exit present and open go to the Navigator from Koin`() = runTest {
        val navigator = Navigator()
        startKoin { modules(module { single { navigator } }) }
        val viewModel = TestViewModel()
        val collected = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(collected) }
        val join = Destination.Join(token = "t1")
        val club = Destination.ClubDetails(clubId = "c1")

        viewModel.showOver(join)
        viewModel.leaveFlow()
        viewModel.openFromOutside(club)

        assertEquals(listOf(NavCommand.Present(join), NavCommand.Exit, NavCommand.Open(club)), collected)
    }

    @Test
    fun `present closes the open modal and runs the close hook`() {
        startKoin { modules(module { single { Navigator() } }) }
        val viewModel = TestViewModel()
        viewModel.onOpenModal(TestModal.First)

        viewModel.showOver(Destination.Join(token = "t1"))

        assertNull(viewModel.activeModal.value)
        assertEquals(listOf<TestModal>(TestModal.First), viewModel.closed)
    }

    @Test
    fun `navigate closes the open modal and runs the close hook`() {
        startKoin { modules(module { single { Navigator() } }) }
        val viewModel = TestViewModel()
        viewModel.onOpenModal(TestModal.First)

        viewModel.goTo(Destination.Settings)

        assertNull(viewModel.activeModal.value)
        assertEquals(listOf<TestModal>(TestModal.First), viewModel.closed)
    }

    @Test
    fun `back closes the open modal and runs the close hook`() {
        startKoin { modules(module { single { Navigator() } }) }
        val viewModel = TestViewModel()
        viewModel.onOpenModal(TestModal.First)

        viewModel.leave()

        assertNull(viewModel.activeModal.value)
        assertEquals(listOf<TestModal>(TestModal.First), viewModel.closed)
    }
}
