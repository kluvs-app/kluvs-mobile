package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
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
 * Bottom sheet for changing the book a club is reading, opened from [EditSessionBottomSheet].
 * Saving replaces the current session with a new one, so the sheet says what's lost first.
 * Mirrors the Change Book view of web's `EditSessionModal`.
 *
 * Due date is day-only, as in [CreateSessionBottomSheet].
 *
 * @param currentBookTitle the book of the session being replaced
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangeBookBottomSheet(
    currentBookTitle: String,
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
        header = stringResource(R.string.session_change_book),
        onDismiss = onDismiss,
        footer = {
            BottomSheetFooter(
                actionLabel = stringResource(R.string.change_book_confirm),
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
            Text(
                text = stringResource(R.string.change_book_message_x, currentBookTitle),
                style = KluvsTheme.typography.body.medium,
                color = KluvsTheme.colors.content,
            )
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
fun Preview_ChangeBookBottomSheet() = KluvsTheme {
    ChangeBookBottomSheet(
        currentBookTitle = "1984",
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
