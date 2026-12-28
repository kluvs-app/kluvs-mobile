package com.ivangarzab.kluvs.designsystem.components.posts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.components.avatars.Avatar
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenu
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenuItem
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

// design-system tokens.json § component.post
private val POST_AVATAR_SIZE = 40.dp
private val POST_GAP = 12.dp
private val POST_PADDING_V = 16.dp

/**
 * A member's post on a Board (design-system/docs/posts.md § 1): the author's avatar, then their
 * name, the sub line (handle · time · "edited") and the body. A body over
 * [POST_CLAMP_LINES] lines collapses with "Read more", which expands it in place for good.
 *
 * A post flagged [hasSpoilers] shows the [SpoilerCover] in place of its body until
 * [isSpoilerRevealed]; the name row stays visible either way.
 *
 * @param timeLabel the post's age, e.g. "5m", or null to leave it out
 * @param menuItems the overflow menu's actions; empty for no overflow at all
 */
@Composable
fun Post(
    author: PostAuthor,
    body: String,
    timeLabel: String?,
    isEdited: Boolean,
    modifier: Modifier = Modifier,
    hasSpoilers: Boolean = false,
    isSpoilerRevealed: Boolean = false,
    onRevealSpoiler: () -> Unit = {},
    onHideSpoiler: () -> Unit = {},
    isExpanded: Boolean = false,
    onExpand: () -> Unit = {},
    menuItems: List<ActionMenuItem> = emptyList(),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = POST_PADDING_V),
        horizontalArrangement = Arrangement.spacedBy(POST_GAP),
    ) {
        Avatar(
            name = author.name,
            avatarUrl = author.avatarUrl,
            size = POST_AVATAR_SIZE,
            memberId = author.id,
            isOwn = author.isOwn,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = author.name,
                        style = KluvsTheme.typography.label,
                        color = KluvsTheme.colors.content,
                    )
                    val subLine = postSubLine(author.handle, timeLabel, isEdited)
                    if (subLine.isNotEmpty()) {
                        Text(
                            text = subLine,
                            style = KluvsTheme.typography.caption,
                            color = KluvsTheme.colors.contentMuted,
                        )
                    }
                }
                if (menuItems.isNotEmpty()) {
                    ActionMenu(items = menuItems, contentDescription = stringResource(R.string.ds_post_options))
                }
            }

            when {
                hasSpoilers && !isSpoilerRevealed -> SpoilerCover(onReveal = onRevealSpoiler)
                hasSpoilers -> RevealedSpoiler(onHide = onHideSpoiler) {
                    PostBody(body = body, isExpanded = isExpanded, onExpand = onExpand)
                }
                else -> PostBody(body = body, isExpanded = isExpanded, onExpand = onExpand)
            }
        }
    }
}

/** The body in Body M with its line breaks kept, clamped with "Read more" until [isExpanded]. */
@Composable
private fun PostBody(body: String, isExpanded: Boolean, onExpand: () -> Unit) {
    var isClamped by remember(body) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = body,
            style = KluvsTheme.typography.body.medium,
            color = KluvsTheme.colors.content,
            maxLines = if (isExpanded) Int.MAX_VALUE else POST_CLAMP_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!isExpanded) isClamped = it.hasVisualOverflow },
        )
        if (isClamped && !isExpanded) {
            Text(
                text = stringResource(R.string.ds_post_read_more),
                style = KluvsTheme.typography.label,
                color = KluvsTheme.colors.labelVariant,
                modifier = Modifier.clickable(role = Role.Button, onClick = onExpand),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_Post() = KluvsTheme {
    var revealed by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val ana = PostAuthor(id = "2", name = "Ana Ruiz", handle = "ana", avatarUrl = null)
    Column(modifier = Modifier.background(KluvsTheme.colors.background).padding(horizontal = 20.dp)) {
        Post(
            author = PostAuthor(id = "1", name = "Me", handle = "me", avatarUrl = null, isOwn = true),
            body = "The desert chapters are the best part.",
            timeLabel = "5m",
            isEdited = true,
            menuItems = listOf(
                ActionMenuItem("Edit", onClick = { expanded = false }),
                ActionMenuItem("Delete", onClick = { expanded = false }, isDestructive = true),
            ),
        )
        HorizontalDivider(color = KluvsTheme.colors.divider)
        Post(
            author = ana,
            body = List(10) { "Line ${it + 1} of a long post about Arrakis." }.joinToString("\n"),
            timeLabel = "3h",
            isEdited = false,
            isExpanded = expanded,
            onExpand = { expanded = true },
        )
        HorizontalDivider(color = KluvsTheme.colors.divider)
        Post(
            author = ana,
            body = "Paul drinks the Water of Life.",
            timeLabel = "Yesterday",
            isEdited = false,
            hasSpoilers = true,
            isSpoilerRevealed = revealed,
            onRevealSpoiler = { revealed = true },
            onHideSpoiler = { revealed = false },
        )
    }
}
