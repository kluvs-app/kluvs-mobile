import Shared

extension Shared.Role {
    var label: String {
        switch self {
        case .owner: String(localized: "role_owner")
        case .admin: String(localized: "role_admin")
        default: String(localized: "role_member")
        }
    }

    /// What the role can do, for the roles a member can be changed to.
    var roleDescription: String {
        String(localized: self == .admin ? "role_admin_description" : "role_member_description")
    }
}
