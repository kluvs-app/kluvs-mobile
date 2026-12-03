package com.ivangarzab.kluvs.presentation.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivangarzab.kluvs.presentation.Closeable
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.component.inject

/**
 * Base for every `{Name}ViewModelHelper`: the iOS bridge to a [BaseViewModel]. Subclasses bind
 * [S] and [M] to their screen's state and modal (Swift sees the concrete types) and add only
 * action passthroughs; the modal intents are already here.
 *
 * The Helper owns its ViewModel's lifetime, like a `NavBackStackEntry` does on Android: the
 * ViewModel lives in the Helper's [ViewModelStore], and [close] clears it. Subclasses declare
 * `override val viewModel: XViewModel by viewModel()`, never `by inject()`, which would hand back
 * a ViewModel no store owns and so nothing could ever clear.
 */
abstract class BaseViewModelHelper<S : Any, M : Any> : KoinComponent, ScreenEffectSource {

    protected abstract val viewModel: BaseViewModel<S, M>
    private val coroutineScope: CoroutineScope by inject()

    @PublishedApi
    internal val viewModelStore = ViewModelStore()

    /** Resolves [VM] from Koin into this Helper's [ViewModelStore], so [close] clears it. */
    protected inline fun <reified VM : BaseViewModel<S, M>> viewModel(): Lazy<VM> = lazy {
        val factory = viewModelFactory { initializer { get<VM>() } }
        ViewModelProvider.create(viewModelStore, factory)[VM::class]
    }

    fun observeState(callback: (S) -> Unit): Closeable {
        val job = viewModel.state.onEach { callback(it) }.launchIn(coroutineScope)
        return Closeable { job.cancel() }
    }

    /** Delivers the open modal, or null, now and on every change. Only screens with modals call it. */
    fun observeModal(callback: (M?) -> Unit): Closeable {
        val job = viewModel.activeModal.onEach { callback(it) }.launchIn(coroutineScope)
        return Closeable { job.cancel() }
    }

    fun onOpenModal(modal: M) = viewModel.onOpenModal(modal)
    fun onDismissModal() = viewModel.onDismissModal()
    fun onBackClicked() = viewModel.onBackClicked()

    override fun observeScreenEffects(callback: (ScreenEffect) -> Unit): Closeable {
        val job = viewModel.screenEffects.onEach { callback(it) }.launchIn(coroutineScope)
        return Closeable { job.cancel() }
    }

    /**
     * Clears the ViewModel: cancels its `viewModelScope` and runs `onCleared()`. The Swift
     * Wrapper calls this from `deinit`, when its screen is gone for good.
     */
    fun close() {
        viewModelStore.clear()
    }
}
