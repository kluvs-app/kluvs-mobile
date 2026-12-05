package com.ivangarzab.kluvs.presentation.join

import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.ClubPreview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JoinFormStateTest {

    private val preview = ClubPreview(id = "club-1", name = "Sci-Fi Club")

    @Test
    fun `canPreview needs a code and no preview loading`() {
        assertFalse(JoinFormState(tokenInput = "  ").canPreview)
        assertTrue(JoinFormState(tokenInput = "abc").canPreview)
        assertFalse(JoinFormState(tokenInput = "abc", isLoadingPreview = true).canPreview)
    }

    @Test
    fun `canJoin needs a preview and no join running`() {
        assertFalse(JoinFormState(tokenInput = "abc").canJoin)
        assertTrue(JoinFormState(tokenInput = "abc", preview = preview).canJoin)
        assertFalse(JoinFormState(tokenInput = "abc", preview = preview, isJoining = true).canJoin)
    }

    @Test
    fun `withTokenInput clears the old code's preview`() {
        val form = JoinFormState(tokenInput = "abc", preview = preview, previewError = "x")
            .withTokenInput("abcd")

        assertEquals("abcd", form.tokenInput)
        assertNull(form.preview)
        assertNull(form.previewError)
    }

    @Test
    fun `previewFinished shows the club, or the invalid-invite message`() {
        val loading = JoinFormState(tokenInput = "abc").previewStarted()
        assertTrue(loading.isLoadingPreview)

        assertEquals(preview, loading.previewFinished(Result.success(preview)).preview)

        val failed = loading.previewFinished(Result.failure(Exception("404")))
        assertFalse(failed.isLoadingPreview)
        assertNull(failed.preview)
        assertEquals("This invite link is invalid or has expired.", failed.previewError)
    }

    @Test
    fun `joinFailed stops joining and shows the error`() {
        val form = JoinFormState(preview = preview).joinStarted()
            .joinFailed(AppError.Conflict("Already a member"))

        assertFalse(form.isJoining)
        assertEquals("Already a member", form.joinError)
    }
}
