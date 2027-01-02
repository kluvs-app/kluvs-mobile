import SwiftUI

// design-system tokens.json § component.post.clamp-lines
private let clampLines = 6

/// Long text in Body M with its line breaks kept, cut at six lines with "Read more" under it until
/// `isExpanded`. Shorter text shows whole. There is no "Read less" (design-system/docs/posts.md
/// § 1, Long posts). Mirrors Android's `ClampedText`.
///
/// Whether it's clamped is measured by comparing the clamped height with the full one.
public struct ClampedText: View {
    let text: String
    let isExpanded: Bool
    let onExpand: () -> Void

    @State private var clampedHeight: CGFloat = 0
    @State private var fullHeight: CGFloat = 0

    public init(text: String, isExpanded: Bool, onExpand: @escaping () -> Void) {
        self.text = text
        self.isExpanded = isExpanded
        self.onExpand = onExpand
    }

    private var isClamped: Bool { fullHeight > clampedHeight + 1 }

    public var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            bodyText
                .lineLimit(isExpanded ? nil : clampLines)
                .background(GeometryReader { proxy in
                    Color.clear.onAppear { clampedHeight = proxy.size.height }
                        .onChange(of: proxy.size.height) { _, height in clampedHeight = height }
                })
                .background(
                    // The same text at full length, unseen, to tell whether the clamp cut it short
                    bodyText
                        .fixedSize(horizontal: false, vertical: true)
                        .hidden()
                        .background(GeometryReader { proxy in
                            Color.clear.onAppear { fullHeight = proxy.size.height }
                                .onChange(of: proxy.size.height) { _, height in fullHeight = height }
                        }),
                    alignment: .topLeading
                )
            if !isExpanded && isClamped {
                Button(action: onExpand) {
                    Text(String.ds("ds_read_more"))
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.labelVariant)
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var bodyText: some View {
        Text(text)
            .kluvsStyle(KluvsTheme.typography.body.medium)
            .foregroundColor(KluvsTheme.colors.content)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

#Preview {
    StatefulClampedTextPreview()
}

private struct StatefulClampedTextPreview: View {
    @State private var expanded = false

    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            ClampedText(
                text: (1...10).map { "Line \($0) of a long text about Arrakis." }.joined(separator: "\n"),
                isExpanded: expanded,
                onExpand: { expanded = true }
            )
            ClampedText(text: "The desert chapters are the best part.", isExpanded: false, onExpand: {})
        }
        .padding(20)
        .background(KluvsTheme.colors.background)
    }
}
