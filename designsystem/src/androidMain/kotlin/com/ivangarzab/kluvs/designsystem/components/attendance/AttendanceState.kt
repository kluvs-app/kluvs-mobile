package com.ivangarzab.kluvs.designsystem.components.attendance

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.components.controls.AttendanceOption

/**
 * One member's answer, for [AttendanceCard] and [AttendanceRosterSheet]. Hollow: no domain types.
 *
 * @param isOwn the signed-in member: listed first, marked "(you)" in the roster.
 */
data class Attendee(
    val id: String,
    val name: String,
    val handle: String?,
    val avatarUrl: String?,
    val option: AttendanceOption,
    val isOwn: Boolean,
)

/** The member first when they've answered, then Going, Maybe, Not going. */
internal fun List<Attendee>.stackOrder(): List<Attendee> =
    sortedWith(compareByDescending<Attendee> { it.isOwn }.thenBy { it.option.ordinal })

/** A roster group's heading. */
@Composable
internal fun AttendanceOption.groupLabel(): String = when (this) {
    AttendanceOption.YES -> stringResource(R.string.ds_attendance_group_going)
    AttendanceOption.MAYBE -> stringResource(R.string.ds_attendance_group_maybe)
    AttendanceOption.NO -> stringResource(R.string.ds_attendance_group_not_going)
}
