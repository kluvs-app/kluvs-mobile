import SwiftUI
import SafariServices
import Shared
import DesignSystem

/// System sits in the middle, between the two fixed choices.
private let themeOptions: [Shared.ThemePreference] = [.dark, .system, .light]

struct SettingsView: View {
    let userId: String
    @StateObject private var viewModel = SettingsViewModelWrapper()
    @Environment(\.scenePhase) private var scenePhase
    @State private var safariUrl: URL? = nil

    private var appVersion: String {
        Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""
    }

    var body: some View {
        VStack(spacing: 0) {
            TopAppBar(header: String(localized: "settings_title"), onNavigateBack: { viewModel.onBackClicked() })

            if let state = viewModel.state, !(state.profile == nil && state.isLoading) {
                ScrollView {
                    content(state)
                        .padding(.horizontal, 20)
                        .padding(.vertical, 8)
                }
            } else {
                LoadingView()
            }
        }
        .background(KluvsTheme.colors.background)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear {
            viewModel.loadProfile(userId: userId)
            // Back from the Notifications or Account page
            viewModel.refreshSummaries()
        }
        // Back from the system settings
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { viewModel.refreshSummaries() }
        }
        .screenEffects(viewModel.screenEffectSource)
        // Full screen, not a sheet: Safari's own Done button closes it
        .fullScreenCover(item: $safariUrl) { url in
            SafariView(url: url).ignoresSafeArea()
        }
        .editProfileSheet(
            isPresented: Binding(
                get: { viewModel.activeModal == SettingsSheet.EditProfile.shared },
                set: { if !$0 { viewModel.onDismissModal() } }
            ),
            viewModel: viewModel
        )
        .kluvsBottomSheet(
            isPresented: Binding(
                get: { viewModel.activeModal == SettingsSheet.Credits.shared },
                set: { if !$0 { viewModel.onDismissModal() } }
            ),
            header: String(localized: "credits_title"),
            content: { CreditsSheetContent() }
        )
        .kluvsConfirmationDialog(
            isPresented: Binding(get: { viewModel.activeModal == SettingsDialog.SignOut.shared }, set: { _ in }),
            title: String(localized: "logout_confirmation_title"),
            message: String(localized: "logout_confirmation_message"),
            confirmLabel: String(localized: "sign_out"),
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onSignOutConfirmed() }
        )
    }

    @ViewBuilder
    private func content(_ state: Shared.SettingsState) -> some View {
        VStack(spacing: 24) {
            if let profile = state.profile {
                SettingsGroup {
                    SettingsRow(
                        label: profile.name,
                        caption: "@\(profile.handle)",
                        trailing: .value(String(localized: "settings_edit")),
                        action: { viewModel.onOpenModal(SettingsSheet.EditProfile.shared) }
                    ) {
                        MemberAvatar(
                            avatarUrl: profile.avatarUrl,
                            size: 40,
                            name: profile.name,
                            isLoading: state.isUploadingAvatar
                        )
                    }
                }
            }

            SettingsGroup(heading: String(localized: "notifications_title")) {
                SettingsRow(
                    label: String(localized: "settings_push_notifications"),
                    trailing: state.notificationSummary.map { .value($0.label) } ?? .chevron,
                    action: { viewModel.onNotificationsClicked() }
                )
            }

            SettingsGroup(heading: String(localized: "settings_appearance")) {
                SettingsControlRow(label: String(localized: "settings_theme")) {
                    ToggleControl(
                        options: themeOptions,
                        selected: state.theme,
                        onSelect: { viewModel.onThemeSelected($0) },
                        label: { $0.label }
                    )
                    .fixedSize()
                }
            }

            SettingsGroup(heading: String(localized: "account_title")) {
                SettingsRow(
                    label: state.accountEmail ?? "",
                    caption: state.signInMethods.isEmpty ? nil : state.signInMethods.joinedLabels,
                    trailing: .chevron,
                    action: { viewModel.onAccountClicked() }
                )
            }

            SettingsGroup(heading: String(localized: "about_title")) {
                SettingsRow(label: String(localized: "help_faq"), trailing: .externalLink) {
                    safariUrl = SettingsLinks.faq
                }
                SettingsRow(label: String(localized: "credits_title"), trailing: .chevron) {
                    viewModel.onOpenModal(SettingsSheet.Credits.shared)
                }
            }

            SettingsGroup(heading: String(localized: "legal_title")) {
                SettingsRow(label: String(localized: "privacy_policy"), trailing: .externalLink) {
                    safariUrl = SettingsLinks.privacyPolicy
                }
                SettingsRow(label: String(localized: "terms_of_use"), trailing: .externalLink) {
                    safariUrl = SettingsLinks.termsOfUse
                }
                SettingsRow(
                    label: String(localized: "data_deletion"),
                    caption: String(localized: "settings_data_deletion_caption"),
                    trailing: .externalLink
                ) {
                    safariUrl = SettingsLinks.dataDeletion
                }
            }

            VStack(spacing: 16) {
                OutlinedButton(
                    text: String(localized: "sign_out"),
                    action: { viewModel.onOpenModal(SettingsDialog.SignOut.shared) },
                    icon: .signOut,
                    fillWidth: true
                )
                Text(String(format: NSLocalizedString("version_x", comment: ""), appVersion))
                    .kluvsStyle(KluvsTheme.typography.mono)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
            .padding(.top, 8) // spacing.8 above Sign Out, with the 24 group gap
            .padding(.bottom, 16)
        }
    }
}

// MARK: - Safari View

/// A link in Safari over the app, its bars in the app's colors.
struct SafariView: UIViewControllerRepresentable {
    let url: URL

    func makeUIViewController(context: Context) -> SFSafariViewController {
        let config = SFSafariViewController.Configuration()
        config.entersReaderIfAvailable = false
        let vc = SFSafariViewController(url: url, configuration: config)
        vc.preferredBarTintColor = UIColor(KluvsTheme.colors.background)
        vc.preferredControlTintColor = UIColor(KluvsTheme.colors.accent)
        return vc
    }

    func updateUIViewController(_ uiViewController: SFSafariViewController, context: Context) {}
}

extension URL: @retroactive Identifiable {
    public var id: String { absoluteString }
}

// MARK: - Credits Sheet

/// Third-party attribution for book and author data. Uses `Text(LocalizedStringKey)` (not
/// `String(localized:)`) so the Markdown links in the strings render as tappable — the source
/// and license links are a licensing requirement, not decoration.
private struct CreditsSheetContent: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("credits_book_data")
            Text("credits_author_data")
        }
        .kluvsStyle(KluvsTheme.typography.body.medium)
        .foregroundColor(KluvsTheme.colors.content)
        .tint(KluvsTheme.colors.accent)
    }
}

#Preview {
    NavigationStack {
        SettingsView(userId: "1")
    }
    .environmentObject(RootSnackbars())
}
