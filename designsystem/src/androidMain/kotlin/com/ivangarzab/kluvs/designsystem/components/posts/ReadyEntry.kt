package com.ivangarzab.kluvs.designsystem.components.posts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.avatars.Avatar
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

// design-system tokens.json § component.ready-entry
private val READY_AVATAR_SIZE = 24.dp
private val READY_PADDING_V = 12.dp
private val READY_CHECK_SIZE = 16.dp

/**
 * The one-line notice a member's "I'm ready" toggle adds to a Board (design-system/docs/posts.md
 * § 3): avatar, "{First name} is ready for this discussion" ("You are ready…" for the member's
 * own), a success check and the time. Lighter than a post on purpose, and never has an overflow
 * menu. [isPast] switches it to past tense ("was ready" / "You were ready").
 */
@Composable
fun ReadyEntry(
    author: PostAuthor,
    timeLabel: String?,
    isPast: Boolean,
    modifier: Modifier = Modifier,
) {
    val name = author.readyName()
    val sentence = author.readySentence(name, isPast)
    val caption = KluvsTheme.typography.caption
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = READY_PADDING_V),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            name = author.name,
            avatarUrl = author.avatarUrl,
            size = READY_AVATAR_SIZE,
            memberId = author.id,
            isOwn = author.isOwn,
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildAnnotatedString {
                    // The name can sit anywhere in a translated sentence
                    val italic = SpanStyle(fontStyle = FontStyle.Italic)
                    withStyle(italic) { append(sentence.substringBefore(name)) }
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = KluvsTheme.colors.labelVariant)) {
                        append(name)
                    }
                    withStyle(italic) { append(sentence.substringAfter(name)) }
                },
                style = caption,
                color = KluvsTheme.colors.contentMuted,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                type = IconType.Check,
                contentDescription = null,
                tint = KluvsTheme.colors.success,
                modifier = Modifier.size(READY_CHECK_SIZE),
            )
        }
        timeLabel?.let {
            Text(text = it, style = KluvsTheme.typography.finePrint, color = KluvsTheme.colors.placeholder)
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_ReadyEntry() = KluvsTheme {
    Column(modifier = Modifier.background(KluvsTheme.colors.background).padding(horizontal = 20.dp)) {
        ReadyEntry(PostAuthor("2", "Ana Ruiz", "ana", null), timeLabel = "2h", isPast = false)
        ReadyEntry(PostAuthor("1", "Me", "me", null, isOwn = true), timeLabel = "Just now", isPast = false)
        ReadyEntry(PostAuthor("3", "Ben Ko", "ben", null), timeLabel = "Dec 4", isPast = true)
    }
}
