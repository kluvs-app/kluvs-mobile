import Foundation

extension String {
    /// The copy for `key` (`Localizable.xcstrings`) with its values filled in, and the plural form
    /// picked when it has one. Copy without values uses `String(localized:)`.
    static func localized(_ key: String, _ arguments: CVarArg...) -> String {
        String(format: NSLocalizedString(key, comment: ""), arguments: arguments)
    }
}
