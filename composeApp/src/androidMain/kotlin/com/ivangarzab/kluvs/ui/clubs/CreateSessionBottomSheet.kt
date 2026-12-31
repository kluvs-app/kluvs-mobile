package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.fields.PickerField
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheetFooter
import com.ivangarzab.kluvs.designsystem.components.pickers.KluvsDatePicker
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.ui.components.toDateText
import kotlinx.datetime.LocalDateTime

/**
 * Bottom sheet for creating a new reading session.
 *
 * Book selection is a real search-and-select field ([BookSearchField]) backed by
 * [com.ivangarzab.kluvs.clubs.presentation.ClubDetailsViewModel]'s book-search state —
 * selecting a result that isn't in Kluvs yet imports it to get its `bookId`, matching web's
 * `NewSessionModal`/`BookSearchInput`.
 *
 * Due date is day-only — no time-of-day picker. A picked date is modeled as a deadline of
 * end-of-that-day (23:59) when built into a [LocalDateTime] for the shared session model.
 *
 * Date picker is shelled via [KluvsDatePicker], to match every other sheet's header/footer chrome.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSessionBottomSheet(
    bookSearchQuery: String,
    bookSearchResults: List<BookSearchResult>,
    selectedBook: Book?,
    isSearchingBooks: Boolean,
    importingBookKey: String?,
    bookSearchError: String?,
    onBookSearchQueryChange: (String) -> Unit,
    onSearchBooks: (String) -> Unit,
    onSelectBook: (BookSearchResult) -> Unit,
    onClearBook: () -> Unit,
    onSave: (book: Book, dueDate: LocalDateTime?) -> Unit,
    onDismiss: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }

    val dateDisplayText = selectedDateMillis?.let { dateMillisToLocalDate(it).toDateText() } ?: ""

    BottomSheet(
        header = stringResource(R.string.session_create),
        onDismiss = onDismiss,
        footer = {
            BottomSheetFooter(
                actionLabel = stringResource(R.string.button_create),
                onAction = {
                    val dueDate = selectedDateMillis?.let { millis -> buildLocalDateTime(millis, 23, 59) }
                    selectedBook?.let { onSave(it, dueDate) }
                },
                onCancel = onDismiss,
                actionEnabled = selectedBook != null,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BookSearchField(
                query = bookSearchQuery,
                onQueryChange = onBookSearchQueryChange,
                onSearch = onSearchBooks,
                results = bookSearchResults,
                selectedBook = selectedBook,
                isSearching = isSearchingBooks,
                importingBookKey = importingBookKey,
                error = bookSearchError,
                onSelect = onSelectBook,
                onClear = onClearBook,
            )
            PickerField(label = stringResource(R.string.session_due_date_optional), value = dateDisplayText, onClick = { showDatePicker = true })
        }
    }

    if (showDatePicker) {
        KluvsDatePicker(
            initialSelectedDateMillis = selectedDateMillis,
            onConfirm = { millis ->
                selectedDateMillis = millis
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@PreviewLightDark
@Composable
fun Preview_CreateSessionBottomSheet() = KluvsTheme {
    CreateSessionBottomSheet(
        bookSearchQuery = "",
        bookSearchResults = emptyList(),
        selectedBook = null,
        isSearchingBooks = false,
        importingBookKey = null,
        bookSearchError = null,
        onBookSearchQueryChange = {},
        onSearchBooks = {},
        onSelectBook = {},
        onClearBook = {},
        onSave = { _, _ -> },
        onDismiss = {}
    )
}
