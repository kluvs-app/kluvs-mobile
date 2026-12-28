import SwiftUI

// design-system tokens.json § component.spoiler-cover
private let coverRadius: CGFloat = 8
private let coverIconSize: CGFloat = 20
private let revealedRuleWidth: CGFloat = 2
private let revealedIndent: CGFloat = 12

/// The hidden state of a post flagged as containing spoilers (design-system/docs/posts.md § 2): a
/// solid block in place of the body, with a dashed outline, an eye-off icon, "Contains spoilers"
/// and "Tap to reveal". The whole block is the tap target, and it doesn't change size with the
/// post's length. No blur, no image, no gradient. Mirrors Android's `SpoilerCover`.
public struct SpoilerCover: View {
    let onReveal: () -> Void

    public init(onReveal: @escaping () -> Void) {
        self.onReveal = onReveal
    }

    public var body: some View {
        Button(action: onReveal) {
            HStack(spacing: 12) {
                Icon(type: .visibilityOff, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                    .frame(width: coverIconSize, height: coverIconSize)
                VStack(alignment: .leading, spacing: 2) {
                    Text(String.ds("ds_spoiler_contains"))
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.labelVariant)
                    Text(String.ds("ds_spoiler_tap_to_reveal"))
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .background(KluvsTheme.colors.card)
            .clipShape(RoundedRectangle(cornerRadius: coverRadius))
            .overlay(
                RoundedRectangle(cornerRadius: coverRadius)
                    .strokeBorder(KluvsTheme.colors.divider, style: StrokeStyle(lineWidth: 1, dash: [4, 3]))
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(String.ds("ds_spoiler_cover_description"))
    }
}

/// The revealed state of a spoiler post (design-system/docs/posts.md § 2): the `content` behind a
/// 2pt rule on its left, indented, with an eye icon and "Spoilers" above it and a trailing "Hide".
/// Mirrors Android's `RevealedSpoiler`.
public struct RevealedSpoiler<Content: View>: View {
    let onHide: () -> Void
    let content: Content

    public init(onHide: @escaping () -> Void, @ViewBuilder content: () -> Content) {
        self.onHide = onHide
        self.content = content()
    }

    public var body: some View {
        HStack(alignment: .top, spacing: revealedIndent) {
            Rectangle()
                .fill(KluvsTheme.colors.divider)
                .frame(width: revealedRuleWidth)
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 6) {
                    Icon(type: .visibility, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                        .frame(width: 14, height: 14)
                    Text(String.ds("ds_spoiler_label").uppercased())
                        .kluvsStyle(KluvsTheme.typography.eyebrow)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                    Spacer(minLength: 0)
                    Button(action: onHide) {
                        Text(String.ds("ds_spoiler_hide"))
                            .kluvsStyle(KluvsTheme.typography.label)
                            .foregroundColor(KluvsTheme.colors.labelVariant)
                    }
                    .buttonStyle(.plain)
                }
                content
            }
        }
        .fixedSize(horizontal: false, vertical: true)
    }
}

#Preview {
    StatefulSpoilerPreview()
}

private struct StatefulSpoilerPreview: View {
    @State private var revealed = false

    var body: some View {
        Group {
            if revealed {
                RevealedSpoiler(onHide: { revealed = false }) {
                    Text("Paul drinks the Water of Life.")
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.content)
                }
            } else {
                SpoilerCover(onReveal: { revealed = true })
            }
        }
        .padding(20)
        .background(KluvsTheme.colors.background)
    }
}
