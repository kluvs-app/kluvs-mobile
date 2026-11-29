package com.ivangarzab.kluvs.presentation.state

import com.ivangarzab.kluvs.presentation.error.DisplayError

/**
 * Shared interface defining general screen states.
 */
sealed interface ScreenState {
    data object Loading : ScreenState
    data class Error(val error: DisplayError) : ScreenState
    data object Empty : ScreenState
    data object Content : ScreenState
}