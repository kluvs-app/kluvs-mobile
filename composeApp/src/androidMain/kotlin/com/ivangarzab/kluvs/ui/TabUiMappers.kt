package com.ivangarzab.kluvs.ui

import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.navigation.Destination

/** The bottom bar's icon for each of Home's tabs: filled when [selected], outlined otherwise. */
internal fun Destination.tabIcon(selected: Boolean): IconType = when (this) {
    Destination.Clubs -> if (selected) IconType.Club else IconType.ClubOutlined
    Destination.Books -> if (selected) IconType.Book else IconType.BookOutlined
    else -> if (selected) IconType.Profile else IconType.ProfileOutlined
}

/** The bottom bar's label for each of Home's tabs. */
internal val Destination.tabLabel: Int
    get() = when (this) {
        Destination.Clubs -> R.string.clubs
        Destination.Books -> R.string.books
        else -> R.string.me
    }
