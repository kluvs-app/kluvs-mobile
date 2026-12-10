import SwiftUI
import Shared
import DesignSystem

struct AccountSettingsView: View {
    let userId: String
    @StateObject private var viewModel = AccountSettingsViewModelWrapper()
    @ObservedObject private var oauthHandler = OAuthCallbackHandler.shared

    var body: some View {
        VStack(spacing: 0) {
            TopAppBar(header: String(localized: "account_title"), onNavigateBack: { viewModel.onBackClicked() })

            if let state = viewModel.state, !(state.isLoading && state.identities.isEmpty) {
                ScrollView {
                    content(state)
                        .padding(.horizontal, 20)
                        .padding(.vertical, 8)
                }
                // Anchored to the bottom, apart from everything else
                TextButton(
                    text: String(localized: "delete_account"),
                    action: { viewModel.onOpenModal(AccountSettingsDialog.DeleteAccount.shared) },
                    destructive: true
                )
                .padding(.vertical, 16)
            } else {
                LoadingView()
            }
        }
        .background(KluvsTheme.colors.background)
        .overlay {
            // Deletion is irreversible once sent: cover the whole screen, back button included,
            // so the user can't leave mid-request. Matches Android.
            if viewModel.state?.isDeletingAccount == true {
                LoadingView().background(KluvsTheme.colors.background)
            }
        }
        .navigationBarBackButtonHidden(viewModel.state?.isDeletingAccount == true)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear { viewModel.load(userId: userId) }
        // Back from the browser after linking Google or Discord
        .onChange(of: oauthHandler.callbackUrl) { _, newUrl in
            if let url = newUrl {
                viewModel.onOAuthCallback(url)
                oauthHandler.clearCallback()
            }
        }
        .screenEffects(viewModel.screenEffectSource)
        .passwordSheet(
            isPresented: Binding(
                get: { viewModel.activeModal == AccountSettingsSheet.Password.shared },
                set: { if !$0 { viewModel.onDismissModal() } }
            ),
            viewModel: viewModel
        )
        .kluvsConfirmationDialog(
            isPresented: Binding(get: { viewModel.activeModal is AccountSettingsDialog.Unlink }, set: { _ in }),
            title: String(format: NSLocalizedString("account_unlink_title", comment: ""), unlinkProvider?.label ?? ""),
            message: unlinkMessage,
            confirmLabel: String(localized: "account_unlink"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { if let provider = unlinkProvider { viewModel.onUnlinkConfirmed(provider) } }
        )
        .kluvsConfirmationDialog(
            isPresented: Binding(get: { viewModel.activeModal == AccountSettingsDialog.DeleteAccount.shared }, set: { _ in }),
            title: String(localized: "delete_account"),
            message: String(localized: "delete_account_confirmation_message"),
            confirmLabel: String(localized: "delete_account"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onDeleteAccountConfirmed() }
        )
    }

    private var unlinkProvider: Shared.AuthProvider? {
        (viewModel.activeModal as? AccountSettingsDialog.Unlink)?.provider
    }

    private var unlinkMessage: String {
        guard let provider = unlinkProvider else { return "" }
        if provider == .discord { return String(localized: "account_unlink_message_discord") }
        return String(format: NSLocalizedString("account_unlink_message", comment: ""), provider.label)
    }

    @ViewBuilder
    private func content(_ state: Shared.AccountSettingsState) -> some View {
        VStack(spacing: 24) {
            SettingsGroup(
                heading: String(localized: "account_sign_in_methods"),
                note: String(localized: "account_sign_in_methods_note")
            ) {
                // Email shows only once the account has it: there's no adding a password yet
                ForEach(iosSignInMethodOrder.filter { $0 != .email || state.hasPassword }, id: \.self) { provider in
                    SignInMethodRow(
                        provider: provider,
                        state: state,
                        onLink: { viewModel.onLinkClicked(provider) },
                        onUnlink: { viewModel.onOpenModal(AccountSettingsDialog.Unlink(provider: provider)) }
                    )
                }
            }

            if state.hasPassword {
                SettingsGroup {
                    SettingsRow(label: String(localized: "change_password")) {
                        viewModel.onOpenModal(AccountSettingsSheet.Password.shared)
                    }
                }
            }
        }
    }
}

private struct SignInMethodRow: View {
    let provider: Shared.AuthProvider
    let state: Shared.AccountSettingsState
    let onLink: () -> Void
    let onUnlink: () -> Void

    var body: some View {
        let identity = state.identity(provider: provider)
        SettingsControlRow(label: provider.label, caption: caption(identity), leading: {
            SettingsLeadingIcon(type: provider.icon, tint: provider.iconTint)
        }) {
            if state.busyProvider == provider {
                ProgressView().tint(KluvsTheme.colors.contentMuted)
            } else if identity == nil {
                OutlinedButton(text: String(localized: "account_link"), action: onLink, enabled: state.busyProvider == nil)
            } else if let identity, state.canUnlink(identity: identity) {
                TextButton(text: String(localized: "account_unlink"), action: onUnlink)
            }
        }
    }

    private func caption(_ identity: Shared.LinkedIdentity?) -> String? {
        if let identity {
            return identity.detail ?? (provider == .email ? state.email : nil)
        }
        if provider == .discord { return String(localized: "account_discord_not_linked") }
        return String(localized: "account_not_linked")
    }
}

#Preview {
    NavigationStack {
        AccountSettingsView(userId: "1")
    }
    .environmentObject(RootSnackbars())
}
