import SwiftUI
import Shared
import DesignSystem

/// "Change Password" as a bottom sheet over the Account page, driven by its
/// `AccountSettingsViewModelWrapper`. Mirrors Android's `PasswordSheet`.
struct PasswordSheetModifier: ViewModifier {
    @Binding var isPresented: Bool
    @ObservedObject var viewModel: AccountSettingsViewModelWrapper

    func body(content: Content) -> some View {
        content
            .kluvsBottomSheet(
                isPresented: $isPresented,
                header: String(localized: "change_password"),
                content: { PasswordForm(viewModel: viewModel) },
                footer: {
                    BottomSheetFooter(
                        actionLabel: String(localized: "update_password"),
                        onAction: { viewModel.onSubmitPassword() },
                        onCancel: { isPresented = false },
                        actionEnabled: !(viewModel.state?.password.isSaving ?? false)
                    )
                }
            )
    }
}

extension View {
    func passwordSheet(isPresented: Binding<Bool>, viewModel: AccountSettingsViewModelWrapper) -> some View {
        modifier(PasswordSheetModifier(isPresented: isPresented, viewModel: viewModel))
    }
}

private struct PasswordForm: View {
    @ObservedObject var viewModel: AccountSettingsViewModelWrapper

    var body: some View {
        let form = viewModel.state?.password
        VStack(alignment: .leading, spacing: 12) {
            PasswordField(
                label: String(localized: "new_password"),
                value: Binding(get: { form?.newPassword ?? "" }, set: { viewModel.onNewPasswordChanged($0) }),
                error: form?.newPasswordError?.resolve(),
                helperText: form?.newPasswordError == nil ? String(localized: "min_eight_characters") : nil,
                submitLabel: .next
            )

            PasswordField(
                label: String(localized: "confirm_new_password"),
                value: Binding(get: { form?.confirmPassword ?? "" }, set: { viewModel.onConfirmPasswordChanged($0) }),
                error: form?.confirmPasswordError?.resolve(),
                submitLabel: .go,
                onSubmit: { viewModel.onSubmitPassword() }
            )

            if let errorMessage = form?.generalError?.toLocalizedMessage() {
                ErrorBanner(message: errorMessage)
            }
        }
    }
}
