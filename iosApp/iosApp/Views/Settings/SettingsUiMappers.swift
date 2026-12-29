import SwiftUI
import Shared
import DesignSystem

enum SettingsLinks {
    // FAQ question ids are stable anchors (e.g. "#club-session-discussion"), so a contextual
    // link can append one to this constant.
    static let faq = URL(string: "https://kluvs.com/faq")!
    static let privacyPolicy = URL(string: "https://kluvs.com/privacy")!
    static let termsOfUse = URL(string: "https://kluvs.com/terms")!
    static let dataDeletion = URL(string: "https://kluvs.com/delete-account")!
}

extension Shared.ThemePreference {
    var label: String {
        switch self {
        case .dark: String(localized: "settings_theme_dark")
        case .light: String(localized: "settings_theme_light")
        default: String(localized: "settings_theme_system")
        }
    }
}

extension Shared.NotificationSummary {
    var label: String {
        switch self {
        case is Shared.NotificationSummary.AllOn: return String(localized: "settings_summary_all_on")
        case let some as Shared.NotificationSummary.SomeOn:
            return .localized("settings_summary_some_on", Int(some.count))
        case is Shared.NotificationSummary.BlockedBySystem: return String(localized: "settings_summary_blocked")
        default: return String(localized: "settings_summary_off")
        }
    }
}

extension Shared.AuthProvider {
    var label: String {
        switch self {
        case .email: String(localized: "account_method_email")
        case .google: String(localized: "account_method_google")
        case .discord: String(localized: "account_method_discord")
        default: String(localized: "account_method_apple")
        }
    }

    var icon: IconType {
        switch self {
        case .email: .email
        case .google: .brandGoogle
        case .discord: .brandDiscord
        default: .brandApple
        }
    }

    /// The mark's tint: muted for the Email glyph, brand colors for Discord and Apple, none for
    /// Google's multicolour logo
    var iconTint: Color? {
        switch self {
        case .email: KluvsTheme.colors.contentMuted
        case .discord: .discordBlue
        case .apple: KluvsTheme.colors.content
        default: nil
        }
    }
}

/// Email first (only when the member has a password), then Apple above the other social
/// providers, and Discord last. Apple links natively, the others through the browser.
let iosSignInMethodOrder: [Shared.AuthProvider] = [.email, .apple, .google, .discord]

extension Array where Element == Shared.AuthProvider {
    /// "Apple, Email and Google", in iOS's order
    var joinedLabels: String {
        let labels = sorted { (iosSignInMethodOrder.firstIndex(of: $0) ?? 0) < (iosSignInMethodOrder.firstIndex(of: $1) ?? 0) }
            .map(\.label)
        guard labels.count > 1, let last = labels.last else { return labels.first ?? "" }
        return .localized("settings_and", labels.dropLast().joined(separator: ", "), last)
    }
}

extension Shared.NotificationToggle {
    var label: String {
        switch self {
        case .reminders: String(localized: "notifications_reminders")
        case .theNewDiscussions: String(localized: "notifications_new_discussions")
        case .theNewPosts: String(localized: "notifications_new_posts")
        case .theNewBook: String(localized: "notifications_new_book")
        default: String(localized: "notifications_new_members")
        }
    }

    var caption: String {
        switch self {
        case .reminders: String(localized: "notifications_reminders_caption")
        case .theNewDiscussions: String(localized: "notifications_new_discussions_caption")
        case .theNewPosts: String(localized: "notifications_new_posts_caption")
        case .theNewBook: String(localized: "notifications_new_book_caption")
        default: String(localized: "notifications_new_members_caption")
        }
    }
}
