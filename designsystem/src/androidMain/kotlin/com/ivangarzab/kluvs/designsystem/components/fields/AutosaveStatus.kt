package com.ivangarzab.kluvs.designsystem.components.fields

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * The autosave status line under a field with no Save button: Fine print, right-aligned,
 * `placeholder` color, or `danger` when a save failed. Renders nothing while [AutosaveStatus.Idle].
 */
@Composable
fun AutosaveStatusLine(status: AutosaveStatus, modifier: Modifier = Modifier) {
    val text = when (status) {
        AutosaveStatus.Idle -> return
        AutosaveStatus.Saving -> stringResource(R.string.ds_autosave_saving)
        is AutosaveStatus.Saved -> stringResource(R.string.ds_autosave_saved_x, status.age)
        AutosaveStatus.Failed -> stringResource(R.string.ds_autosave_failed)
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
