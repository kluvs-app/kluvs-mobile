import Foundation

extension String {
    /// The package's own copy for `key` (`Resources/Localizable.xcstrings`), with its values filled
    /// in and the plural form picked when it has one. See `.claude/rules/strings.md`.
    ///
    /// `@usableFromInline` lets public components use it in default arguments; the app still can't.
    @usableFromInline
    static func ds(_ key: String, _ arguments: CVarArg...) -> String {
        let text = NSLocalizedString(key, bundle: .module, comment: "")
        return arguments.isEmpty ? text : String(format: text, arguments: arguments)
    }
}
