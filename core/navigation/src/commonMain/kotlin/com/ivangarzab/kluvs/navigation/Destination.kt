package com.ivangarzab.kluvs.navigation

import kotlinx.serialization.Serializable

/**
 * A full screen the app can navigate to. Sheets and dialogs are never destinations.
 *
 * Each case carries the IDs needed to rebuild its parent screens (think of its URL:
 * `/club/<clubId>/discussion/<discussionId>`), so a predefined back stack can be built from
 * destinations alone. Each screen must load from those IDs alone.
 */
@Serializable
sealed interface Destination {

    /** Where this destination opens. */
    val placement: Placement

    @Serializable
    data class ClubDetails(val clubId: String) : Destination {
        override val placement: Placement get() = Placement.InTab(Tab.CLUBS)
    }

    /** Opened from more than one section (Me's Up Next, a club's timeline), so it stays on the tab that opened it. */
    @Serializable
    data class Discussion(val clubId: String, val discussionId: String) : Destination {
        override val placement: Placement get() = Placement.CurrentTab
    }

    @Serializable
    data class BookDetails(val bookId: String) : Destination {
        override val placement: Placement get() = Placement.InTab(Tab.BOOKS)
    }

    @Serializable
    data object Settings : Destination {
        override val placement: Placement get() = Placement.OverTabs
    }

    /** Opened from an invite link, signed in or not. */
    @Serializable
    data class Join(val token: String) : Destination {
        override val placement: Placement get() = Placement.OverTabs
    }
}
