package com.ivangarzab.kluvs.designsystem.components.text

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

// design-system tokens.json § component.post.clamp-lines
private const val CLAMP_LINES = 6

/**
 * Long text in Body M with its line breaks kept, cut at [CLAMP_LINES] lines with "Read more"
 * under it until [isExpanded]. Shorter text shows whole. There is no "Read less"
 * (design-system/docs/posts.md § 1, Long posts).
 */
@Composable
fun ClampedText(
    text: String,
    isExpanded: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isClamped by remember(text) { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = text,
            style = KluvsTheme.typography.body.medium,
            color = KluvsTheme.colors.content,
            maxLines = if (isExpanded) Int.MAX_VALUE else CLAMP_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!isExpanded) isClamped = it.hasVisualOverflow },
        )
        if (isClamped && !isExpanded) {
            Text(
                text = stringResource(R.string.ds_read_more),
                style = KluvsTheme.typography.label,
                color = KluvsTheme.colors.labelVariant,
                modifier = Modifier.clickable(role = Role.Button, onClick = onExpand),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_ClampedText() = KluvsTheme {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.background(KluvsTheme.colors.background).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ClampedText(
            text = List(10) { "Line ${it + 1} of a long text about Arrakis." }.joinToString("\n"),
            isExpanded = expanded,
            onExpand = { expanded = true },
        )
        ClampedText(text = "The desert chapters are the best part.", isExpanded = false, onExpand = {})
    }
}
