package com.ivangarzab.kluvs.navigation

import kotlinx.serialization.Serializable

/**
 * A full screen the app can navigate to. Sheets and dialogs are never destinations.
 *
 * Destinations form one tree through [parent]. A destination whose parent is a switcher (the app
 * root, or [Home]) is a child that switcher shows one at a time: [Navigator.switchTo] picks it.
 * Any other destination is pushed with [Navigator.navigate] on the stack the user is in; its
 * [parent] only matters when it opens from outside ([Navigator.open]: auto-join, deep links).
 *
 * Each case carries the IDs its screen needs to load on its own, plus those of its parents, so
 * it can open anywhere and rebuild the screens above it.
 */
@Serializable
sealed interface Destination {

    /**
     * What this destination hangs under: the switcher that shows it, or the screen it opens on
     * from outside. Null for children of the app root and for screens presented over everything
     * (Join): the command says which.
     *
     * The parent chain is what [Navigator.open] rebuilds, the default journey for a deep link:
     * `Discussion` opens as Clubs, then the club, then the discussion. It follows the
     * destination's URL (`/club/<clubId>/discussion/<discussionId>`).
     */
    val parent: Destination? get() = null

    /** While the app works out where to go: session restore, update check. Where the app starts. */
    @Serializable
    data object Splash : Destination

    /** The installed app is older than the backend supports. Nothing else is reachable. */
    @Serializable
    data object Update : Destination

    /** Signed out. Also pushed on the Join flow when joining signed out. */
    @Serializable
    data object Login : Destination

    @Serializable
    data object Signup : Destination {
        override val parent: Destination get() = Login
    }

    @Serializable
    data object ForgotPassword : Destination {
        override val parent: Destination get() = Login
    }

    /**
     * Signed in: draws the bottom bar and switches between [Me], [Clubs] and [Books], keeping
     * each one's stack. Re-tapping the one showing goes back to it.
     */
    @Serializable
    data object Home : Destination

    @Serializable
    data object Me : Destination {
        override val parent: Destination get() = Home
    }

    @Serializable
    data object Clubs : Destination {
        override val parent: Destination get() = Home
    }

    @Serializable
    data object Books : Destination {
        override val parent: Destination get() = Home
    }

    @Serializable
    data class ClubDetails(val clubId: String) : Destination {
        override val parent: Destination get() = Clubs
    }

    /** Opened from Me's Up Next and from a club's timeline. */
    @Serializable
    data class Discussion(val clubId: String, val discussionId: String) : Destination {
        override val parent: Destination get() = ClubDetails(clubId)
    }

    @Serializable
    data class BookDetails(val bookId: String) : Destination {
        override val parent: Destination get() = Books
    }

    @Serializable
    data object Settings : Destination {
        override val parent: Destination get() = Me
    }

    /** `/me/settings/notifications` */
    @Serializable
    data object NotificationSettings : Destination {
        override val parent: Destination get() = Settings
    }

    /** `/me/settings/account` */
    @Serializable
    data object AccountSettings : Destination {
        override val parent: Destination get() = Settings
    }

    /**
     * The first screen of the Join flow, presented over the app. An invite link, signed in or
     * not, carries its [token]; "Join with a code" on the Clubs list has none, so the code field
     * starts empty.
     */
    @Serializable
    data class Join(val token: String? = null) : Destination
}
