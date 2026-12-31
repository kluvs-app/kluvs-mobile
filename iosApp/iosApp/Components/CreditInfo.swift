import SwiftUI
import DesignSystem

/// Small info icon that opens a popover with a third-party credit, for sources that must be
/// credited where their data shows without a line of text on the page. Mirrors Android's
/// `CreditInfo`.
struct CreditInfo: View {
    /// Markdown, so its links are tappable.
    let credit: String
    let contentDescription: String

    @State private var isOpen = false

    private var text: AttributedString {
        (try? AttributedString(markdown: credit)) ?? AttributedString(credit)
    }

    var body: some View {
        Button(action: { isOpen = true }) {
            Icon(type: .info, contentDescription: contentDescription, tint: KluvsTheme.colors.contentMuted)
                .frame(width: 16, height: 16)
                .frame(width: 28, height: 28)
                // Small enough to sit in a line of chips or text, with a full-size touch target
                .contentShape(Rectangle().inset(by: -8))
        }
        .buttonStyle(.plain)
        .popover(isPresented: $isOpen) {
            Text(text)
                .kluvsStyle(KluvsTheme.typography.finePrint)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .tint(KluvsTheme.colors.accent)
                .frame(maxWidth: 240, alignment: .leading)
                .fixedSize(horizontal: false, vertical: true)
                .padding(12)
                .presentationBackground(KluvsTheme.colors.cardAlt)
                .presentationCompactAdaptation(.popover)
        }
    }
}

#Preview {
    CreditInfo(
        credit: .localized("book_credit_hardcover_x", "https://hardcover.app/books/the-hobbit"),
        contentDescription: "Book data source"
    )
    .padding(80)
}
