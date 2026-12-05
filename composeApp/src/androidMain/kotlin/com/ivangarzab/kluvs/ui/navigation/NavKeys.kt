package com.ivangarzab.kluvs.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.ivangarzab.kluvs.navigation.Destination
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * A [Destination] on a back stack. [id] makes each push its own entry, so the same destination
 * twice (on two tabs, or opened again after leaving it) gets its own state and ViewModels.
 */
@Serializable
data class ScreenKey @OptIn(ExperimentalUuidApi::class) constructor(
    val destination: Destination,
    val id: String = Uuid.random().toString()
) : NavKey
