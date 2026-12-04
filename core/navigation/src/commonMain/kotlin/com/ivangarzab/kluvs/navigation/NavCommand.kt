package com.ivangarzab.kluvs.navigation

/** One move the [Navigator] asks the platform to make on its back stacks. */
sealed interface NavCommand {

    /**
     * Push [destination] on the stack the user is in. If it's already on that stack, go back to
     * it instead, so no destination shows twice.
     */
    data class Navigate(val destination: Destination) : NavCommand

    /** Close the screen on top. */
    data object Back : NavCommand

    /** Close the current flow: a presented flow is dismissed. */
    data object Exit : NavCommand

    /**
     * Open [destination]'s flow full screen over whatever shows, with its own stack. Dismissing
     * it returns to what was underneath.
     */
    data class Present(val destination: Destination) : NavCommand

    /**
     * Open [destination] from outside any stack: dismiss any presented flow, then rebuild its
     * [Destination.parent] chain. Each switcher in the chain switches to the child that leads to
     * it, and the screens below the switcher are pushed in order, ending with [destination].
     */
    data class Open(val destination: Destination) : NavCommand

    /**
     * Show [destination] as its parent switcher's child (the app root when it has no parent).
     * The app root clears the stacks when it switches; [Destination.Main] keeps each child's
     * stack. Does nothing if it already shows.
     */
    data class SwitchTo(val destination: Destination) : NavCommand
}
