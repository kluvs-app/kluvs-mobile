import SwiftUI
import Shared
import DesignSystem

/// Navigation value for one discussion's screen. Pushed on the current tab's `NavigationStack`
/// (Clubs or Me), so back returns to wherever the user came from.
struct DiscussionRoute: Hashable {
    let discussionId: String
}

/// SwiftUI bindings over the shared ViewModel's `activeSheet` / `activeDialog`, same as
/// `ClubsView`'s: a sheet the user closes reports back through `onDismissSheet()`.
private extension DiscussionDetailsViewModelWrapper {
    func isShowing(_ sheet: Shared.DiscussionDetailsSheet) -> Binding<Bool> {
        Binding(
            get: { self.activeSheet == sheet },
            set: { if !$0 { self.onDismissSheet() } }
        )
    }

    /// Read-only: Cancel and scrim taps go through `onDismiss`, and confirming closes it itself.
    func isShowing(_ dialog: Shared.DiscussionDetailsDialog) -> Binding<Bool> {
        Binding(get: { self.activeDialog == dialog }, set: { _ in })
    }
}

/// One discussion's own screen (design-system/docs/screens/discussion.md § Phase 1): the header,
/// the Attendance card, and the member's private notes. Mirrors Android's `DiscussionScreen`.
struct DiscussionView: View {
    let discussionId: String
    /// The discussion was deleted here. Called before this screen closes, so the screen it returns
    /// to can confirm the delete once it's back on screen.
    var onDeleted: () -> Void = {}

    @StateObject private var viewModel = DiscussionDetailsViewModelWrapper()
    @Environment(\.dismiss) private var dismiss

    // What the member is typing stays local so the shared state's echo never moves the cursor;
    // it's refreshed from the ViewModel only while the field isn't focused.
    @State private var noteText = ""
    @State private var isNoteFocused = false

    // Edit sheet form fields; which sheet is open lives in the shared ViewModel.
    @State private var editTitle = ""
    @State private var editLocation = ""
    @State private var editDate = Date()

    var body: some View {
        VStack(spacing: 0) {
            if viewModel.isOperationInProgress {
                ProgressView()
                    .progressViewStyle(LinearProgressViewStyle())
                    .tint(KluvsTheme.colors.accent)
            }

            // Detail-screen top bar (design-system/docs/navigation.md § Detail screens)
            TopAppBar(
                header: viewModel.header?.isPast == true ? "Past Discussion" : "Discussion",
                onNavigateBack: { dismiss() }
            ) {
                if viewModel.canManage {
                    ActionMenu(items: [
                        ActionMenuItem(label: "Edit", action: { openEdit() }),
                        ActionMenuItem(label: "Delete", action: { viewModel.onOpenDialog(Shared.DiscussionDetailsDialog.DeleteDiscussion.shared) }, isDestructive: true),
                    ], contentDescription: "Discussion options")
                }
            }

            if let error = viewModel.error {
                ErrorView(error: error, onRetry: { viewModel.onRefresh() })
            } else if let header = viewModel.header {
                ScrollView {
                    VStack(alignment: .leading, spacing: 20) {
                        DiscussionHeaderView(header: header)

                        if let attendance = viewModel.attendance {
                            AttendanceCard(
                                selected: attendance.myStatus?.toOption,
                                attendees: attendance.attendees.compactMap { $0.toAttendee },
                                isPast: header.isPast,
                                onSelect: { viewModel.onSetAttendance($0.toDomain) },
                                onOpenRoster: { viewModel.onOpenSheet(Shared.DiscussionDetailsSheet.Roster.shared) }
                            )
                            myNotesSection
                        } else {
                            // The header came from the cache; the rest waits for the server
                            LoadingSpinner()
                                .frame(maxWidth: .infinity)
                                .padding(.top, 32)
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.bottom, 32)
                }
                .kluvsPullToRefresh(isRefreshing: viewModel.isRefreshing) {
                    viewModel.onRefresh()
                }
            } else {
                // Opened with nothing cached: the whole screen waits
                LoadingSpinner()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .background(Color.kluvsBackground)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear { viewModel.load(discussionId: discussionId) }
        .screenEffects(viewModel.screenEffectSource)
        .onChange(of: viewModel.note) { _, newValue in
            if !isNoteFocused { noteText = newValue }
        }
        // Deleted here: consume the signal, report it, and pop back out
        .onChange(of: viewModel.deletedDiscussionId) { _, newValue in
            if newValue != nil {
                viewModel.onConsumeDeletedDiscussionId()
                onDeleted()
                dismiss()
            }
        }
        // Gone on the server: just pop back out
        .onChange(of: viewModel.isNotFound) { _, newValue in
            if newValue { dismiss() }
        }
        .kluvsBottomSheet(isPresented: viewModel.isShowing(Shared.DiscussionDetailsSheet.EditDiscussion.shared), header: "Edit Discussion") {
            DiscussionFields(
                title: $editTitle,
                location: $editLocation,
                selectedDate: $editDate,
                bookTitle: viewModel.header?.bookTitle
            )
        } footer: {
            let trimmedTitle = editTitle.trimmingCharacters(in: .whitespaces)
            let trimmedLocation = editLocation.trimmingCharacters(in: .whitespaces)
            let hasChanges = trimmedTitle != (viewModel.header?.title ?? "") ||
                trimmedLocation != (viewModel.header?.location ?? "") ||
                editDate != (viewModel.discussionDateIso?.toSwiftDate() ?? Date())
            BottomSheetFooter(
                actionLabel: "Update Discussion",
                onAction: {
                    viewModel.onUpdateDiscussion(title: trimmedTitle, location: trimmedLocation, dateIso: editDate.toIsoString())
                },
                onCancel: { viewModel.onDismissSheet() },
                actionEnabled: !trimmedTitle.isEmpty && hasChanges
            )
        }
        .attendanceRosterSheet(
            isPresented: viewModel.isShowing(Shared.DiscussionDetailsSheet.Roster.shared),
            attendees: viewModel.attendance?.attendees.compactMap { $0.toAttendee } ?? []
        )
        // Applied after the sheets so the dialog draws on top
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(Shared.DiscussionDetailsDialog.DeleteDiscussion.shared),
            title: "Delete Discussion",
            message: "Are you sure you want to delete this discussion?",
            confirmLabel: "Delete",
            isDestructive: true,
            onDismiss: { viewModel.onDismissDialog() },
            onConfirm: { viewModel.onDeleteDiscussion() }
        )
    }

    private func openEdit() {
        editTitle = viewModel.header?.title ?? ""
        editLocation = viewModel.header?.location ?? ""
        editDate = viewModel.discussionDateIso?.toSwiftDate() ?? Date()
        viewModel.onOpenSheet(Shared.DiscussionDetailsSheet.EditDiscussion.shared)
    }

    /// Phase 1's "My Notes" row, at the tab strip's height with its hairline, so adding the Board
    /// later only swaps this row for the tab strip. Then the privacy line and the autosaving field.
    private var myNotesSection: some View {
        VStack(alignment: .leading, spacing: 0) {
            VStack(spacing: 0) {
                Text("My Notes".uppercased())
                    .kluvsStyle(KluvsTheme.typography.eyebrow)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                Rectangle().fill(KluvsTheme.colors.divider).frame(height: 1)
            }
            .frame(height: 48) // component.tab-strip.height

            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 6) {
                    Icon(type: .lock, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                        .frame(width: 14, height: 14) // screen.discussion.lock-icon
                    Text("Only you can see your notes.")
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }

                // Re-renders every 30s so "Saved · 5m" ages while the screen stays open.
                TimelineView(.periodic(from: .now, by: 30)) { context in
                    InputField(
                        label: nil,
                        value: Binding(
                            get: { noteText },
                            set: { newValue in
                                noteText = newValue
                                viewModel.onNoteChange(newValue)
                            }
                        ),
                        singleLine: false,
                        textStyle: KluvsTheme.typography.body.large,
                        autosaveStatus: autosaveStatus(at: context.date),
                        onFocusChange: { focused in
                            isNoteFocused = focused
                            if !focused { viewModel.onNoteFocusLost() }
                        }
                    )
                }
            }
            .padding(.top, 16)
        }
        .onAppear { noteText = viewModel.note }
    }

    private func autosaveStatus(at now: Date) -> AutosaveStatus {
        switch viewModel.noteStatus {
        case let saved as Shared.NoteSaveStatus.Saved:
            .saved(age: viewModel.savedAgeLabel(savedAtEpochMillis: saved.atEpochMillis, now: now))
        case is Shared.NoteSaveStatus.Saving: .saving
        case is Shared.NoteSaveStatus.Failed: .failed
        default: .idle
        }
    }
}

/// Title, then one row each for the date, the location (left out when there is none) and the book.
private struct DiscussionHeaderView: View {
    let header: Shared.DiscussionHeaderInfo

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(header.title)
                .kluvsStyle(KluvsTheme.typography.headline.small)
                .foregroundColor(KluvsTheme.colors.content)
            if header.isPast {
                row(icon: .check, text: "Held on \(header.formattedDate)")
            } else {
                row(icon: .schedule, text: header.formattedDate)
            }
            if let location = header.location {
                row(icon: .location, text: location)
            }
            if let bookTitle = header.bookTitle {
                HStack(spacing: 8) {
                    headerIcon(.book)
                    Text(bookTitle)
                        .kluvsStyle(KluvsTheme.typography.title.small, feature: true)
                        .foregroundColor(KluvsTheme.colors.content)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func row(icon: IconType, text: String) -> some View {
        HStack(spacing: 8) {
            headerIcon(icon)
            Text(text)
                .kluvsStyle(KluvsTheme.typography.body.medium)
                .foregroundColor(KluvsTheme.colors.content)
        }
    }

    private func headerIcon(_ icon: IconType) -> some View {
        Icon(type: icon, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
            .frame(width: 18, height: 18) // screen.discussion.meta-icon
    }
}

// MARK: - Domain <-> DesignSystem translation

private extension Shared.AttendanceStatus {
    var toOption: AttendanceOption? {
        switch self {
        case .yes: .yes
        case .maybe: .maybe
        case .no: .no
        default: nil
        }
    }
}

private extension AttendanceOption {
    var toDomain: Shared.AttendanceStatus {
        switch self {
        case .yes: .yes
        case .maybe: .maybe
        case .no: .no
        }
    }
}

private extension Shared.AttendeeInfo {
    var toAttendee: Attendee? {
        guard let option = status.toOption else { return nil }
        return Attendee(id: memberId, name: name, handle: handle, avatarUrl: avatarUrl, option: option, isOwn: isMe)
    }
}
