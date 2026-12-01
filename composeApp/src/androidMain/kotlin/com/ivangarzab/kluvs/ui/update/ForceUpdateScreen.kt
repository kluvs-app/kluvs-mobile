package com.ivangarzab.kluvs.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.EmptyState
import com.ivangarzab.kluvs.designsystem.components.buttons.PrimaryButton
import com.ivangarzab.kluvs.designsystem.components.illustrations.IllustrationType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Hard block shown when the installed app is older than the backend supports
 * ([com.ivangarzab.kluvs.app.NavigationState.UpdateRequired]). The only way forward is the store,
 * which [onUpdate] opens as a shared platform effect.
 */
@Composable
fun ForceUpdateScreen(
    modifier: Modifier = Modifier,
    onUpdate: () -> Unit
) {
    EmptyState(
        modifier = modifier.fillMaxSize(),
        heading = stringResource(R.string.force_update_heading),
        body = stringResource(R.string.force_update_body),
        illustration = IllustrationType.FORCE_UPDATE,
        action = {
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.force_update_button),
                onClick = onUpdate
            )
        },
    )
}

@PreviewLightDark
@Composable
private fun Preview_ForceUpdateScreen() = KluvsTheme {
    ForceUpdateScreen(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        onUpdate = { Bark.d("Preview: Update tapped") }
    )
}
