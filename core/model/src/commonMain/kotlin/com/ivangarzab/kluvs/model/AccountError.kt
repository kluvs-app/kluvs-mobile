package com.ivangarzab.kluvs.model

/**
 * The failures the app itself reports for changes to the member's profile and sign-in methods, as
 * opposed to the ones the backend answers with (see [AppError]). Each case says what went wrong;
 * `Throwable.toDisplayMessage()` in `core:presentation` picks the copy. The messages here are for
 * logs only.
 */
sealed class AccountError(message: String) : Exception(message) {
    data object NameBlank : AccountError("Name is blank")
    data object HandleBlank : AccountError("Handle is blank")
    data object HandleInvalid : AccountError("Handle has an invalid format")

    /** Unlinking it would lock the member out. */
    data object LastSignInMethod : AccountError("Cannot unlink the last sign-in method")
}
