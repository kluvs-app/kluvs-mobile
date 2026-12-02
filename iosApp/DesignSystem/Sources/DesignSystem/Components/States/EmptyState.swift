import SwiftUI

// design-system tokens.json § component.illustration.gap and § component.empty-state.body
// (max-width on mobile)
private let illustrationGap: CGFloat = 8
private let bodyMaxWidth: CGFloat = 240

/// The reusable "nothing here" / "couldn't load this" state — design-system/docs/states.md
/// § Empty State and docs/illustrations.md. The `illustration` sits on top, with heading, body
/// and the optional `action` centered below it. Leave `illustration` nil for the text-only
/// variant (search no-results). Omit `action` for states with no real next step rather than
/// filling it with a button that goes nowhere useful.
///
/// Sizing is the caller's job: give it the space to fill. The content scrolls when that space
/// is too short for it (landscape, or a tab with content above), so the action stays reachable.
/// `inline` is a state inside one section, with other content above it (e.g. an empty Board): the
/// illustration uses its inline size, and the state takes only the height it needs, so it can sit
/// in a scrolling list. Mirrors Android's `EmptyState` composable.
public struct EmptyState<Action: View>: View {
    private let heading: String
    private let bodyText: String
    private let illustration: IllustrationType?
    private let inline: Bool
    private let action: Action

    public init(
        heading: String,
        body: String,
        illustration: IllustrationType? = nil,
        inline: Bool = false,
        @ViewBuilder action: () -> Action = { EmptyView() }
    ) {
        self.heading = heading
        self.bodyText = body
        self.illustration = illustration
        self.inline = inline
        self.action = action()
    }

    public var body: some View {
        if inline {
            stateContent
                .frame(maxWidth: .infinity)
        } else {
            GeometryReader { geometry in
                ScrollView {
                    stateContent
                        .frame(width: geometry.size.width)
                        .frame(minHeight: geometry.size.height)
                }
                .scrollBounceBehavior(.basedOnSize)
            }
        }
    }

    private var stateContent: some View {
        VStack(spacing: 0) {
            if let illustration {
                Illustration(type: illustration, inline: inline)
                    .padding(.bottom, illustrationGap)
            }
            VStack(spacing: 10) {
                Text(heading)
                    .kluvsStyle(KluvsTheme.typography.title.large, feature: true)
                    .foregroundColor(KluvsTheme.colors.labelVariant)
                    .multilineTextAlignment(.center)
                Text(bodyText)
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: bodyMaxWidth)
                action
                    .padding(.top, 6)
            }
        }
        .padding(.horizontal, 40)
        .padding(.vertical, 24)
    }
}

#Preview("EmptyState — no action") {
    EmptyState(
        heading: "Nothing shelved yet.",
        body: "Search for a book and add it to Want to Read, Read, or Not Finished.",
        illustration: .emptyShelf
    )
    .background(KluvsTheme.colors.background)
}

#Preview("EmptyState — with action") {
    EmptyState(
        heading: "No clubs yet.",
        body: "Join a club or start your own to get things going.",
        illustration: .emptyClubs
    ) {
        OutlinedButton(text: "Join with a code", action: {})
    }
    .background(KluvsTheme.colors.background)
}

#Preview("EmptyState — text only") {
    EmptyState(
        heading: "No matches.",
        body: "We couldn't find any books for \"hobbbit\"."
    )
    .background(KluvsTheme.colors.background)
}
