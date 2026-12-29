package com.ivangarzab.kluvs.ui.components

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText

/** The text to show, for a Composable. */
@Composable
internal fun UiText.resolve(): String = resolve(LocalResources.current)

/** The text to show, for code outside composition (an effect or a callback). */
internal fun UiText.resolve(resources: Resources): String = when (this) {
    is UiText.Raw -> text
    is UiText.Res -> key.resolve(resources)
}

private fun TextKey.resolve(resources: Resources): String = when (this) {
    // Profile and account
    TextKey.ProfileUpdated -> resources.getString(R.string.save_success)
    TextKey.PasswordUpdated -> resources.getString(R.string.password_updated)

    // Clubs
    TextKey.ClubCreated -> resources.getString(R.string.club_created)
    TextKey.ClubNameUpdated -> resources.getString(R.string.club_name_updated)
    TextKey.ClubDeleted -> resources.getString(R.string.club_deleted)
    TextKey.ClubLeft -> resources.getString(R.string.club_left)
    is TextKey.WelcomeToClub -> resources.getString(R.string.welcome_to_club_x, clubName)
    TextKey.JoinPolicyUpdated -> resources.getString(R.string.join_policy_updated)
    TextKey.InviteLinkRotated -> resources.getString(R.string.invite_link_rotated)

    // Members
    TextKey.MemberRoleUpdated -> resources.getString(R.string.member_role_updated)
    TextKey.MemberRemoved -> resources.getString(R.string.member_removed)
    TextKey.OwnershipTransferred -> resources.getString(R.string.ownership_transferred)

    // Sessions
    TextKey.SessionCreated -> resources.getString(R.string.session_created)
    TextKey.SessionUpdated -> resources.getString(R.string.session_updated)
    TextKey.SessionDeleted -> resources.getString(R.string.session_deleted)
    is TextKey.SessionEnded -> creditedCount
        ?.let { resources.getQuantityString(R.plurals.session_ended_credited_x, it, it) }
        ?: resources.getString(R.string.session_ended)
    TextKey.ProgressUpdated -> resources.getString(R.string.progress_updated)
    TextKey.ReadJoined -> resources.getString(R.string.read_joined)
    TextKey.ReadOptedOut -> resources.getString(R.string.read_opted_out)

    // Discussions
    TextKey.DiscussionCreated -> resources.getString(R.string.discussion_created)
    TextKey.DiscussionUpdated -> resources.getString(R.string.discussion_updated)
    TextKey.DiscussionDeleted -> resources.getString(R.string.discussion_deleted)

    // Failures of any request
    TextKey.NoConnection -> resources.getString(R.string.error_check_connection)
    TextKey.Timeout -> resources.getString(R.string.error_timeout)
    TextKey.SessionExpired -> resources.getString(R.string.error_session_expired)
    TextKey.NotAllowed -> resources.getString(R.string.error_not_allowed)
    TextKey.NotFound -> resources.getString(R.string.error_not_found)
    TextKey.InvalidRequest -> resources.getString(R.string.error_invalid_request)
    TextKey.AlreadyExists -> resources.getString(R.string.error_already_exists)
    TextKey.ServerError -> resources.getString(R.string.error_server)
    TextKey.UnknownError -> resources.getString(R.string.error_unknown)
    TextKey.MultipleErrors -> resources.getString(R.string.error_multiple)

    // Club failures
    TextKey.CannotChangeOwnRole -> resources.getString(R.string.error_change_own_role)
    TextKey.CannotAssignOwner -> resources.getString(R.string.error_assign_owner)
    TextKey.AlreadyOwner -> resources.getString(R.string.error_already_owner)
    TextKey.CannotRemoveSelf -> resources.getString(R.string.error_remove_self)
    TextKey.InvalidPost -> resources.getString(R.string.error_invalid_post)
    TextKey.InviteRotationFailed -> resources.getString(R.string.error_invite_rotation_failed)

    // Account failures
    TextKey.NameBlank -> resources.getString(R.string.error_name_blank)
    TextKey.HandleBlank -> resources.getString(R.string.error_handle_blank)
    TextKey.HandleInvalid -> resources.getString(R.string.error_handle_invalid)
    TextKey.LastSignInMethod -> resources.getString(R.string.error_last_sign_in_method)
    TextKey.HandleInvalidCharacters -> resources.getString(R.string.error_handle_characters)
    TextKey.AppleLinkFailed -> resources.getString(R.string.error_apple_link_failed)
    TextKey.ImageReadFailed -> resources.getString(R.string.error_image_read_failed)

    // Joining a club
    TextKey.InvalidInviteCode -> resources.getString(R.string.error_invalid_invite_code)
    is TextKey.AlreadyInClub -> resources.getString(R.string.error_already_in_club_x, clubName)

    // Form validation
    TextKey.EmailRequired -> resources.getString(R.string.error_email_required)
    TextKey.EmailInvalid -> resources.getString(R.string.error_email_invalid)
    TextKey.PasswordRequired -> resources.getString(R.string.error_password_required)
    is TextKey.PasswordTooShort -> resources.getQuantityString(R.plurals.error_password_too_short_x, minLength, minLength)
    TextKey.PasswordsDoNotMatch -> resources.getString(R.string.error_passwords_do_not_match)

    // Auth failures
    TextKey.AuthInvalidCredentials -> resources.getString(R.string.error_invalid_credentials)
    TextKey.AuthEmailNotConfirmed -> resources.getString(R.string.error_email_not_confirmed)
    TextKey.AuthNoConnection -> resources.getString(R.string.error_no_connection)
    TextKey.AuthRateLimitExceeded -> resources.getString(R.string.error_rate_limit_exceeded)
    TextKey.AuthUserNotFound -> resources.getString(R.string.error_user_not_found)
    TextKey.AuthWeakPassword -> resources.getString(R.string.error_weak_password)
    TextKey.AuthUserAlreadyExists -> resources.getString(R.string.error_user_already_exists)
    TextKey.AuthAuthenticationFailed -> resources.getString(R.string.error_authentication_failed)
    TextKey.AuthUnexpectedError -> resources.getString(R.string.error_unexpected)
}
