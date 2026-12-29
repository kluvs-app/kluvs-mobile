package com.ivangarzab.kluvs.presentation.text

/**
 * Text that shared code picks and a platform shows. Shared code names the message; each platform
 * turns it into a String with its own `resolve()`. Only for messages a ViewModel chooses: a
 * screen's own copy is looked up in the screen (see .claude/rules/strings.md).
 */
sealed class UiText {
    /** Text shown as is: it comes from outside the app's strings, such as the backend's own error text. */
    data class Raw(val text: String) : UiText()

    /** Copy from the app's string resources. */
    data class Res(val key: TextKey) : UiText()
}

/**
 * One case per message shared code can show, carrying the values its text needs. The words live in
 * each platform's app strings. Adding a case means adding it to both platforms' `resolve()`.
 */
sealed class TextKey {
    // Profile and account
    data object ProfileUpdated : TextKey()
    data object PasswordUpdated : TextKey()

    // Clubs
    data object ClubCreated : TextKey()
    data object ClubNameUpdated : TextKey()
    data object ClubDeleted : TextKey()
    data object ClubLeft : TextKey()
    data class WelcomeToClub(val clubName: String) : TextKey()
    data object JoinPolicyUpdated : TextKey()
    data object InviteLinkRotated : TextKey()

    // Members
    data object MemberRoleUpdated : TextKey()
    data object MemberRemoved : TextKey()
    data object OwnershipTransferred : TextKey()

    // Sessions
    data object SessionCreated : TextKey()
    data object SessionUpdated : TextKey()
    data object SessionDeleted : TextKey()

    /** [creditedCount] is how many readers got credit; null when the server didn't say. */
    data class SessionEnded(val creditedCount: Int?) : TextKey()
    data object ProgressUpdated : TextKey()
    data object ReadJoined : TextKey()
    data object ReadOptedOut : TextKey()

    // Discussions
    data object DiscussionCreated : TextKey()
    data object DiscussionUpdated : TextKey()
    data object DiscussionDeleted : TextKey()

    // Failures of any request, one per `AppError` (mapped by `toDisplayMessage()`)
    data object NoConnection : TextKey()
    data object Timeout : TextKey()
    data object SessionExpired : TextKey()
    data object NotAllowed : TextKey()
    data object NotFound : TextKey()
    data object InvalidRequest : TextKey()
    data object AlreadyExists : TextKey()
    data object ServerError : TextKey()
    data object UnknownError : TextKey()
    data object MultipleErrors : TextKey()

    // Club failures, one per `ClubError`
    data object CannotChangeOwnRole : TextKey()
    data object CannotAssignOwner : TextKey()
    data object AlreadyOwner : TextKey()
    data object CannotRemoveSelf : TextKey()
    data object InvalidPost : TextKey()
    data object InviteRotationFailed : TextKey()

    // Account failures, one per `AccountError`, then the ones the settings screens pick
    data object NameBlank : TextKey()
    data object HandleBlank : TextKey()
    data object HandleInvalid : TextKey()
    data object LastSignInMethod : TextKey()
    data object HandleInvalidCharacters : TextKey()
    data object AppleLinkFailed : TextKey()
    data object ImageReadFailed : TextKey()

    // Joining a club
    data object InvalidInviteCode : TextKey()
    data class AlreadyInClub(val clubName: String) : TextKey()

    // Form validation
    data object EmailRequired : TextKey()
    data object EmailInvalid : TextKey()
    data object PasswordRequired : TextKey()
    data class PasswordTooShort(val minLength: Int) : TextKey()
    data object PasswordsDoNotMatch : TextKey()

    // Auth failures, one per user-facing `AuthError` (mapped in feature/auth)
    data object AuthInvalidCredentials : TextKey()
    data object AuthEmailNotConfirmed : TextKey()
    data object AuthNoConnection : TextKey()
    data object AuthRateLimitExceeded : TextKey()
    data object AuthUserNotFound : TextKey()
    data object AuthWeakPassword : TextKey()
    data object AuthUserAlreadyExists : TextKey()
    data object AuthAuthenticationFailed : TextKey()
    data object AuthUnexpectedError : TextKey()
}
