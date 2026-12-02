package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.BoardPostKind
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
    /** Null until the discussion is known, from the cache or the server. */
    val header: DiscussionHeaderInfo? = null,
    /** Set together with [header]. */
    val attendance: DiscussionAttendanceInfo? = null,
    /** Owners and admins get Edit and Delete in the top bar's overflow. */
    val canManage: Boolean = false,
    /** The Board's entries loaded so far, newest first. */
    val posts: List<BoardPostInfo> = emptyList(),
    /** Where the next Board page starts; null once the last page is loaded. */
    val nextCursor: String? = null,
    /** True while the Board's first page loads: only the Board shows the spinner. */
    val isLoadingBoard: Boolean = true,
    /** True while the next Board page loads, at the end of the feed. */
    val isLoadingMore: Boolean = false,
    /** The Board couldn't load: a section-level error in its place, with the composer and Ready row hidden. */
    val boardError: DisplayError? = null,
    /** Whether the member marked themselves ready. */
    val myReady: Boolean = false,
    /** The member, for the composer trigger's avatar. Null until the club's members are known. */
    val me: BoardAuthorInfo? = null,
    /** Spoiler posts this reader revealed. In memory only: covered again the next time the screen opens. */
    val revealedSpoilerIds: Set<String> = emptySet(),
    /** Long posts this reader expanded with "Read more". In memory only. */
    val expandedPostIds: Set<String> = emptySet(),
    /**
     * Board entries the reader's own action added (Ready on, a new post): they animate in. Emptied
     * when the Board's first page loads again, so a refresh never animates.
     */
    val enteringPostIds: Set<String> = emptySet(),
    /**
     * Board entries the reader's own action is removing (Ready off, a deleted post), marked before
     * the call so they can animate out once gone. A failed call unmarks them.
     */
    val leavingPostIds: Set<String> = emptySet(),
    /** The new post's text, kept when the composer closes without posting. In memory only. */
    val postDraft: String = "",
    /** The new post's "Contains spoilers" switch, kept with [postDraft]. */
    val postDraftHasSpoilers: Boolean = false,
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
    val isNotFound: Boolean = false
) {
    /**
     * Whether going from the [from] posts to [posts] adds an entry in [enteringPostIds] or removes
     * one in [leavingPostIds]: the reader's own add or remove, which animates. Loads, refreshes,
     * paging and edits in place never do.
     */
    fun animatesBoardChange(from: List<BoardPostInfo>): Boolean {
        if (from === posts) return false
        val before = from.mapTo(HashSet()) { it.id }
        val after = posts.mapTo(HashSet()) { it.id }
        return enteringPostIds.any { it in after && it !in before } ||
            leavingPostIds.any { it in before && it !in after }
    }
}

/** The Discussion screen's modals: a bottom sheet or a confirmation dialog. At most one is open at a time. */
sealed class DiscussionDetailsModal

/** Bottom sheets on the Discussion screen. */
sealed class DiscussionDetailsSheet : DiscussionDetailsModal() {
    data object EditDiscussion : DiscussionDetailsSheet()
    data object Roster : DiscussionDetailsSheet()
    /** The composer, writing a new Board post. */
    data object ComposePost : DiscussionDetailsSheet()
    /** The composer, editing the member's own Board post [postId]. */
    data class EditPost(val postId: String) : DiscussionDetailsSheet()
}

/** Confirmation dialogs on the Discussion screen. */
sealed class DiscussionDetailsDialog : DiscussionDetailsModal() {
    data object DeleteDiscussion : DiscussionDetailsDialog()
    /** "Delete this post?" for the Board post [postId]. */
    data class DeletePost(val postId: String) : DiscussionDetailsDialog()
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

/** UI model for the Discussion screen's header. */
data class DiscussionHeaderInfo(
    val discussionId: String,
    val title: String,
    val formattedDate: String,
    val rawDate: LocalDateTime,
    val location: String?,
    val bookTitle: String,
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

/** UI model for one Board entry: a written post or a Ready notice. */
data class BoardPostInfo(
    val id: String,
    val kind: BoardPostKind,
    val author: BoardAuthorInfo,
    /** The post's text; null for Ready entries. */
    val content: String?,
    val hasSpoilers: Boolean,
    /** When it was added, for [postTimeLabel]; null when the server's time couldn't be read. */
    val createdAtEpochMillis: Long?,
    /** Changed after posting: the sub line adds "edited". */
    val isEdited: Boolean,
    /** Added by the member: a Ready entry reads "You are ready…". */
    val isMine: Boolean,
    /** Edit in the overflow menu: the member's own written posts. */
    val canEdit: Boolean,
    /** Delete in the overflow menu: own written posts, and everyone's for owners and admins. */
    val canDelete: Boolean
)

/** The member behind a Board entry, or the member writing one. */
data class BoardAuthorInfo(
    val memberId: String,
    val name: String,
    val handle: String?,
    val avatarUrl: String?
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

/**
 * A Board entry's time (design-system/docs/posts.md § Time): "Just now" under a minute, then "5m",
 * "3h", "Yesterday", then the date ("Dec 4"), with the year once it's not the current year.
 */
fun postTimeLabel(createdAtEpochMillis: Long, nowEpochMillis: Long): String =
    savedAgeLabel(createdAtEpochMillis, nowEpochMillis).replaceFirstChar { it.uppercaseChar() }
