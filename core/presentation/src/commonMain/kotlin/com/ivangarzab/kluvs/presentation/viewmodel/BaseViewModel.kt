package com.ivangarzab.kluvs.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.EffectChannel
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Base for every screen ViewModel: owns the screen's single [state], its side effects, and the
 * modal (bottom sheet or confirmation dialog) on screen.
 *
 * Platform effects go to the platform's [PlatformEffectHandler], which comes from Koin the first
 * time one is sent, so a ViewModel that never sends one never needs it (nor do its tests).
 * Screen effects go to [screenEffects], collected by the platform's shared listener, and only
 * while it's listening. Navigation goes to the [Navigator], also from Koin on first use.
 *
 * [M] is the screen's sealed modal type, one case per sheet or dialog. At most one modal is open
 * at a time, in [activeModal], kept apart from [state] so the base can change it without a
 * screen's `copy`. A screen with no modals passes [Nothing]: it never reads [activeModal], so the
 * modal's flow is never created.
 *
 * [S] and [M] are bound to [Any] so Kotlin/Native exports them to Swift as typed generics.
 */
abstract class BaseViewModel<S : Any, M : Any>(initialState: S) : ViewModel(), KoinComponent {

    private val navigator: Navigator by inject()

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val platformEffectHandler: PlatformEffectHandler by inject()

    private val platformEffects by lazy {
        EffectChannel<PlatformEffect>().apply {
            handleWith(viewModelScope, platformEffectHandler::handle)
        }
    }

    // No replay: an effect sent while no screen listens is dropped, so a ViewModel that outlives
    // its screen (a tab switched away from mid-request) can't show it later, out of context.
    // The unlimited extra buffer only applies while someone listens, so tryEmit never fails.
    private val _screenEffects = MutableSharedFlow<ScreenEffect>(extraBufferCapacity = Channel.UNLIMITED)

    /** One-shot screen events, collected by the screen's shared listener. */
    val screenEffects: SharedFlow<ScreenEffect> = _screenEffects.asSharedFlow()

    // Lazy, so a screen with no modals (M = Nothing) never creates it.
    private val activeModalFlow = lazy { MutableStateFlow<M?>(null) }
    private val _activeModal by activeModalFlow

    /** The modal on screen, if any. Opened with [onOpenModal], closed with [onDismissModal] or [closeModal]. */
    val activeModal: StateFlow<M?> by lazy { _activeModal.asStateFlow() }

    protected val currentState: S get() = _state.value

    protected val currentModal: M? get() = _activeModal.value

    protected fun updateState(transform: (S) -> S) {
        _state.update(transform)
    }

    protected fun send(effect: PlatformEffect) {
        platformEffects.send(effect)
    }

    protected fun send(effect: ScreenEffect) {
        _screenEffects.tryEmit(effect)
    }

    /**
     * Pushes [destination] on the stack the user is in (or goes back to it if it's already
     * there), closing any modal open on this screen first.
     */
    protected fun navigate(destination: Destination) {
        closeOpenModal()
        navigator.navigate(destination)
    }

    /** Closes this screen, closing any modal open on it first. */
    protected fun back() {
        closeOpenModal()
        navigator.back()
    }

    /** Closes the flow this screen is in (dismisses a presented flow), closing any modal first. */
    protected fun exit() {
        closeOpenModal()
        navigator.exit()
    }

    /** Opens [destination]'s flow full screen over everything, closing any modal first. */
    protected fun present(destination: Destination) {
        closeOpenModal()
        navigator.present(destination)
    }

    /**
     * Opens [destination] in its home tab, as if from outside the app: dismisses any presented
     * flow. Closes any modal first.
     */
    protected fun open(destination: Destination) {
        closeOpenModal()
        navigator.open(destination)
    }

    /** The screen's own back button. System back is handled by the platform's back stack. */
    fun onBackClicked() = back()

    /** Opens [modal], replacing any modal already open. */
    fun onOpenModal(modal: M) {
        _activeModal.value = modal
        onModalOpened(modal)
    }

    /**
     * Closes the open modal. Every way of closing calls it: Cancel, the close button, swipe down,
     * back, a tap outside. Confirming a dialog closes it too.
     */
    fun onDismissModal() {
        currentModal?.let { closeModal(ifShowing = it) }
    }

    /**
     * Closes the open modal, but only if it's still [ifShowing]. A save that succeeds calls this
     * with the sheet it came from: the user may have dismissed it mid-save and opened another
     * one, which must stay open.
     */
    protected fun closeModal(ifShowing: M) {
        if (currentModal != ifShowing) return
        _activeModal.value = null
        onModalClosed(ifShowing)
    }

    /** Runs after [modal] opens, e.g. to load what it shows. */
    protected open fun onModalOpened(modal: M) {}

    /** Runs after [modal] closes, however it closed, e.g. to clear its fields. */
    protected open fun onModalClosed(modal: M) {}

    // Leaving the screen closes its modal. Checks the flow exists first, so leaving a screen
    // with no modals doesn't create it.
    private fun closeOpenModal() {
        if (!activeModalFlow.isInitialized()) return
        currentModal?.let { closeModal(ifShowing = it) }
    }
}
