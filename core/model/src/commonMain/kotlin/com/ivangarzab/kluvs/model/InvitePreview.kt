package com.ivangarzab.kluvs.model

import kotlinx.datetime.LocalDateTime

/**
 * The public summary of the club behind an invite, shown before joining it (`GET /join`).
 *
 * The preview needs no sign-in, so members appear only as initials, never names or avatars.
 */
data class InvitePreview(

    val id: String,

    val name: String,

    /** Total number of members. Can exceed the size of [memberInitials]. */
    val memberCount: Int,

    /** Up to 50 members' initials, in join order. */
    val memberInitials: List<String>,

    /** The book of the club's active session, or null when the club is between books. */
    val currentBook: InviteBook?,

    /**
     * The earliest upcoming discussion of the active session, or null when there's none. Parsed
     * the same way as [Discussion.date], so it reads the same as on the club's own screens.
     */
    val nextDiscussionAt: LocalDateTime?,

    /** Year the club was founded, falling back to the year it was created; null if neither is known. */
    val foundedYear: Int?
)

/** The book a previewed club is reading. */
data class InviteBook(

    val title: String,

    /** Null when the book has no author: the author line is left out. */
    val author: String?,

    /** Cover image URL, or null when the book has no cover. */
    val imageUrl: String?
)
