package com.ivangarzab.kluvs.designsystem.components.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/** Hollow tri-state RSVP option — decoupled from the app's `AttendanceStatus` domain enum. */
enum class AttendanceOption { YES, MAYBE, NO }

private val SEGMENTS = listOf(AttendanceOption.YES, AttendanceOption.MAYBE, AttendanceOption.NO)

/**
 * RSVP control for a single discussion: a 3-segment icon pill (yes, maybe, no), tinted by status
 * (design-system/docs/buttons.md § Segmented Control, status-icon variant). Mirrors web's
 * `AttendanceControl`. No segment active means not answered.
 *
 * Hollow — takes a plain [AttendanceOption] instead of the app's `AttendanceStatus` domain type;
 * callers translate at the call site.
 *
 * @param selected the signed-in member's current RSVP, or null if they haven't responded.
 */
@Composable
fun AttendanceControl(
    selected: AttendanceOption?,
    disabled: Boolean,
    onSelect: (AttendanceOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, KluvsTheme.colors.divider, RoundedCornerShape(50)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SEGMENTS.forEachIndexed { index, option ->
            AttendanceSegment(
                option = option,
                isSelected = selected == option,
                disabled = disabled,
                isFirst = index == 0,
                onClick = { onSelect(option) }
            )
        }
    }
}

@Composable
private fun AttendanceSegment(
    option: AttendanceOption,
    isSelected: Boolean,
    disabled: Boolean,
    isFirst: Boolean,
    onClick: () -> Unit
) {
    val (background, tint) = when {
        disabled -> (if (isSelected) KluvsTheme.colors.divider else KluvsTheme.colors.card) to KluvsTheme.colors.disabled
        isSelected && option == AttendanceOption.YES -> KluvsTheme.colors.successSubtle to KluvsTheme.colors.success
        isSelected && option == AttendanceOption.NO -> KluvsTheme.colors.dangerSubtle to KluvsTheme.colors.danger
        isSelected -> KluvsTheme.colors.cardAlt to KluvsTheme.colors.content
        else -> KluvsTheme.colors.card to KluvsTheme.colors.contentMuted
    }

    Row(
        modifier = Modifier
            .size(28.dp)
            .then(
                if (!isFirst) {
                    Modifier.border(
                        width = 1.dp,
                        color = KluvsTheme.colors.divider
                    )
                } else Modifier
            )
            .background(background)
            .clickable(enabled = !disabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (option) {
            AttendanceOption.YES -> Icon(
                type = IconType.Check,
                contentDescription = stringResource(R.string.ds_attendance_rsvp_yes),
                tint = tint,
                modifier = Modifier.size(13.dp)
            )

            AttendanceOption.MAYBE -> Icon(
                type = IconType.Help,
                contentDescription = stringResource(R.string.ds_attendance_rsvp_maybe),
                tint = tint,
                modifier = Modifier.size(13.dp)
            )

            AttendanceOption.NO -> Icon(
                type = IconType.Close,
                contentDescription = stringResource(R.string.ds_attendance_rsvp_no),
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_AttendanceControl() = KluvsTheme {
    var selected by remember { mutableStateOf<AttendanceOption?>(AttendanceOption.YES) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AttendanceControl(
            selected = selected,
            disabled = false,
            onSelect = { selected = if (selected == it) null else it }
        )
        AttendanceControl(selected = AttendanceOption.NO, disabled = true, onSelect = {})
    }
}
