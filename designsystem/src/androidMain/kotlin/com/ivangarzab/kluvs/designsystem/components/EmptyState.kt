package com.ivangarzab.kluvs.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.buttons.OutlinedButton
import com.ivangarzab.kluvs.designsystem.components.illustrations.Illustration
import com.ivangarzab.kluvs.designsystem.components.illustrations.IllustrationType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.feature

private val BODY_MAX_WIDTH = 240.dp

/**
 * The reusable "nothing here" / "couldn't load this" state — design-system/docs/states.md
 * § Empty State and docs/illustrations.md. The [illustration] sits on top, with heading, body
 * and the optional [action] centered below it. Leave [illustration] null for the text-only
 * variant (search no-results). [action] is left null for states with no real next step rather
 * than filled with a button that goes nowhere useful.
 *
 * Sizing is the caller's job via [modifier]: fillMaxSize() for a full-screen state, a bounded
 * height for a section-level one. The content scrolls when that height is too short for it
 * (landscape, or a tab with content above), so the action stays reachable.
 *
 * @param isInline a state inside one section, with other content above it (e.g. an empty Board):
 * the illustration uses its inline size, and the state takes only the height it needs, so it can
 * sit in a scrolling list.
 */
@Composable
fun EmptyState(
    heading: String,
    body: String,
    modifier: Modifier = Modifier,
    illustration: IllustrationType? = null,
    action: @Composable (() -> Unit)? = null,
    isInline: Boolean = false,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isInline) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(horizontal = 40.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (illustration != null) {
                Illustration(type = illustration, isInline = isInline)
                Spacer(modifier = Modifier.height(8.dp))
            }

            Text(
                text = heading,
                style = KluvsTheme.typography.title.large.feature(),
                color = KluvsTheme.colors.labelVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                modifier = Modifier.widthIn(max = BODY_MAX_WIDTH),
                text = body,
                style = KluvsTheme.typography.body.medium,
                color = KluvsTheme.colors.contentMuted,
                textAlign = TextAlign.Center,
            )

            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_EmptyState_NoAction() = KluvsTheme {
    EmptyState(
        modifier = Modifier.fillMaxSize().background(KluvsTheme.colors.background),
        heading = "Nothing shelved yet.",
        body = "Search for a book and add it to Want to Read, Read, or Not Finished.",
        illustration = IllustrationType.EMPTY_SHELF,
    )
}

@PreviewLightDark
@Composable
private fun Preview_EmptyState_WithAction() = KluvsTheme {
    EmptyState(
        modifier = Modifier.fillMaxSize().background(KluvsTheme.colors.background),
        heading = "No clubs yet.",
        body = "Join a club or start your own to get things going.",
        illustration = IllustrationType.EMPTY_CLUBS,
        action = { OutlinedButton(text = "Join with a code", onClick = {}) },
    )
}

@PreviewLightDark
@Composable
private fun Preview_EmptyState_TextOnly() = KluvsTheme {
    EmptyState(
        modifier = Modifier.fillMaxSize().background(KluvsTheme.colors.background),
        heading = "No matches.",
        body = "We couldn't find any books for \"hobbbit\".",
    )
}
