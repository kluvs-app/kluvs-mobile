package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil

// Text the Join screen shows, built here so Android and iOS read the same
// (design-system/docs/screens/join.md). The ViewModel puts the results in JoinState; both
// platforms can also call these directly.

/**
 * The count line under the member row: "12 members" ("1 member"), then " · since 2019" when the
 * club's founding (or creation) year is known.
 */
fun memberCountLine(memberCount: Int, foundedYear: Int?): String {
    val count = if (memberCount == 1) "1 member" else "$memberCount members"
    return if (foundedYear != null) "$count · since $foundedYear" else count
}

/** The next-discussion line of the Now reading card: [dateTime] in Label, [hint] under it in Caption. */
data class NextDiscussionText(
    /** "Today at 7:00 PM", "Tomorrow at 7:00 PM", or "February 12, 2026 at 7:00 PM". */
    val dateTime: String,
    /** "Next discussion" within a day, otherwise "Next discussion · in 5 days". */
    val hint: String
)

/**
 * The next-discussion line for a discussion at [at], seen at [now] (both wall-clock, as
 * discussion dates are everywhere in the app). Dates and times use [FormatDateTimeUseCase], like
 * the club's own screens.
 */
fun nextDiscussionText(
    at: LocalDateTime,
    now: LocalDateTime,
    formatDateTime: FormatDateTimeUseCase = FormatDateTimeUseCase()
): NextDiscussionText {
    val days = now.date.daysUntil(at.date)
    val time = formatDateTime(at, DateTimeFormat.TIME_ONLY)
    return when {
        days <= 0 -> NextDiscussionText("Today at $time", NEXT_DISCUSSION)
        days == 1 -> NextDiscussionText("Tomorrow at $time", NEXT_DISCUSSION)
        else -> NextDiscussionText(formatDateTime(at, DateTimeFormat.FULL), "$NEXT_DISCUSSION · in $days days")
    }
}

/**
 * [code] shortened in the middle for the code line: the first [head] and last [tail] characters
 * around an ellipsis ("9f8c1e2a…eeff"). A code short enough to show whole is left as is.
 */
fun shortenCodeInMiddle(code: String, head: Int = 8, tail: Int = 4): String =
    if (code.length <= head + tail + 1) code else "${code.take(head)}…${code.takeLast(tail)}"

private const val NEXT_DISCUSSION = "Next discussion"
