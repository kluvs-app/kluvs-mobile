import SwiftUI

/// Both states of a labelled pill (`label`, or a leading check and `activeLabel`), laid out in the
/// same place. The inactive one is invisible but still measured, so the pill never changes width
/// when it switches (design-system/docs/buttons.md § Pills). Mirrors Android's `PillLabels`.
struct PillLabels: View {
    let active: Bool
    let label: String
    let activeLabel: String
    let tint: Color

    var body: some View {
        ZStack {
            pillText(label)
                .padding(.horizontal, 16)
                .opacity(active ? 0 : 1)
            HStack(spacing: 6) {
                Icon(type: .check, contentDescription: nil, tint: tint)
                    .frame(width: 16, height: 16)
                pillText(activeLabel)
            }
            .padding(.leading, 12)
            .padding(.trailing, 16)
            .opacity(active ? 1 : 0)
        }
        .foregroundColor(tint)
    }

    /// component.button.pill.font-*: 12, medium, +0.04em
    private func pillText(_ text: String) -> Text {
        Text(text).font(KluvsTheme.typography.finePrint.font.weight(.medium)).tracking(0.48)
    }
}
