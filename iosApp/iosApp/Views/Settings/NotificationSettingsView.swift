import SwiftUI
import Shared
import DesignSystem

struct NotificationSettingsView: View {
    let userId: String
    @StateObject private var viewModel = NotificationSettingsViewModelWrapper()
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        VStack(spacing: 0) {
            TopAppBar(header: String(localized: "notifications_title"), onNavigateBack: { viewModel.onBackClicked() })

            if let state = viewModel.state, !(state.isLoading && state.preferences == nil) {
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
        .onAppear { viewModel.load(userId: userId) }
        // Back from the system settings: the permission may have changed
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { viewModel.refreshPermission() }
        }
        .screenEffects(viewModel.screenEffectSource)
    }

    @ViewBuilder
    private func content(_ state: Shared.NotificationSettingsState) -> some View {
        VStack(spacing: 24) {
            if let notice = state.notice {
                notice == .blocked
                    ? SettingsNotice(
                        title: String(localized: "notifications_blocked_title"),
                        message: String(localized: "notifications_blocked_body"),
                        actionLabel: String(localized: "notifications_blocked_action"),
                        onAction: { viewModel.onOpenNotificationSettings() }
                    )
                    : SettingsNotice(
                        title: String(localized: "notifications_not_asked_title"),
                        message: String(localized: "notifications_not_asked_body"),
                        actionLabel: String(localized: "notifications_not_asked_action"),
                        onAction: { viewModel.requestPermission() }
                    )
            }

            if let preferences = state.preferences {
                let visible = NotificationSettingsStateKt.visibleNotificationToggles(managesAnyClub: state.managesAnyClub)
                ForEach(Shared.NotificationToggleGroup.entries, id: \.self) { group in
                    let toggles = visible.filter { $0.group == group }
                    if !toggles.isEmpty {
                        SettingsGroup(
                            heading: group == .discussions
                                ? String(localized: "notifications_group_discussions")
                                : String(localized: "notifications_group_clubs"),
                            note: group == .clubs ? String(localized: "notifications_clubs_note") : nil
                        ) {
                            ForEach(toggles, id: \.self) { toggle in
                                SettingsSwitchRow(
                                    label: toggle.label,
                                    checked: Binding(
                                        get: { preferences.isEnabled(toggle: toggle) },
                                        set: { viewModel.onToggleChanged(toggle, enabled: $0) }
                                    ),
                                    caption: toggle.caption,
                                    enabled: state.areTogglesEnabled
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

#Preview {
    NavigationStack {
        NotificationSettingsView(userId: "1")
    }
    .environmentObject(RootSnackbars())
}
