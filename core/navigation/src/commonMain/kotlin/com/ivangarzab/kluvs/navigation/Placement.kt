package com.ivangarzab.kluvs.navigation

/**
 * Where a [Destination] opens. Each destination decides its own, so ViewModels never pick a tab.
 */
sealed interface Placement {

    /** Belongs to [tab]'s section: switch to [tab] and push it on that tab's stack. */
    data class InTab(val tab: Tab) : Placement

    /** Has no section of its own: push it on the stack of whichever tab is showing. */
    data object CurrentTab : Placement

    /** Full screen above the tabs, on no tab's stack. */
    data object OverTabs : Placement
}
