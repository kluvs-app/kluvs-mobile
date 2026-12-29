package com.ivangarzab.kluvs.ui.clubs

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.fields.PickerField
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheetFooter
import com.ivangarzab.kluvs.designsystem.components.pickers.KluvsDatePicker
import com.ivangarzab.kluvs.designsystem.components.pickers.KluvsTimePicker
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.ui.components.toDateText
import com.ivangarzab.kluvs.ui.components.toTimeText
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/**
 * Bottom sheet for creating or editing a discussion. Used for both create (empty fields) and edit
 * (pre-filled title/location) modes.
 *
 * Checked kluvs-frontend's DiscussionModal.tsx as source of truth: Location is optional there
 * (only Title/Date/Time are required) — this sheet previously required Location too via its
 * canSave check, a real bug, now fixed to match web. Also adds the "READING SESSION" read-only
 * info box web shows ([bookTitle], the active session's book title), which this sheet never had.
 *
 * Date/time pickers are shelled via [KluvsDatePicker]/[KluvsTimePicker], to match every other
 * sheet's header/footer chrome.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscussionBottomSheet(
    isEditing: Boolean = false,
    initialTitle: String = "",
    initialLocation: String = "",
    initialDate: LocalDateTime? = null,
    bookTitle: String? = null,
    onSave: (title: String, location: String, date: LocalDateTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialDateMillis = remember { initialDate?.let { localDateTimeToDateMillis(it) } }
    var title by remember { mutableStateOf(initialTitle) }
    var location by remember { mutableStateOf(initialLocation) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(initialDateMillis) }
    var selectedHour by remember { mutableStateOf(initialDate?.hour ?: 19) }
    var selectedMinute by remember { mutableStateOf(initialDate?.minute ?: 0) }

    val dateDisplayText = selectedDateMillis?.let { dateMillisToLocalDate(it).toDateText() } ?: ""
    val timeDisplayText = selectedDateMillis?.let { LocalTime(selectedHour, selectedMinute).toTimeText() } ?: ""

    val canSave = title.isNotBlank() && selectedDateMillis != null
    val hasChanges = title.trim() != initialTitle ||
        location.trim() != initialLocation ||
        selectedDateMillis != initialDateMillis ||
        selectedHour != (initialDate?.hour ?: 19) ||
        selectedMinute != (initialDate?.minute ?: 0)

    BottomSheet(
        header = stringResource(if (isEditing) R.string.discussion_edit_title else R.string.button_add_discussion),
        onDismiss = onDismiss,
        footer = {
            BottomSheetFooter(
                actionLabel = stringResource(if (isEditing) R.string.discussion_update else R.string.button_add_discussion),
                onAction = {
                    val millis = selectedDateMillis ?: return@BottomSheetFooter
                    val dateTime = buildLocalDateTime(millis, selectedHour, selectedMinute)
                    onSave(title.trim(), location.trim(), dateTime)
                },
                onCancel = onDismiss,
                actionEnabled = canSave && hasChanges,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (bookTitle != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(KluvsTheme.colors.cardAlt, RoundedCornerShape(8.dp))
                        .border(1.dp, KluvsTheme.colors.divider, RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.discussion_reading_session).uppercase(),
                        style = KluvsTheme.typography.eyebrow,
                        color = KluvsTheme.colors.contentMuted,
                    )
                    Text(
                        text = bookTitle,
                        style = KluvsTheme.typography.body.medium,
                        color = KluvsTheme.colors.content,
                    )
                }
            }

            InputField(label = stringResource(R.string.discussion_field_title), value = title, onValueChange = { title = it })
            // InputField has no leading-icon slot (unlike the raw OutlinedTextField this
            // replaces), so the location pin icon this field used to show is dropped — a minor
            // decorative loss, not a functional one.
            InputField(label = stringResource(R.string.discussion_field_location), value = location, onValueChange = { location = it })
            PickerField(label = stringResource(R.string.discussion_field_date), value = dateDisplayText, onClick = { showDatePicker = true })
            if (selectedDateMillis != null) {
                PickerField(label = stringResource(R.string.discussion_field_time), value = timeDisplayText, onClick = { showTimePicker = true })
            }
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

    if (showTimePicker) {
        KluvsTimePicker(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current),
            onConfirm = { hour, minute ->
                selectedHour = hour
                selectedMinute = minute
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }
}

@PreviewLightDark
@Composable
fun Preview_DiscussionBottomSheet() = KluvsTheme {
    DiscussionBottomSheet(
        initialTitle = "Discussion title",
        initialLocation = "Discussion location",
        onSave = { _, _, _ -> },
        onDismiss = {}
    )
}
