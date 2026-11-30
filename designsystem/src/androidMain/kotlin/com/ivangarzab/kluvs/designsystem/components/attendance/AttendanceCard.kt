package com.ivangarzab.kluvs.designsystem.components.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.avatars.AvatarStack
import com.ivangarzab.kluvs.designsystem.components.avatars.AvatarStackMember
import com.ivangarzab.kluvs.designsystem.components.controls.AttendanceControl
import com.ivangarzab.kluvs.designsystem.components.controls.AttendanceOption
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.feature
import com.ivangarzab.kluvs.designsystem.theme.statusDanger
import com.ivangarzab.kluvs.designsystem.theme.statusDangerSubtle
import com.ivangarzab.kluvs.designsystem.theme.statusSuccess
import com.ivangarzab.kluvs.designsystem.theme.statusSuccessSubtle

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

/**
 * Attendance card (design-system/docs/attendance.md § 1): a Standard card with two rows split by
 * a divider. Row 1 is the member's own answer ("Are you going?" and the [AttendanceControl]); row 2
 * is everyone else's (an Avatar Stack and the counts), and opens the roster.
 *
 * @param attendees everyone who answered; members with no answer have no entry.
 * @param isPast the discussion already happened: row 1 turns read-only and row 2 reads in past tense.
 */
@Composable
fun AttendanceCard(
    selected: AttendanceOption?,
    attendees: List<Attendee>,
    isPast: Boolean,
    onSelect: (AttendanceOption) -> Unit,
    onOpenRoster: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KluvsTheme.colors.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isPast) {
                Text(
                    text = if (selected != null) "You said you'd go" else "You didn't answer",
                    style = KluvsTheme.typography.label,
                    color = KluvsTheme.colors.content,
                    modifier = Modifier.weight(1f),
                )
                selected?.let { AttendanceStatusChip(it) }
            } else {
                Text(
                    text = "Are you going?",
                    style = KluvsTheme.typography.label,
                    color = KluvsTheme.colors.content,
                    modifier = Modifier.weight(1f),
                )
                AttendanceControl(selected = selected, disabled = false, onSelect = onSelect)
            }
        }

        HorizontalDivider(color = KluvsTheme.colors.divider)

        if (attendees.isEmpty()) {
            Text(
                text = if (isPast) "Nobody answered." else "Be the first to answer.",
                style = KluvsTheme.typography.caption.feature(),
                color = KluvsTheme.colors.contentMuted,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRoster)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarStack(
                    members = attendees.stackOrder().map { AvatarStackMember(it.id, it.name, it.avatarUrl) },
                    size = 24.dp, // component.attendance.stack-avatar: md
                    ringColor = KluvsTheme.colors.card,
                )
                Spacer(Modifier.width(8.dp))
                AttendanceCountText(attendees = attendees, isPast = isPast, modifier = Modifier.weight(1f))
                Icon(
                    type = IconType.ChevronRight,
                    contentDescription = "See who's coming",
                    tint = KluvsTheme.colors.contentMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** The member first when they've answered, then Going, Maybe, Not going. */
private fun List<Attendee>.stackOrder(): List<Attendee> =
    sortedWith(compareByDescending<Attendee> { it.isOwn }.thenBy { it.option.ordinal })

/** "**5 going** · 2 maybe", or "**5 said yes** · 2 maybe" once past. Zero counts are left out. */
@Composable
private fun AttendanceCountText(attendees: List<Attendee>, isPast: Boolean, modifier: Modifier = Modifier) {
    val going = attendees.count { it.option == AttendanceOption.YES }
    val maybe = attendees.count { it.option == AttendanceOption.MAYBE }
    val notGoing = attendees.count { it.option == AttendanceOption.NO }
    val rest = listOfNotNull(
        maybe.takeIf { it > 0 }?.let { "$it maybe" },
        notGoing.takeIf { it > 0 }?.let { if (isPast) "$it said no" else "$it not going" },
    )
    val text = buildAnnotatedString {
        if (going > 0) {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = KluvsTheme.colors.labelVariant)) {
                append(if (isPast) "$going said yes" else "$going going")
            }
            if (rest.isNotEmpty()) append(" · ")
        }
        append(rest.joinToString(" · "))
    }
    Text(
        text = text,
        style = KluvsTheme.typography.caption,
        color = KluvsTheme.colors.contentMuted,
        modifier = modifier,
    )
}

/** Read-only answer chip for a past discussion, tinted like the matching RSVP segment. */
@Composable
private fun AttendanceStatusChip(option: AttendanceOption) {
    val (background, tint) = attendanceTint(option)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp)) // radius.chip
            .background(background)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = when (option) {
                AttendanceOption.YES -> "Yes"
                AttendanceOption.MAYBE -> "Maybe"
                AttendanceOption.NO -> "No"
            },
            style = KluvsTheme.typography.label,
            color = tint,
        )
    }
}

/** Active segment colors from design-system/docs/buttons.md § Status-icon variant. */
@Composable
internal fun attendanceTint(option: AttendanceOption): Pair<Color, Color> = when (option) {
    AttendanceOption.YES -> statusSuccessSubtle to statusSuccess
    AttendanceOption.MAYBE -> KluvsTheme.colors.cardAlt to KluvsTheme.colors.content
    AttendanceOption.NO -> statusDangerSubtle to statusDanger
}

@PreviewLightDark
@Composable
private fun Preview_AttendanceCard() = KluvsTheme {
    var selected by remember { mutableStateOf<AttendanceOption?>(AttendanceOption.YES) }
    val others = listOf(
        Attendee("2", "Ana Ruiz", "ana", null, AttendanceOption.YES, isOwn = false),
        Attendee("3", "Ben Ko", "ben", null, AttendanceOption.MAYBE, isOwn = false),
    )
    val attendees = others + listOfNotNull(selected?.let { Attendee("1", "Me", "me", null, it, isOwn = true) })
    Column(
        modifier = Modifier
            .background(KluvsTheme.colors.background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AttendanceCard(
            selected = selected,
            attendees = attendees,
            isPast = false,
            onSelect = { selected = if (selected == it) null else it },
            onOpenRoster = {},
        )
        AttendanceCard(selected = null, attendees = emptyList(), isPast = false, onSelect = {}, onOpenRoster = {})
        AttendanceCard(selected = null, attendees = emptyList(), isPast = true, onSelect = {}, onOpenRoster = {})
        AttendanceCard(selected = AttendanceOption.YES, attendees = attendees, isPast = true, onSelect = {}, onOpenRoster = {})
    }
}
