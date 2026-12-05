package com.ivangarzab.kluvs.model

import kotlinx.datetime.LocalDateTime

/**
 * Domain model for one entry on a discussion's Board: a member's written post, or the notice
 * their "I'm ready" toggle adds.
 */
data class BoardPost(

    val id: String,

    val clubId: String,

    /** The discussion this entry belongs to. Null is reserved for future club-level posts. **/
    val discussionId: String?,

    val kind: BoardPostKind,

    /** The post's text. Null for [BoardPostKind.READY] entries. **/
    val content: String?,

    /** Set by the author: readers see the content only after they reveal it. **/
    val hasSpoilers: Boolean,

    val author: BoardPostAuthor,

    /** When the entry was added, in UTC. **/
    val createdAt: LocalDateTime?,

    /** When the author last edited the post, in UTC, or null if never edited. **/
    val editedAt: LocalDateTime?
)

/**
 * What a Board entry is. Entries of a kind this app version doesn't know are dropped before they
 * get here, so newer kinds never show up in older apps.
 */
enum class BoardPostKind {
    /** Written by a member. **/
    POST,

    /** The member marked themselves ready for the discussion. **/
    READY
}

/**
 * The member who added a Board entry.
 */
data class BoardPostAuthor(

    val memberId: String,

    val name: String,

    val handle: String,

    val avatarPath: String?
)

/**
 * One page of a discussion's Board, newest first.
 */
data class BoardFeedPage(

    val posts: List<BoardPost>,

    /** Pass to the next request to get the page after this one; null on the last page. **/
    val nextCursor: String?,

    /** Whether the caller has a Ready entry on this discussion, whichever page it's on. **/
    val myReady: Boolean
)
