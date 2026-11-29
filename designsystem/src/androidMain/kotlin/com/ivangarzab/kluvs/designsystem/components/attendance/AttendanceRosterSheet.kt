@file:OptIn(ExperimentalMaterial3Api::class)

package com.ivangarzab.kluvs.designsystem.components.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.avatars.Avatar
import com.ivangarzab.kluvs.designsystem.components.controls.AttendanceOption
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Attendance roster (design-system/docs/attendance.md § 2): everyone who answered, grouped into
 * Going, Maybe and Not going, in a bottom sheet titled "Attendance · N". It scrolls inside itself,
 * has no actions, and closes by dragging the sheet down ([onDismiss]).
 */
@Composable
fun AttendanceRosterSheet(
    attendees: List<Attendee>,
    onDismiss: () -> Unit,
) {
    BottomSheet(header = "Attendance · ${attendees.size}", onDismiss = onDismiss) {
        AttendanceRoster(attendees = attendees, modifier = Modifier.verticalScroll(rememberScrollState()))
    }
}

/** The roster's grouped list, without the sheet around it. */
@Composable
private fun AttendanceRoster(attendees: List<Attendee>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        AttendanceOption.entries.forEach { option ->
            // The member first in their group, then the rest by name. Empty groups are left out.
            val group = attendees
                .filter { it.option == option }
                .sortedWith(compareByDescending<Attendee> { it.isOwn }.thenBy { it.name.lowercase() })
            if (group.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${option.groupLabel()} · ${group.size}".uppercase(),
                        style = KluvsTheme.typography.eyebrow,
                        color = KluvsTheme.colors.contentMuted,
                    )
                    group.forEach { RosterRow(it) }
                }
            }
        }
    }
}

private fun AttendanceOption.groupLabel(): String = when (this) {
    AttendanceOption.YES -> "Going"
    AttendanceOption.MAYBE -> "Maybe"
    AttendanceOption.NO -> "Not going"
}

/** Member Row (design-system/docs/members.md § 1) without the role eyebrow. */
@Composable
private fun RosterRow(attendee: Attendee) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            name = attendee.name,
            avatarUrl = attendee.avatarUrl,
            size = 40.dp, // component.attendance.roster-avatar: lg
            memberId = attendee.id,
            isOwn = attendee.isOwn,
        )
        Column {
            Text(
                text = if (attendee.isOwn) "${attendee.name} (you)" else attendee.name,
                style = KluvsTheme.typography.label,
                color = KluvsTheme.colors.content,
            )
            attendee.handle?.let { handle ->
                Text(
                    text = "@$handle",
                    style = KluvsTheme.typography.finePrint,
                    color = KluvsTheme.colors.contentMuted,
                )
            }
        }
    }
}

/**
 * [BottomSheet] renders blank in static previews, so this shows the roster on the sheet's
 * container color instead.
 */
@PreviewLightDark
@Composable
private fun Preview_AttendanceRoster() = KluvsTheme {
    AttendanceRoster(
        modifier = Modifier
            .background(KluvsTheme.colors.bar)
            .padding(24.dp),
        attendees = listOf(
            Attendee("1", "Me", "me", null, AttendanceOption.YES, isOwn = true),
            Attendee("2", "Ana Ruiz", "ana", null, AttendanceOption.YES, isOwn = false),
            Attendee("3", "Ben Ko", null, null, AttendanceOption.MAYBE, isOwn = false),
            Attendee("4", "Cleo Park", "cleo", null, AttendanceOption.NO, isOwn = false),
        ),
    )
}
