import SwiftUI
import PhotosUI
import Shared
import DesignSystem

/// "Edit Profile" as a bottom sheet over Settings, driven by its `SettingsViewModelWrapper`.
/// Mirrors Android's `EditProfileSheet`.
struct EditProfileSheetModifier: ViewModifier {
    @Binding var isPresented: Bool
    @ObservedObject var viewModel: SettingsViewModelWrapper

    func body(content: Content) -> some View {
        let form = viewModel.state?.editProfile
        content
            .kluvsBottomSheet(
                isPresented: $isPresented,
                header: String(localized: "edit_profile"),
                content: { EditProfileForm(viewModel: viewModel) },
                footer: {
                    BottomSheetFooter(
                        actionLabel: String(localized: "button_save"),
                        onAction: { viewModel.onSaveProfile() },
                        onCancel: { isPresented = false },
                        actionEnabled: (form?.hasChanges ?? false) && !(form?.isSaving ?? true) && form?.handleError == nil
                    )
                }
            )
    }
}

extension View {
    func editProfileSheet(isPresented: Binding<Bool>, viewModel: SettingsViewModelWrapper) -> some View {
        modifier(EditProfileSheetModifier(isPresented: isPresented, viewModel: viewModel))
    }
}

private struct EditProfileForm: View {
    @ObservedObject var viewModel: SettingsViewModelWrapper
    @State private var selectedItem: PhotosPickerItem? = nil

    var body: some View {
        let state = viewModel.state
        let form = state?.editProfile
        VStack(alignment: .leading, spacing: 12) {
            VStack(spacing: 8) {
                MemberAvatar(
                    avatarUrl: state?.profile?.avatarUrl,
                    size: 88,
                    name: form?.name ?? "",
                    isLoading: state?.isUploadingAvatar ?? false
                )
                PhotosPicker(selection: $selectedItem, matching: .images) {
                    Text(String(localized: "settings_change_photo"))
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.accent)
                }
            }
            .frame(maxWidth: .infinity)

            InputField(
                label: String(localized: "label_name"),
                value: Binding(get: { form?.name ?? "" }, set: { viewModel.onNameChanged($0) })
            )

            InputField(
                label: String(localized: "label_handle"),
                value: Binding(get: { form?.handle ?? "" }, set: { viewModel.onHandleChanged($0) }),
                prefix: "@",
                error: form?.handleError?.resolve(),
                helperText: form?.handleError == nil ? String(localized: "settings_handle_helper") : nil
            )

            if let saveError = form?.saveError {
                Text(saveError.resolve())
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.danger)
            }
        }
        .onChange(of: selectedItem) { _, newItem in
            guard let newItem else { return }
            selectedItem = nil
            Task {
                do {
                    guard let data = try await newItem.loadTransferable(type: Data.self) else {
                        viewModel.onAvatarPickFailed(reason: "loadTransferable returned nil data")
                        return
                    }
                    viewModel.uploadAvatar(imageData: compressImage(data))
                } catch {
                    viewModel.onAvatarPickFailed(reason: error.localizedDescription)
                }
            }
        }
    }
}
