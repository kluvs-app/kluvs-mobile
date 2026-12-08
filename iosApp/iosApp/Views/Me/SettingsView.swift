import SwiftUI
import SafariServices
import PhotosUI
import Shared
import DesignSystem

struct SettingsView: View {
    let userId: String
    @StateObject private var viewModel = SettingsViewModelWrapper()
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        VStack(spacing: 0) {
            // DS `TopAppBar`, matching Android's `SettingsScreen` — not `.navigationTitle`/
            // `.toolbar`, which don't share Kluvs's branded chrome (eyebrow style, back icon).
            TopAppBar(header: String(localized: "settings_title"), onNavigateBack: { viewModel.onBackClicked() })

            ScrollView {
                VStack(spacing: 0) {
                    EditProfileSection(
                        avatarUrl: viewModel.profile?.avatarUrl,
                        isUploadingAvatar: viewModel.isUploadingAvatar,
                        onAvatarPicked: { imageData in
                            viewModel.uploadAvatar(imageData: imageData)
                        },
                        onAvatarPickFailed: { reason in
                            viewModel.onAvatarPickFailed(reason: reason)
                        },
                        editedName: Binding(
                            get: { viewModel.editedName },
                            set: { viewModel.onNameChanged($0) }
                        ),
                        editedHandle: Binding(
                            get: { viewModel.editedHandle },
                            set: { viewModel.onHandleChanged($0) }
                        ),
                        hasChanges: viewModel.hasChanges,
                        isSaving: viewModel.isSaving,
                        saveError: viewModel.saveError,
                        handleError: viewModel.handleError,
                        onSaveProfile: { viewModel.onSaveProfile() }
                    )

                    NotificationsSection(
                        preferences: viewModel.notificationPreferences,
                        isLoading: viewModel.isLoadingNotificationPreferences,
                        error: viewModel.notificationPreferencesError,
                        isPermissionDenied: viewModel.isNotificationPermissionDenied,
                        onToggleChanged: { toggle, enabled in
                            viewModel.onNotificationToggleChanged(toggle, enabled: enabled)
                        },
                        onOpenSystemSettings: { viewModel.onOpenNotificationSettings() }
                    )

                    AccountSection(
                        onChangePasswordClick: { viewModel.onOpenModal(SettingsSheet.ChangePassword.shared) },
                        onDeleteAccountClick: { viewModel.onOpenModal(SettingsDialog.DeleteAccount.shared) }
                    )

                    LegalSection()

                    AboutSection(onCreditsClick: { viewModel.onOpenModal(SettingsSheet.Credits.shared) })
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
            }
        }
        .background(KluvsTheme.colors.background)
        .overlay {
            // Deletion is irreversible once sent — cover the whole screen (including the back
            // button) and block sheet swipe-dismiss so the user can't leave mid-request and end
            // up back in the app with a deleted account. Matches Android's `SettingsScreen`.
            if viewModel.isDeletingAccount {
                LoadingView()
                    .background(KluvsTheme.colors.background)
            }
        }
        .interactiveDismissDisabled(viewModel.isDeletingAccount)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear {
            viewModel.loadProfile(userId: userId)
            viewModel.loadNotificationPreferences()
        }
        // Back from system settings: the notification permission may have changed
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { viewModel.refreshNotificationPermission() }
        }
        .screenEffects(viewModel.screenEffectSource)
        .kluvsConfirmationDialog(
            isPresented: Binding(get: { viewModel.activeModal == SettingsDialog.DeleteAccount.shared }, set: { _ in }),
            title: String(localized: "delete_account"),
            message: String(localized: "delete_account_confirmation_message"),
            confirmLabel: String(localized: "delete_account"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onDeleteAccountConfirmed() }
        )
        .changePasswordSheet(
            isPresented: Binding(
                get: { viewModel.activeModal == SettingsSheet.ChangePassword.shared },
                set: { if !$0 { viewModel.onDismissModal() } }
            ),
            viewModel: viewModel
        )
        // Attached here (not on `AboutSection`) so the sheet's full-screen scrim covers the whole
        // screen — an overlay on a small subview would be clipped to that subview's frame.
        .kluvsBottomSheet(
            isPresented: Binding(
                get: { viewModel.activeModal == SettingsSheet.Credits.shared },
                set: { if !$0 { viewModel.onDismissModal() } }
            ),
            header: String(localized: "credits_title"),
            content: { CreditsSheetContent() }
        )
    }
}

// MARK: - Edit Profile Section

struct EditProfileSection: View {
    let avatarUrl: String?
    var isUploadingAvatar: Bool = false
    var onAvatarPicked: ((Data) -> Void)? = nil
    var onAvatarPickFailed: ((String?) -> Void)? = nil
    @Binding var editedName: String
    @Binding var editedHandle: String
    let hasChanges: Bool
    let isSaving: Bool
    let saveError: String?
    let handleError: String?
    let onSaveProfile: () -> Void

    @State private var selectedItem: PhotosPickerItem? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(String(localized: "edit_profile").uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)

            Spacer()
                .frame(height: 4)

            ZStack(alignment: .bottomTrailing) {
                MemberAvatar(
                    avatarUrl: avatarUrl,
                    size: 64,
                    name: editedName,
                    isLoading: isUploadingAvatar,
                    onClick: nil
                )

                PhotosPicker(selection: $selectedItem, matching: .images) {
                    ZStack {
                        Circle()
                            .fill(Color.brandOrange.opacity(0.9))
                            .frame(width: 24, height: 24)

                        IconType.edit.image
                            .resizable()
                            .scaledToFit()
                            .frame(width: 12, height: 12)
                            .foregroundColor(KluvsTheme.colors.onAccent)
                    }
                }
                .onChange(of: selectedItem) { newItem in
                    guard let newItem else { return }
                    Task {
                        do {
                            guard let data = try await newItem.loadTransferable(type: Data.self) else {
                                onAvatarPickFailed?("loadTransferable returned nil data")
                                return
                            }
                            let compressedData = compressImage(data)
                            onAvatarPicked?(compressedData)
                        } catch {
                            onAvatarPickFailed?(error.localizedDescription)
                        }
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .center)
            .padding(.bottom, 4)

            InputField(label: String(localized: "label_name"), value: $editedName)

            InputField(label: String(localized: "label_handle"), value: $editedHandle, prefix: "@", error: handleError)

            if let saveError = saveError {
                Text(saveError)
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.danger)
                    .padding(.top, 4)
            }

            PrimaryButton(
                text: isSaving ? String(localized: "button_save") + "…" : String(localized: "button_save"),
                action: onSaveProfile,
                enabled: hasChanges && !isSaving && handleError == nil
            )
            .frame(maxWidth: .infinity)
            .padding(.top, 4)
        }
        .padding(.vertical, 12)
    }
}

// MARK: - Notifications Section

struct NotificationsSection: View {
    let preferences: Shared.NotificationPreferences?
    let isLoading: Bool
    let error: String?
    let isPermissionDenied: Bool
    let onToggleChanged: (Shared.NotificationToggle, Bool) -> Void
    let onOpenSystemSettings: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(String(localized: "notifications_title").uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .padding(.bottom, 8)

            if isPermissionDenied {
                Text(String(localized: "notifications_permission_denied"))
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                AccountRow(label: String(localized: "notifications_open_system_settings"), action: onOpenSystemSettings)
                Divider().overlay(KluvsTheme.colors.divider)
            }

            if let preferences {
                toggleRow(.discussionReminders, label: String(localized: "notification_discussion_reminders"), isOn: preferences.discussionReminders)
                toggleRow(.theNewDiscussions, label: String(localized: "notification_new_discussions"), isOn: preferences.newDiscussion)
                toggleRow(.sessionStarted, label: String(localized: "notification_session_started"), isOn: preferences.sessionStarted)
                toggleRow(.theNewMembers, label: String(localized: "notification_new_members"), isOn: preferences.memberJoined)
            } else if isLoading {
                LoadingSpinner()
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
            } else if let error {
                Text(error)
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.danger)
            }
        }
        .padding(.vertical, 12)
    }

    private func toggleRow(_ toggle: Shared.NotificationToggle, label: String, isOn: Bool) -> some View {
        SwitchRow(
            label: label,
            checked: Binding(get: { isOn }, set: { onToggleChanged(toggle, $0) })
        )
    }
}

// MARK: - Account Section

struct AccountSection: View {
    let onChangePasswordClick: () -> Void
    var onDeleteAccountClick: () -> Void = {}

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(String(localized: "account_title").uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .padding(.bottom, 8)

            AccountRow(label: String(localized: "change_password"), action: onChangePasswordClick)
            Divider().overlay(KluvsTheme.colors.divider)

            AccountRow(
                label: String(localized: "delete_account"),
                action: onDeleteAccountClick,
                textColor: KluvsTheme.colors.danger
            )
            Divider().overlay(KluvsTheme.colors.divider)
        }
        .padding(.vertical, 12)
    }
}

private struct AccountRow: View {
    let label: String
    let action: () -> Void
    var textColor: Color = KluvsTheme.colors.accent

    var body: some View {
        Button(action: action) {
            HStack {
                Text(label)
                    .kluvsStyle(KluvsTheme.typography.body.large)
                    .foregroundColor(textColor)
                Spacer()
                Icon(type: .chevronRight, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                    .frame(width: 16, height: 16)
            }
            .padding(.vertical, 12)
        }
    }
}

// MARK: - Legal Section

struct LegalSection: View {
    @State private var safariUrl: URL? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(String(localized: "legal_title").uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .padding(.bottom, 8)

            LegalRow(label: String(localized: "privacy_policy")) {
                safariUrl = URL(string: "https://kluvs.com/privacy")
            }
            Divider().overlay(KluvsTheme.colors.divider)

            LegalRow(label: String(localized: "terms_of_use")) {
                safariUrl = URL(string: "https://kluvs.com/terms")
            }
            Divider().overlay(KluvsTheme.colors.divider)

            LegalRow(label: String(localized: "data_deletion")) {
                safariUrl = URL(string: "https://kluvs.com/delete-account")
            }
            Divider().overlay(KluvsTheme.colors.divider)
        }
        .padding(.vertical, 12)
        .sheet(item: $safariUrl) { url in
            SafariView(url: url)
                .ignoresSafeArea()
        }
    }
}

private struct LegalRow: View {
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack {
                Text(label)
                    .kluvsStyle(KluvsTheme.typography.body.large)
                    .foregroundColor(KluvsTheme.colors.accent)
                Spacer()
                Icon(type: .chevronRight, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                    .frame(width: 16, height: 16)
            }
            .padding(.vertical, 12)
        }
    }
}

// MARK: - Safari View

private struct SafariView: UIViewControllerRepresentable {
    let url: URL

    func makeUIViewController(context: Context) -> SFSafariViewController {
        let config = SFSafariViewController.Configuration()
        config.entersReaderIfAvailable = false
        let vc = SFSafariViewController(url: url, configuration: config)
        vc.preferredControlTintColor = UIColor(named: "AccentColor")
        return vc
    }

    func updateUIViewController(_ uiViewController: SFSafariViewController, context: Context) {}
}

extension URL: @retroactive Identifiable {
    public var id: String { absoluteString }
}

// MARK: - About Section

struct AboutSection: View {
    let onCreditsClick: () -> Void

    // FAQ question ids are stable anchors (e.g. "#club-session-discussion"), so a future
    // contextual link can append one to this single constant.
    private static let faqUrl = URL(string: "https://kluvs.com/faq")

    @State private var safariUrl: URL? = nil

    private var appVersion: String {
        Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(String(localized: "about_title").uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .padding(.bottom, 8)

            LegalRow(label: String(localized: "help_faq")) {
                safariUrl = Self.faqUrl
            }
            Divider().overlay(KluvsTheme.colors.divider)

            LegalRow(label: String(localized: "credits_title"), action: onCreditsClick)
            Divider().overlay(KluvsTheme.colors.divider)

            HStack {
                Spacer()
                Text(String(format: NSLocalizedString("app_version", comment: ""), appVersion))
                    .kluvsStyle(KluvsTheme.typography.finePrint)
                    .italic()
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
            .padding(.top, 12)
        }
        .padding(.vertical, 12)
        .sheet(item: $safariUrl) { url in
            SafariView(url: url)
                .ignoresSafeArea()
        }
    }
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
