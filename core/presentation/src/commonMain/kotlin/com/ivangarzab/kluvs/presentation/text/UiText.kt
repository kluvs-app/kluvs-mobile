package com.ivangarzab.kluvs.presentation.text

/**
 * Text that shared code picks and a platform shows. Shared code names the message; each platform
 * turns it into a String with its own `resolve()`. Only for messages a ViewModel chooses: a
 * screen's own copy is looked up in the screen (see .claude/rules/strings.md).
 */
sealed class UiText {
    /** Text shown as is: it comes from outside the app's strings, or is an error's display message. */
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
