package com.ivangarzab.kluvs.navigation

import kotlinx.coroutines.flow.Flow

/**
 * Whether the app can open a feature destination yet. Something that opens a screen from outside
 * the app's own navigation (a tapped push notification) waits for [isHomeShown], so it doesn't open
 * over the splash or the sign-in screen. The app shell implements it.
 */
interface HomeNavigation {

    /** True while [Destination.Home] shows: the root every feature destination opens over. */
    val isHomeShown: Flow<Boolean>
}
