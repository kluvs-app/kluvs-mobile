package com.ivangarzab.kluvs.designsystem.components.posts

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.designsystem.R

/**
 * The member behind a Board entry, for [Post], [ReadyEntry] and [ComposerTrigger]. Hollow: no
 * domain types.
 *
 * @param isOwn the signed-in member: the avatar uses the own-user color, and a Ready entry reads
 * "You are ready…".
 */
data class PostAuthor(
    val id: String,
    val name: String,
    val handle: String?,
    val avatarUrl: String?,
    val isOwn: Boolean = false,
)

/** `component.post.clamp-lines`: body lines shown before "Read more". */
internal const val POST_CLAMP_LINES = 6

/** A post's sub line: handle · time · "edited", leaving out what's missing. */
@Composable
internal fun postSubLine(handle: String?, timeLabel: String?, isEdited: Boolean): String =
    listOfNotNull(handle?.let { "@$it" }, timeLabel, stringResource(R.string.ds_post_edited).takeIf { isEdited }).joinToString(" · ")

/** Who a Ready entry is about: "You", or the member's first name. */
@Composable
internal fun PostAuthor.readyName(): String =
    if (isOwn) stringResource(R.string.ds_ready_you) else name.trim().substringBefore(' ')

/** A Ready entry's sentence about [name], in the past tense once the discussion has happened. */
@Composable
internal fun PostAuthor.readySentence(name: String, isPast: Boolean): String = stringResource(
    when {
        isOwn && isPast -> R.string.ds_ready_own_past
        isOwn -> R.string.ds_ready_own
        isPast -> R.string.ds_ready_other_past
        else -> R.string.ds_ready_other
    },
    name
)
