package com.ivangarzab.kluvs.designsystem.components.fields

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Where a self-saving field's save stands (design-system/docs/inputs.md § Autosave status).
 * Hollow — callers translate their own save state into this.
 */
sealed class AutosaveStatus {
    /** Before the first edit: nothing shows. */
    data object Idle : AutosaveStatus()
    data object Saving : AutosaveStatus()
    /** @param age how long ago it saved, aged like post timestamps ("just now", "5m"). */
    data class Saved(val age: String) : AutosaveStatus()
    /** The save failed and retries on its own. */
    data object Failed : AutosaveStatus()
}

/**
 * The autosave status line under a field with no Save button: Fine print, right-aligned,
 * `placeholder` color, or `danger` when a save failed. Renders nothing while [AutosaveStatus.Idle].
 */
@Composable
fun AutosaveStatusLine(status: AutosaveStatus, modifier: Modifier = Modifier) {
    val text = when (status) {
        AutosaveStatus.Idle -> return
        AutosaveStatus.Saving -> "Saving…"
        is AutosaveStatus.Saved -> "Saved · ${status.age}"
        AutosaveStatus.Failed -> "Couldn't save. Trying again…"
    }
    Text(
        text = text,
        style = KluvsTheme.typography.finePrint,
        color = if (status == AutosaveStatus.Failed) KluvsTheme.colors.danger else KluvsTheme.colors.placeholder,
        textAlign = TextAlign.End,
        modifier = modifier.fillMaxWidth(),
    )
}

@PreviewLightDark
@Composable
private fun Preview_AutosaveStatusLine() = KluvsTheme {
    Column(
        modifier = Modifier
            .background(KluvsTheme.colors.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AutosaveStatusLine(AutosaveStatus.Saving)
        AutosaveStatusLine(AutosaveStatus.Saved("just now"))
        AutosaveStatusLine(AutosaveStatus.Failed)
    }
}
