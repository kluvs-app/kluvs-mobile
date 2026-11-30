package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.presentation.error.DisplayError
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

data class DiscussionDetailsState(
    /** True while the first `GET /discussion` runs. */
    val isLoading: Boolean = true,
    /** True while a pull-to-refresh runs; the content already on screen stays up. */
    val isRefreshing: Boolean = false,
    /** A failed first load, shown full screen. A failed refresh keeps the content and shows a snackbar. */
    val error: DisplayError? = null,
    /** Shown as soon as it's known: from the cache while loading, then from the server. */
    val header: DiscussionHeaderInfo? = null,
    /** Null until the server answers. */
    val attendance: DiscussionAttendanceInfo? = null,
    /** Owners and admins get Edit and Delete in the top bar's overflow. */
    val canManage: Boolean = false,
    /** What's in the My Notes field. */
    val note: String = "",
    val noteStatus: NoteSaveStatus = NoteSaveStatus.Idle,
    val isOperationInProgress: Boolean = false,
    /**
     * ID of the discussion once it's deleted here, consumed by the UI to navigate back out of this
     * screen and tell the screen it returns to, which confirms the delete and refreshes its list.
     */
    val deletedDiscussionId: String? = null,
    /** The discussion no longer exists on the server: the UI navigates back, with no confirmation. */
    val isNotFound: Boolean = false,
    val activeSheet: DiscussionDetailsSheet? = null,
    val activeDialog: DiscussionDetailsDialog? = null
)

/** Bottom sheets on the Discussion screen. At most one is open at a time. */
sealed class DiscussionDetailsSheet {
    data object EditDiscussion : DiscussionDetailsSheet()
    data object Roster : DiscussionDetailsSheet()
}

/** Confirmation dialogs on the Discussion screen. */
sealed class DiscussionDetailsDialog {
    data object DeleteDiscussion : DiscussionDetailsDialog()
}

/** Where the My Notes autosave stands. Nothing shows before the first edit ([Idle]). */
sealed class NoteSaveStatus {
    data object Idle : NoteSaveStatus()
    data object Saving : NoteSaveStatus()
    /** Saved at [atEpochMillis]; the UI ages it with [savedAgeLabel]. */
    data class Saved(val atEpochMillis: Long) : NoteSaveStatus()
    /** The last save failed; it retries on its own and the text stays in the field. */
    data object Failed : NoteSaveStatus()
}

/**
 * UI model for the Discussion screen's header.
 *
 * [bookTitle] is null while the header comes from the cache, which doesn't hold the book.
 */
data class DiscussionHeaderInfo(
    val discussionId: String,
    val title: String,
    val formattedDate: String,
    val rawDate: LocalDateTime,
    val location: String?,
    val bookTitle: String?,
    /** Scheduled before now: the screen reads "Past Discussion" and attendance is read-only. */
    val isPast: Boolean
)

/**
 * UI model for the Discussion screen's attendance card and roster.
 *
 * [attendees] holds everyone who answered: the caller first, then the rest by name.
 */
data class DiscussionAttendanceInfo(
    val myStatus: AttendanceStatus?,
    val attendees: List<AttendeeInfo>
)

/** One member's answer, with the handle and avatar matched from the club's members. */
data class AttendeeInfo(
    val memberId: String,
    val name: String,
    val handle: String?,
    val avatarUrl: String?,
    val status: AttendanceStatus,
    val isMe: Boolean
)

private const val MILLIS_PER_MINUTE = 60_000L
private const val MILLIS_PER_HOUR = 60 * MILLIS_PER_MINUTE

private val MONTH_ABBREVIATIONS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/**
 * The age of a save as the autosave status line shows it, matching post timestamps
 * (design-system/docs/posts.md): "just now" under a minute, then "5m", "3h", "Yesterday", then
 * the date ("Dec 4"), with the year once it's not the current year ("Dec 4, 2025").
 */
@OptIn(ExperimentalTime::class)
fun savedAgeLabel(savedAtEpochMillis: Long, nowEpochMillis: Long): String {
    val elapsed = nowEpochMillis - savedAtEpochMillis
    if (elapsed < MILLIS_PER_MINUTE) return "just now"
    if (elapsed < MILLIS_PER_HOUR) return "${elapsed / MILLIS_PER_MINUTE}m"

    val timeZone = TimeZone.currentSystemDefault()
    val saved = Instant.fromEpochMilliseconds(savedAtEpochMillis).toLocalDateTime(timeZone).date
    val today = Instant.fromEpochMilliseconds(nowEpochMillis).toLocalDateTime(timeZone).date
    return when {
        saved == today -> "${elapsed / MILLIS_PER_HOUR}h"
        saved.toEpochDays() == today.toEpochDays() - 1 -> "Yesterday"
        saved.year == today.year -> "${MONTH_ABBREVIATIONS[saved.month.ordinal]} ${saved.day}"
        else -> "${MONTH_ABBREVIATIONS[saved.month.ordinal]} ${saved.day}, ${saved.year}"
    }
}
