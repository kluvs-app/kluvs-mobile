import SwiftUI
import DesignSystem

/// The Board composer's body (design-system/docs/posts.md § 4, mobile) — presented via
/// `.kluvsBottomSheet` at the call site (`DiscussionView`), titled "New Post" or "Edit Post", with
/// Close / Post in its footer. The post's field with its character counter, then the
/// "Contains spoilers" switch. Mirrors Android's `PostComposerSheet`.
struct PostComposerFields: View {
    @Binding var content: String
    @Binding var hasSpoilers: Bool
    let maxLength: Int

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            InputField(
                label: nil,
                value: $content,
                singleLine: false,
                textStyle: KluvsTheme.typography.body.medium,
                maxLength: maxLength,
                lineLimit: 4...12
            )
            SwitchRow(
                label: String(localized: "post_spoilers"),
                checked: $hasSpoilers,
                supportingText: String(localized: "post_spoilers_hint")
            )
        }
    }
}

#Preview {
    StatefulPostComposerFieldsPreview()
}

private struct StatefulPostComposerFieldsPreview: View {
    @State private var content = "The desert chapters are the best part."
    @State private var hasSpoilers = false

    var body: some View {
        PostComposerFields(content: $content, hasSpoilers: $hasSpoilers, maxLength: 2000)
            .padding(24)
            .background(KluvsTheme.colors.bar)
    }
}
