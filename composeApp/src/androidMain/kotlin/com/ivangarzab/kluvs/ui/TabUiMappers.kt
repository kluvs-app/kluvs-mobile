package com.ivangarzab.kluvs.ui

import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.navigation.Tab

/** The bottom bar's icon for each tab. */
internal val Tab.icon: IconType
    get() = when (this) {
        Tab.ME -> IconType.User
        Tab.CLUBS -> IconType.Club
        Tab.BOOKS -> IconType.Book
    }

/** The bottom bar's label for each tab. */
internal val Tab.label: Int
    get() = when (this) {
        Tab.ME -> R.string.me
        Tab.CLUBS -> R.string.clubs
        Tab.BOOKS -> R.string.books
    }
