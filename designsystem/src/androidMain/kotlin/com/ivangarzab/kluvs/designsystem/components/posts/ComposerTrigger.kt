package com.ivangarzab.kluvs.designsystem.components.posts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.components.avatars.Avatar
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * The Composer trigger at the top of a Board (design-system/docs/posts.md § 4): the member's own
 * avatar and "Share a thought about this discussion…" on a card block. Tapping it opens the
 * composer sheet. While a draft exists, it shows the start of the draft in place of the
 * placeholder: one line, truncated with an ellipsis.
 *
 * @param author the member writing, or null while they aren't known (the avatar is left out)
 * @param draft the unposted text kept from the composer; blank shows the placeholder
 */
@Composable
fun ComposerTrigger(
    author: PostAuthor?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    draft: String = "",
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KluvsTheme.colors.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        author?.let {
            Avatar(
                name = it.name,
                avatarUrl = it.avatarUrl,
                size = 24.dp, // avatar md
                memberId = it.id,
                isOwn = true,
            )
        }
        Text(
            text = if (draft.isBlank()) stringResource(R.string.ds_post_composer_prompt) else draft.toDraftLine(),
            style = KluvsTheme.typography.body.medium,
            color = KluvsTheme.colors.placeholder,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The draft on one line: line breaks become spaces, so the ellipsis shows there's more. */
private fun String.toDraftLine(): String = trim().replace(Regex("\\s+"), " ")

@PreviewLightDark
@Composable
private fun Preview_ComposerTrigger() = KluvsTheme {
    var taps by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.background(KluvsTheme.colors.background).padding(20.dp)) {
        ComposerTrigger(
            author = PostAuthor(id = "1", name = "Me", handle = "me", avatarUrl = null, isOwn = true),
            onClick = { taps++ },
        )
        ComposerTrigger(author = null, onClick = { taps++ }, modifier = Modifier.padding(top = 12.dp))
        ComposerTrigger(
            author = PostAuthor(id = "1", name = "Me", handle = "me", avatarUrl = null, isOwn = true),
            onClick = { taps++ },
            modifier = Modifier.padding(top = 12.dp),
            draft = "The desert chapters are the best part of the whole book,\nand here's why.",
        )
    }
}
