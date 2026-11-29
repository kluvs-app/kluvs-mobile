package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModelHelper
import kotlinx.datetime.LocalDateTime

/**
 * The purpose of this class is to wrap the [DiscussionDetailsViewModel] for easier
 * use and access on the iOS side.
 *
 * Date/time values are exchanged with iOS as ISO-8601 strings (e.g. "2025-01-15T19:00:00"),
 * same as [ClubDetailsViewModelHelper].
 */
@Suppress("unused")
class DiscussionDetailsViewModelHelper : BaseViewModelHelper<DiscussionDetailsState>() {

    override val viewModel: DiscussionDetailsViewModel by viewModel()

    fun load(discussionId: String) = viewModel.load(discussionId)
    fun onRefresh() = viewModel.onRefresh()

    fun onSetAttendance(status: AttendanceStatus) = viewModel.onSetAttendance(status)

    fun onNoteChange(text: String) = viewModel.onNoteChange(text)
    fun onNoteFocusLost() = viewModel.onNoteFocusLost()

    fun onUpdateDiscussion(title: String?, location: String?, dateIso: String?) =
        viewModel.onUpdateDiscussion(title, location, dateIso?.toLocalDateTime())
    fun onDeleteDiscussion() = viewModel.onDeleteDiscussion()
    fun onConsumeDeletedDiscussionId() = viewModel.onConsumeDeletedDiscussionId()

    // ── Sheets and dialogs ────────────────────────────────────────────────────

    fun onOpenSheet(sheet: DiscussionDetailsSheet) = viewModel.onOpenSheet(sheet)
    fun onDismissSheet() = viewModel.onDismissSheet()
    fun onOpenDialog(dialog: DiscussionDetailsDialog) = viewModel.onOpenDialog(dialog)
    fun onDismissDialog() = viewModel.onDismissDialog()

    // ── Date helpers ──────────────────────────────────────────────────────────

    /**
     * The discussion's date as an ISO string for the Edit sheet's date picker, or null before it
     * loads. Always includes seconds ("2099-03-01T19:00:00"): [LocalDateTime.toString] drops zero
     * seconds, which the Swift side's fixed `yyyy-MM-dd'T'HH:mm:ss` parser can't read.
     */
    fun discussionDateIso(): String? = viewModel.state.value.header?.rawDate?.let { date ->
        "${date.date}T${date.hour.pad()}:${date.minute.pad()}:${date.second.pad()}"
    }

    /** The autosave status line's age for a save at [savedAtEpochMillis], e.g. "just now", "5m". */
    fun savedAgeLabel(savedAtEpochMillis: Long, nowEpochMillis: Long): String =
        com.ivangarzab.kluvs.clubs.presentation.savedAgeLabel(savedAtEpochMillis, nowEpochMillis)

    // ── Private helpers ───────────────────────────────────────────────────────

    private fun Int.pad(): String = toString().padStart(2, '0')

    private fun String.toLocalDateTime(): LocalDateTime? = runCatching {
        LocalDateTime.parse(this)
    }.onFailure { e ->
        Bark.e("Failed to parse ISO date string '$this'", e)
    }.getOrNull()
}
