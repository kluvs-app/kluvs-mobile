import SwiftUI

/// Every icon the iOS app draws, each backed by the design system's asset of the same name
/// (design-system/docs/icons.md, `assets/icons/ic_<name>.svg` and `assets/brands/brand_<name>.svg`).
/// Mirrors Android's `IconType` (`designsystem/.../components/icons/IconType.kt`).
///
/// Kept 1:1 with real call sites: add a member only when a screen actually needs it, so this enum
/// doubles as a live audit of icon usage. Icons the registry marks "mirror" flip in right-to-left
/// layouts through their asset's language direction, so callers need nothing extra.
public enum IconType {
    // Selected-state pairs: `_outlined` is the unselected glyph.
    case profile, profileOutlined
    case club, clubOutlined
    case book, bookOutlined
    case like, likeOutlined

    // Actions
    case add, edit, close, search, more

    // Navigation
    case back, chevronRight, chevronDown

    // Status
    case check, error, help, offline, lock, visibility, visibilityOff, reading, readingOff

    // Content
    case link, location, schedule
    case email, externalLink, info, signOut

    // Brand marks: carry their own colors, never template-tinted.
    case brandApple, brandDiscord, brandGoogle

    /// The asset-catalog name, identical to the design system's file name.
    var assetName: String {
        switch self {
        case .profile: "ic_profile"
        case .profileOutlined: "ic_profile_outlined"
        case .club: "ic_club"
        case .clubOutlined: "ic_club_outlined"
        case .book: "ic_book"
        case .bookOutlined: "ic_book_outlined"
        case .like: "ic_like"
        case .likeOutlined: "ic_like_outlined"
        case .add: "ic_add"
        case .edit: "ic_edit"
        case .close: "ic_close"
        case .search: "ic_search"
        case .more: "ic_more"
        case .back: "ic_back"
        case .chevronRight: "ic_chevron_right"
        case .chevronDown: "ic_chevron_down"
        case .check: "ic_check"
        case .error: "ic_error"
        case .help: "ic_help"
        case .offline: "ic_offline"
        case .lock: "ic_lock"
        case .visibility: "ic_visibility"
        case .visibilityOff: "ic_visibility_off"
        case .reading: "ic_reading"
        case .readingOff: "ic_reading_off"
        case .link: "ic_link"
        case .location: "ic_location"
        case .schedule: "ic_schedule"
        case .email: "ic_email"
        case .externalLink: "ic_external_link"
        case .info: "ic_info"
        case .signOut: "ic_sign_out"
        case .brandApple: "brand_apple"
        case .brandDiscord: "brand_discord"
        case .brandGoogle: "brand_google"
        }
    }

    /// The raw, unmodified image — no `.resizable()`, no forced rendering mode. Most call sites
    /// should use the `Icon` view instead (resizable + tinted); this exists `public` for the rare
    /// case that needs to control rendering mode itself, e.g. a brand mark that must NOT be
    /// template-tinted the way every other icon is — same reason Android's `SocialButton` calls
    /// `painterResource(...)` directly instead of going through the shared `Icon` composable.
    ///
    /// Resolves from `Bundle.module` (`Resources/Icons.xcassets`, bundled into this package, not
    /// the app) — unlike fonts and colors elsewhere in this package, image assets do NOT resolve
    /// process-wide by default; `Image(name:)` without an explicit bundle only searches the *main*
    /// bundle, so a package-bundled asset is invisible to it unless told where to look.
    public var image: Image {
        Image(assetName, bundle: .module)
    }
}
