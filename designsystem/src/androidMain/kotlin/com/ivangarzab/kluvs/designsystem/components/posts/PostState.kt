package com.ivangarzab.kluvs.designsystem.components.posts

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
internal fun postSubLine(handle: String?, timeLabel: String?, isEdited: Boolean): String =
    listOfNotNull(handle?.let { "@$it" }, timeLabel, "edited".takeIf { isEdited }).joinToString(" · ")

/**
 * A Ready entry's sentence, split around the name: "{First name}" + " is ready for this
 * discussion", "You" + " are ready…", and the past tense once the discussion has happened.
 */
internal fun readyEntryText(author: PostAuthor, isPast: Boolean): Pair<String, String> {
    val name = if (author.isOwn) "You" else author.name.trim().substringBefore(' ')
    val verb = when {
        author.isOwn && isPast -> "were"
        author.isOwn -> "are"
        isPast -> "was"
        else -> "is"
    }
    return name to " $verb ready for this discussion"
}
