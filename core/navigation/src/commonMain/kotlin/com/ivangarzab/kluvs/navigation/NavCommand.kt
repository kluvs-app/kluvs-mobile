package com.ivangarzab.kluvs.navigation

/** One move the [Navigator] asks the platform to make on its back stack. */
sealed interface NavCommand {

    /** Open [destination] where its [Destination.placement] says. */
    data class Navigate(val destination: Destination) : NavCommand

    /** Close the screen on top. */
    data object Back : NavCommand
}
