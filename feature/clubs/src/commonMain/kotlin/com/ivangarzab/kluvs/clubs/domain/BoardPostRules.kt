package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostKind
import com.ivangarzab.kluvs.model.Role

/** What a member can do to a Board entry from its overflow menu. */
enum class BoardPostAction {
    EDIT,
    DELETE
}

/**
 * The rules for Board posts (design-system/docs/posts.md): what a post may contain, and who may
 * edit or delete it.
 */
object BoardPostRules {

    /** `component.post.max-length`: counted in UTF-16 units, as the backend counts them. */
    const val MAX_LENGTH = 2_000

    /** Whether [content] can be posted: not empty after trimming, and within [MAX_LENGTH]. */
    fun isValidContent(content: String): Boolean =
        content.isNotBlank() && content.length <= MAX_LENGTH

    /**
     * The overflow actions [post] offers the caller. Their own written posts get Edit and Delete,
     * owners and admins get Delete on other people's posts, and everyone else gets nothing.
     * Ready entries never have any: the Ready toggle controls them.
     *
     * @param myMemberId the caller's member ID, or null while it isn't known
     * @param myRole the caller's role in the post's club, or null while it isn't known
     */
    fun actionsFor(post: BoardPost, myMemberId: String?, myRole: Role?): List<BoardPostAction> = when {
        post.kind != BoardPostKind.POST -> emptyList()
        myMemberId != null && post.author.memberId == myMemberId -> listOf(BoardPostAction.EDIT, BoardPostAction.DELETE)
        myRole == Role.OWNER || myRole == Role.ADMIN -> listOf(BoardPostAction.DELETE)
        else -> emptyList()
    }
}
