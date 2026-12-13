package com.ivangarzab.kluvs.designsystem.components.pills

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Circular icon toggle (design-system "Pill" family), e.g. a like/favorite button — binary
 * checked/unchecked, not a multi-option selector, so unlike [com.ivangarzab.kluvs.designsystem.components.controls.ToggleControl]
 * there's no generic option list here. Copper border/tint when [checked], grey otherwise.
 * Extracted from a private, single-caller `LikeToggle` in `BookDetailActions`.
 */
@Composable
fun TogglePill(
    checked: Boolean,
    onToggle: () -> Unit,
    iconChecked: IconType,
    iconUnchecked: IconType,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tint = when {
        !enabled -> KluvsTheme.colors.disabled
        checked -> KluvsTheme.colors.accent
        else -> KluvsTheme.colors.contentMuted
    }
    val borderColor = if (enabled && checked) KluvsTheme.colors.accent else KluvsTheme.colors.divider

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize() // component.toggle-pill.touch-target (48) around the 36 circle
            .size(36.dp)
            .clip(CircleShape)
            .border(1.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            type = if (checked) iconChecked else iconUnchecked,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * The labelled form of [TogglePill] (design-system/docs/buttons.md § Pills), e.g. "I'm ready" /
 * "Ready" on a Board. Grey border and [label] when off; copper border, a leading check and
 * [checkedLabel] when on. It's as wide as its widest state, so it never changes width when it
 * switches. A disabled pill keeps its value, in grey.
 */
@Composable
fun TogglePill(
    checked: Boolean,
    onToggle: () -> Unit,
    label: String,
    checkedLabel: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tint = when {
        !enabled -> KluvsTheme.colors.disabled
        checked -> KluvsTheme.colors.accent
        else -> KluvsTheme.colors.contentMuted
    }
    val borderColor = when {
        !enabled -> KluvsTheme.colors.divider
        checked -> KluvsTheme.colors.accent
        else -> KluvsTheme.colors.divider
    }

    Box(
        // component.button.pill.touch-target (48) around the 32 pill
        modifier = modifier
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() }),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 32.dp) // component.button.pill.height
                .clip(RoundedCornerShape(50))
                .border(1.dp, borderColor, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            PillLabels(active = checked, label = label, activeLabel = checkedLabel, tint = tint)
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_TogglePill_Labelled() = KluvsTheme {
    var ready by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TogglePill(checked = ready, onToggle = { ready = !ready }, label = "I'm ready", checkedLabel = "Ready")
        TogglePill(checked = true, onToggle = { ready = !ready }, label = "I'm ready", checkedLabel = "Ready", enabled = false)
    }
}

@PreviewLightDark
@Composable
private fun Preview_TogglePill() = KluvsTheme {
    var checked by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TogglePill(
            checked = checked,
            onToggle = { checked = !checked },
            iconChecked = IconType.Like,
            iconUnchecked = IconType.LikeOutlined,
            contentDescription = "Like",
        )
        TogglePill(
            checked = true,
            onToggle = {},
            iconChecked = IconType.Like,
            iconUnchecked = IconType.LikeOutlined,
            contentDescription = "Like",
            enabled = false,
        )
    }
}
