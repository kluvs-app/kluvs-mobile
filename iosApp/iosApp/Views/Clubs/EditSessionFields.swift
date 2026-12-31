import SwiftUI
import Shared
import DesignSystem

/// Edit Session sheet body — presented via `.kluvsBottomSheet` at the call site (`ClubsView`), not
/// as its own `View` wrapping a `.sheet`.
///
/// Only the due date is editable here. Changing the book ends the current session and starts a
/// new one, so it's a danger-zone action that opens the Change Book sheet, as on web.
///
/// Due date is day-only — no time-of-day picker.
struct EditSessionFields: View {
    @Binding var hasDueDate: Bool
    @Binding var dueDate: Date
    let onChangeBook: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            VStack(alignment: .leading, spacing: 12) {
                SwitchRow(label: String(localized: "session_set_due_date"), checked: $hasDueDate)
                if hasDueDate {
                    DatePicker(
                        "session_due_date",
                        selection: $dueDate,
                        displayedComponents: [.date]
                    )
                    .datePickerStyle(.compact)
                }
                Text("session_due_date_hint")
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }

            DangerZoneBox(actionLabel: String(localized: "session_change_book"), onActionTap: onChangeBook)
        }
    }
}
