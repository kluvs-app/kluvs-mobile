//
//  TextDividerView.swift
//  iosApp
//
//  "OR" divider with horizontal lines
//
import SwiftUI
import DesignSystem

struct TextDividerView: View {
    let text: String

    var body: some View {
        HStack(spacing: 16) {
            Rectangle()
                .fill(KluvsTheme.colors.divider)
                .frame(height: 1)

            Text(text.uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .fixedSize(horizontal: true, vertical: false)
                .lineLimit(1)

            Rectangle()
                .fill(KluvsTheme.colors.divider)
                .frame(height: 1)
        }
    }
}

#Preview {
    TextDividerView(text: "OR")
        .padding()
}
