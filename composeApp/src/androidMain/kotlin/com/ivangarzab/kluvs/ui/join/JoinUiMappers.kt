package com.ivangarzab.kluvs.ui.join

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.join.presentation.NextDiscussionInfo
import com.ivangarzab.kluvs.model.InvitePreview
import com.ivangarzab.kluvs.ui.components.toDateTimeText
import com.ivangarzab.kluvs.ui.components.toTimeText

/** "12 members", with " · since 2019" when the club's founding year is known. */
@Composable
internal fun InvitePreview.countLine(): String {
    val members = pluralStringResource(R.plurals.members_x, memberCount, memberCount)
    return foundedYear?.let { stringResource(R.string.join_members_since_x, members, it.toString()) } ?: members
}

/** "Today at 7:00 PM", "Tomorrow at 7:00 PM", or the full date and time. */
@Composable
internal fun NextDiscussionInfo.whenText(): String = when (daysAway) {
    0 -> stringResource(R.string.join_today_at_x, date.time.toTimeText())
    1 -> stringResource(R.string.join_tomorrow_at_x, date.time.toTimeText())
    else -> date.toDateTimeText()
}

/** "Next discussion" within a day, otherwise "Next discussion · in 5 days". */
@Composable
internal fun NextDiscussionInfo.hintText(): String =
    if (daysAway <= 1) stringResource(R.string.join_next_discussion)
    else pluralStringResource(R.plurals.join_next_discussion_in_x, daysAway, daysAway)
