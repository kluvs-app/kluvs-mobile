package com.ivangarzab.kluvs.navigation

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Carries navigation from ViewModels to the platform. ViewModels send commands; the platform's
 * root listener collects [commands] and applies each one to its own back stack.
 *
 * Each command is delivered once, in the order sent. A command sent while nothing listens (before
 * the platform's listener starts, or while it restarts) is held until it does. ViewModels never
 * read the back stack, so where it lives can change without touching them.
 *
 * A singleton in Koin. Exactly one listener should collect [commands]: a second one would split
 * the commands between them.
 */
class Navigator {

    private val channel = Channel<NavCommand>(Channel.UNLIMITED)

    /** The commands to apply, for the platform's root listener. */
    val commands: Flow<NavCommand> = channel.receiveAsFlow()

    fun navigate(destination: Destination) {
        channel.trySend(NavCommand.Navigate(destination))
    }

    fun back() {
        channel.trySend(NavCommand.Back)
    }

    fun exit() {
        channel.trySend(NavCommand.Exit)
    }

    fun present(destination: Destination) {
        channel.trySend(NavCommand.Present(destination))
    }

    /** For destinations opened from outside any stack. Requires a [Destination.parent]. */
    fun open(destination: Destination) {
        require(destination.parent != null) { "$destination has no parent to open in" }
        channel.trySend(NavCommand.Open(destination))
    }

    fun switchTo(destination: Destination) {
        channel.trySend(NavCommand.SwitchTo(destination))
    }
}
