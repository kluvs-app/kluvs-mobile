import SwiftUI
import Shared
import DesignSystem

/// Create Session sheet body — presented via `.kluvsBottomSheet` at the call site (`ClubsView`),
/// not as its own `View` wrapping a `.sheet`. The Change Book sheet shows the same fields under
/// its warning.
///
/// Book selection is a real search-and-select field (`BookSearchField`) backed by
/// `ClubDetailsViewModelWrapper`'s book-search state — selecting a result that isn't in
/// Kluvs yet imports it to get a real `bookId`, matching web's `NewSessionModal`/`BookSearchInput`.
///
/// Due date is day-only — no time-of-day picker. Web's "all members reading" participation
/// toggle isn't wired up here either: no `allReading` param exists on the shared
/// `onCreateSession` call today.
struct CreateSessionFields: View {
    @Binding var bookSearchQuery: String
    let bookSearchResults: [Shared.BookSearchResult]
    let selectedBook: Shared.Book?
    let isBookSearchPending: Bool
    let importingBookKey: String?
    let bookSearchError: String?
    let onSearchBooks: (String) -> Void
    let onSelectBook: (Shared.BookSearchResult) -> Void
    let onClearBook: () -> Void
    @Binding var hasDueDate: Bool
    @Binding var dueDate: Date

    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            BookSearchField(
                query: $bookSearchQuery,
                results: bookSearchResults,
                selectedBook: selectedBook,
                isSearching: isBookSearchPending,
                importingBookKey: importingBookKey,
                error: bookSearchError,
                onSearch: onSearchBooks,
                onSelect: onSelectBook,
                onClear: onClearBook
            )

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
        }
    }
}
