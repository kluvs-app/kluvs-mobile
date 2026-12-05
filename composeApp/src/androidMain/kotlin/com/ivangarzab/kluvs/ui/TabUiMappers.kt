package com.ivangarzab.kluvs.ui

import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.navigation.Destination

/** The bottom bar's icon for each of Home's tabs. */
internal val Destination.tabIcon: IconType
    get() = when (this) {
        Destination.Clubs -> IconType.Club
        Destination.Books -> IconType.Book
        else -> IconType.User
    }

/** The bottom bar's label for each of Home's tabs. */
internal val Destination.tabLabel: Int
    get() = when (this) {
        Destination.Clubs -> R.string.clubs
        Destination.Books -> R.string.books
        else -> R.string.me
    }
