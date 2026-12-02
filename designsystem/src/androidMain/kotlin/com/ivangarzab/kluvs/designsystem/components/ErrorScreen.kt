package com.ivangarzab.kluvs.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.ivangarzab.kluvs.designsystem.components.buttons.PrimaryButton
import com.ivangarzab.kluvs.designsystem.components.illustrations.IllustrationType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Full-screen "couldn't load this" state — [EmptyState] with the error illustration and a Retry
 * action. A failure with no connection gets its own illustration ([isNoConnection]).
 * [isInline] makes it a section-level error (design-system/docs/states.md § 2): the same layout at
 * the inline illustration size, in place of one section's content.
 */
@Composable
fun ErrorScreen(
    modifier: Modifier = Modifier,
    message: String,
    isNoConnection: Boolean = false,
    isInline: Boolean = false,
    onRetry: () -> Unit
) {
    EmptyState(
        modifier = if (isInline) modifier.fillMaxWidth() else modifier.fillMaxSize(),
        isInline = isInline,
        heading = "Something went wrong.",
        body = message,
        illustration = if (isNoConnection) IllustrationType.CONNECTION_ERROR else IllustrationType.ERROR,
        action = { PrimaryButton(text = "Retry", onClick = onRetry) },
    )
}

@PreviewLightDark
@Composable
private fun Preview_ErrorScreen() = KluvsTheme {
    ErrorScreen(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        message = "Something went wrong. Please try again.",
        onRetry = { }
    )
}

@PreviewLightDark
@Composable
private fun Preview_ErrorScreen_NoConnection() = KluvsTheme {
    ErrorScreen(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        message = "Check your connection and try again.",
        isNoConnection = true,
        onRetry = { }
    )
}
