import SwiftUI
import Shared
import DesignSystem

/// Bottom sheet content for joining a club by invite code — the DS "fielded flow" home for
/// what used to be a full-screen push (`JoinView`, still kept registered for the not-yet-built
/// deep-link case; see its own doc comment). Stateless: the Clubs list's ViewModel owns the form,
/// shared with the full Join screen as `JoinFormState`. Mirrors Android's `JoinFormFields`.
struct JoinFields: View {
    let form: Shared.JoinFormState
    let onTokenChanged: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            InputField(
                label: "Invite code",
                value: Binding(
                    get: { form.tokenInput },
                    set: { onTokenChanged($0) }
                )
            )

            if form.isLoadingPreview {
                LoadingSpinner()
            }

            if let previewError = form.previewError {
                Text(previewError)
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.danger)
            }

            if let preview = form.preview {
                Text(preview.name)
                    .kluvsStyle(KluvsTheme.typography.headline.small)
                    .foregroundColor(KluvsTheme.colors.content)
            }

            if let joinError = form.joinError {
                Text(joinError)
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.danger)
            }
        }
    }
}

#Preview {
    @Previewable @State var form = Shared.JoinFormState.empty
    JoinFields(form: form, onTokenChanged: { form = form.withTokenInput(input: $0) })
        .padding()
        .background(KluvsTheme.colors.bar)
}
