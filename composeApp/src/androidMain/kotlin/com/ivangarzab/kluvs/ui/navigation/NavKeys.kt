package com.ivangarzab.kluvs.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Tab
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Screens of the root back stack that only Android knows about: the app-level ones. */
@Serializable
sealed interface RootKey : NavKey {
    @Serializable data object Login : RootKey
    @Serializable data object Signup : RootKey
    @Serializable data object ForgotPassword : RootKey
    @Serializable data object Update : RootKey

    /** The tabs, each with its own back stack (see [AppBackStacks]). */
    @Serializable data object Main : RootKey
}

/** The first screen of [tab]'s back stack. */
@Serializable
data class TabRootKey(val tab: Tab) : NavKey

/**
 * A [Destination] on a back stack. [id] makes each push its own entry, so the same destination
 * twice (on one stack or two tabs) gets its own state and ViewModels.
 */
@Serializable
data class ScreenKey @OptIn(ExperimentalUuidApi::class) constructor(
    val destination: Destination,
    val id: String = Uuid.random().toString()
) : NavKey
