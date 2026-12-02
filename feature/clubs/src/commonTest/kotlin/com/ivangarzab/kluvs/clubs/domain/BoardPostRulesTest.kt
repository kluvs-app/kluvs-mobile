package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostAuthor
import com.ivangarzab.kluvs.model.BoardPostKind
import com.ivangarzab.kluvs.model.Role
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardPostRulesTest {

    private fun post(authorId: String, kind: BoardPostKind = BoardPostKind.POST) = BoardPost(
        id = "p1",
        clubId = "club-1",
        discussionId = "d1",
        kind = kind,
        content = if (kind == BoardPostKind.POST) "Text" else null,
        hasSpoilers = false,
        author = BoardPostAuthor(memberId = authorId, name = "Ana", handle = "ana", avatarPath = null),
        createdAt = null,
        editedAt = null
    )

    @Test
    fun `content must not be blank`() {
        assertFalse(BoardPostRules.isValidContent(""))
        assertFalse(BoardPostRules.isValidContent("  \n "))
        assertTrue(BoardPostRules.isValidContent(" a "))
    }

    @Test
    fun `content may be up to the max length`() {
        assertTrue(BoardPostRules.isValidContent("a".repeat(BoardPostRules.MAX_LENGTH)))
        assertFalse(BoardPostRules.isValidContent("a".repeat(BoardPostRules.MAX_LENGTH + 1)))
    }

    @Test
    fun `the author can edit and delete their own post whatever their role`() {
        assertEquals(listOf(BoardPostAction.EDIT, BoardPostAction.DELETE), BoardPostRules.actionsFor(post("m1"), "m1", Role.MEMBER))
        assertEquals(listOf(BoardPostAction.EDIT, BoardPostAction.DELETE), BoardPostRules.actionsFor(post("m1"), "m1", Role.OWNER))
    }

    @Test
    fun `owners and admins can only delete other members posts`() {
        assertEquals(listOf(BoardPostAction.DELETE), BoardPostRules.actionsFor(post("m2"), "m1", Role.OWNER))
        assertEquals(listOf(BoardPostAction.DELETE), BoardPostRules.actionsFor(post("m2"), "m1", Role.ADMIN))
    }

    @Test
    fun `members get nothing on other members posts`() {
        assertTrue(BoardPostRules.actionsFor(post("m2"), "m1", Role.MEMBER).isEmpty())
        assertTrue(BoardPostRules.actionsFor(post("m2"), null, null).isEmpty())
    }

    @Test
    fun `Ready entries never have actions`() {
        assertTrue(BoardPostRules.actionsFor(post("m1", BoardPostKind.READY), "m1", Role.OWNER).isEmpty())
        assertTrue(BoardPostRules.actionsFor(post("m2", BoardPostKind.READY), "m1", Role.OWNER).isEmpty())
    }
}
