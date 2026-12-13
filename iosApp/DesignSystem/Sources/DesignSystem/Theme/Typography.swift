import SwiftUI

// Two-register type system synced from design-system/tokens.json (typography.font-family / .scale / .tier).
// Serif (EB Garamond): wordmark, display text, page/section headings, book titles (italic).
// Sans (IBM Plex Sans): all UI chrome — body, labels, buttons, tabs, helper text.
// No other font families.
extension Font {
    private enum FontName {
        static let garamondRegular = "EBGaramond-Regular"
        static let garamondMedium = "EBGaramond-Medium"
        static let garamondBold = "EBGaramond-Bold"
        static let garamondItalic = "EBGaramond-Italic"
        static let garamondMediumItalic = "EBGaramond-MediumItalic"
        static let plexSansRegular = "IBMPlexSans-Regular"
        static let plexSansMedium = "IBMPlexSans-Medium"
        static let plexSansBold = "IBMPlexSans-Bold"
    }

    // MARK: - Serif register (EB Garamond)
    public static func ebGaramond(size: CGFloat) -> Font { .custom(FontName.garamondRegular, size: size) }
    public static func ebGaramondMedium(size: CGFloat) -> Font { .custom(FontName.garamondMedium, size: size) }
    public static func ebGaramondBold(size: CGFloat) -> Font { .custom(FontName.garamondBold, size: size) }
    /// Reserved for book titles only.
    public static func ebGaramondItalic(size: CGFloat) -> Font { .custom(FontName.garamondItalic, size: size) }
    public static func ebGaramondMediumItalic(size: CGFloat) -> Font { .custom(FontName.garamondMediumItalic, size: size) }

    // MARK: - Sans register (IBM Plex Sans)
    public static func plexSans(size: CGFloat) -> Font { .custom(FontName.plexSansRegular, size: size) }
    public static func plexSansMedium(size: CGFloat) -> Font { .custom(FontName.plexSansMedium, size: size) }
    public static func plexSansBold(size: CGFloat) -> Font { .custom(FontName.plexSansBold, size: size) }
}
