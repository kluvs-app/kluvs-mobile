import Shared

extension Shared.UiText {
    /// The text to show.
    func resolve() -> String {
        switch self {
        case let raw as Shared.UiText.Raw: return raw.text
        case let res as Shared.UiText.Res: return res.key.resolve()
        default: return ""
        }
    }
}

extension Shared.TextKey {
    /// Unlike Kotlin, Swift can't tell when a key is missing here: `UiTextMappersTests` lists them all.
    func resolve() -> String {
        switch self {
        // Profile and account
        case is Shared.TextKey.ProfileUpdated: return String(localized: "save_success")
        case is Shared.TextKey.PasswordUpdated: return String(localized: "password_updated")

        // Clubs
        case is Shared.TextKey.ClubCreated: return String(localized: "club_created")
        case is Shared.TextKey.ClubNameUpdated: return String(localized: "club_name_updated")
        case is Shared.TextKey.ClubDeleted: return String(localized: "club_deleted")
        case is Shared.TextKey.ClubLeft: return String(localized: "club_left")
        case let key as Shared.TextKey.WelcomeToClub:
            return .localized("welcome_to_club_x", key.clubName)
        case is Shared.TextKey.JoinPolicyUpdated: return String(localized: "join_policy_updated")
        case is Shared.TextKey.InviteLinkRotated: return String(localized: "invite_link_rotated")

        // Members
        case is Shared.TextKey.MemberRoleUpdated: return String(localized: "member_role_updated")
        case is Shared.TextKey.MemberRemoved: return String(localized: "member_removed")
        case is Shared.TextKey.OwnershipTransferred: return String(localized: "ownership_transferred")

        // Sessions
        case is Shared.TextKey.SessionCreated: return String(localized: "session_created")
        case is Shared.TextKey.SessionUpdated: return String(localized: "session_updated")
        case is Shared.TextKey.SessionDeleted: return String(localized: "session_deleted")
        case let key as Shared.TextKey.SessionEnded:
            guard let count = key.creditedCount?.intValue else { return String(localized: "session_ended") }
            return .localized("session_ended_credited_x", count)
        case is Shared.TextKey.ProgressUpdated: return String(localized: "progress_updated")
        case is Shared.TextKey.ReadJoined: return String(localized: "read_joined")
        case is Shared.TextKey.ReadOptedOut: return String(localized: "read_opted_out")

        // Discussions
        case is Shared.TextKey.DiscussionCreated: return String(localized: "discussion_created")
        case is Shared.TextKey.DiscussionUpdated: return String(localized: "discussion_updated")
        case is Shared.TextKey.DiscussionDeleted: return String(localized: "discussion_deleted")

        // Failures of any request
        case is Shared.TextKey.NoConnection: return String(localized: "error_check_connection")
        case is Shared.TextKey.Timeout: return String(localized: "error_timeout")
        case is Shared.TextKey.SessionExpired: return String(localized: "error_session_expired")
        case is Shared.TextKey.NotAllowed: return String(localized: "error_not_allowed")
        case is Shared.TextKey.NotFound: return String(localized: "error_not_found")
        case is Shared.TextKey.InvalidRequest: return String(localized: "error_invalid_request")
        case is Shared.TextKey.AlreadyExists: return String(localized: "error_already_exists")
        case is Shared.TextKey.ServerError: return String(localized: "error_server")
        case is Shared.TextKey.UnknownError: return String(localized: "error_unknown")
        case is Shared.TextKey.MultipleErrors: return String(localized: "error_multiple")

        // Club failures
        case is Shared.TextKey.CannotChangeOwnRole: return String(localized: "error_change_own_role")
        case is Shared.TextKey.CannotAssignOwner: return String(localized: "error_assign_owner")
        case is Shared.TextKey.AlreadyOwner: return String(localized: "error_already_owner")
        case is Shared.TextKey.CannotRemoveSelf: return String(localized: "error_remove_self")
        case is Shared.TextKey.InvalidPost: return String(localized: "error_invalid_post")
        case is Shared.TextKey.InviteRotationFailed: return String(localized: "error_invite_rotation_failed")

        // Account failures
        case is Shared.TextKey.NameBlank: return String(localized: "error_name_blank")
        case is Shared.TextKey.HandleBlank: return String(localized: "error_handle_blank")
        case is Shared.TextKey.HandleInvalid: return String(localized: "error_handle_invalid")
        case is Shared.TextKey.LastSignInMethod: return String(localized: "error_last_sign_in_method")
        case is Shared.TextKey.HandleInvalidCharacters: return String(localized: "error_handle_characters")
        case is Shared.TextKey.AppleLinkFailed: return String(localized: "error_apple_link_failed")
        case is Shared.TextKey.ImageReadFailed: return String(localized: "error_image_read_failed")

        // Joining a club
        case is Shared.TextKey.InvalidInviteCode: return String(localized: "error_invalid_invite_code")
        case let key as Shared.TextKey.AlreadyInClub:
            return .localized("error_already_in_club_x", key.clubName)

        // Form validation
        case is Shared.TextKey.EmailRequired: return String(localized: "error_email_required")
        case is Shared.TextKey.EmailInvalid: return String(localized: "error_email_invalid")
        case is Shared.TextKey.PasswordRequired: return String(localized: "error_password_required")
        case let key as Shared.TextKey.PasswordTooShort:
            return .localized("error_password_too_short_x", Int(key.minLength))
        case is Shared.TextKey.PasswordsDoNotMatch: return String(localized: "error_passwords_do_not_match")

        // Auth failures
        case is Shared.TextKey.AuthInvalidCredentials: return String(localized: "error_invalid_credentials")
        case is Shared.TextKey.AuthEmailNotConfirmed: return String(localized: "error_email_not_confirmed")
        case is Shared.TextKey.AuthNoConnection: return String(localized: "error_no_connection")
        case is Shared.TextKey.AuthRateLimitExceeded: return String(localized: "error_rate_limit_exceeded")
        case is Shared.TextKey.AuthUserNotFound: return String(localized: "error_user_not_found")
        case is Shared.TextKey.AuthWeakPassword: return String(localized: "error_weak_password")
        case is Shared.TextKey.AuthUserAlreadyExists: return String(localized: "error_user_already_exists")
        case is Shared.TextKey.AuthAuthenticationFailed: return String(localized: "error_authentication_failed")
        case is Shared.TextKey.AuthUnexpectedError: return String(localized: "error_unexpected")

        default: return ""
        }
    }
}
