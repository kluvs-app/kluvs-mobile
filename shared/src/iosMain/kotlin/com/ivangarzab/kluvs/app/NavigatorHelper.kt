package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.plus
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * The purpose of this class is to wrap the [Navigator] for easier use and access on the iOS side.
 */
@Suppress("unused")
class NavigatorHelper : KoinComponent {

    private val navigator: Navigator by inject()
    private val coroutineScope: CoroutineScope by inject()

    /**
     * iOS-friendly observation method for the navigation commands ViewModels send. Exactly one
     * root listener should observe them: a second one would split the commands between them.
     *
     * The callback runs on the main thread, in the order the commands were sent, so the listener
     * can apply each one to its back stacks right away.
     *
     * Returns a [Closeable] that can be used to cancel the observation.
     */
    fun observeCommands(callback: (NavCommand) -> Unit): Closeable {
        val job = navigator.commands
            .onEach { callback(it) }
            .launchIn(coroutineScope + Dispatchers.Main)
        return Closeable { job.cancel() }
    }
}
