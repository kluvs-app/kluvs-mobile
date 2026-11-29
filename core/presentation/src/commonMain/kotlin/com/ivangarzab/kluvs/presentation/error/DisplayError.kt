package com.ivangarzab.kluvs.presentation.error

import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.model.AppError

/**
 * A full-screen load failure as the UI shows it: the [message] from [toDisplayMessage], plus
 * whether it was a [AppError.NoConnection], which gets its own illustration.
 */
data class DisplayError(
    val message: String,
    val isNoConnection: Boolean = false,
)

fun Throwable.toDisplayError(): DisplayError =
    DisplayError(message = toDisplayMessage(), isNoConnection = toAppError() == AppError.NoConnection)
