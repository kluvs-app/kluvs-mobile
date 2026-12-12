package com.ivangarzab.kluvs.designsystem.components.pills

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * One-shot action rendered as a tiny outlined chip (design-system "Pill Button",
 * `.kluvs-btn-pill` — see design-system/docs/buttons.md), e.g. "Copy Club ID". Grey
 * outline/text by default; flips to green when [success] is true. Hollow — the caller
 * owns the transient timing (e.g. flip [success] on click, revert it after a delay);
 * this component only renders whichever state it's given.
 */
@Composable
fun TriggerPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    success: Boolean = false,
    successText: String = text,
    enabled: Boolean = true,
) {
    val tint = when {
        !enabled -> KluvsTheme.colors.disabled
        success -> KluvsTheme.colors.success
        else -> KluvsTheme.colors.contentMuted
    }
    val borderColor = if (enabled && success) KluvsTheme.colors.success else KluvsTheme.colors.divider
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize() // component.button.pill.touch-target (48) around the 32 pill
            .heightIn(min = 32.dp) // component.button.pill.height
            .clip(RoundedCornerShape(50))
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (success) successText else text,
            // component.button.pill.font-*: 12px, medium, +0.04em
            style = KluvsTheme.typography.finePrint.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.04.em),
            color = tint,
        )
    }
}

@PreviewLightDark
@Composable
private fun Preview_TriggerPill() = KluvsTheme {
    var success by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TriggerPill(text = "Copy Club ID", onClick = { success = true }, success = success, successText = "Copied!")
        TriggerPill(text = "Copy Club ID", onClick = {}, enabled = false)
    }
}
