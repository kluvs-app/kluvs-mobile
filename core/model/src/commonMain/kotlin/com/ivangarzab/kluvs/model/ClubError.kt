package com.ivangarzab.kluvs.model

/**
 * The failures the app itself reports for club actions, as opposed to the ones the backend answers
 * with (see [AppError]). Each case says what went wrong; `Throwable.toDisplayMessage()` in
 * `core:presentation` picks the copy. The messages here are for logs only.
 */
sealed class ClubError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    data object CannotChangeOwnRole : ClubError("Cannot change own role")

    /** Ownership is transferred, never assigned as a role. */
    data object CannotAssignOwner : ClubError("Cannot assign the OWNER role")
    data object AlreadyOwner : ClubError("Already the owner")
    data object CannotRemoveSelf : ClubError("Cannot remove self from the club")

    /** A Board post that's empty or too long. */
    data object InvalidPost : ClubError("Invalid post content")

    /** The old invite link was turned off but no new one was created: the club is left PRIVATE. */
    class InviteRotationFailed(cause: Throwable) : ClubError("Invite rotation failed halfway", cause)
}
