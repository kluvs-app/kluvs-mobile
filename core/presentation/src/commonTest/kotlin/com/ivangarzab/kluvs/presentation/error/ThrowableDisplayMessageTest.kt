package com.ivangarzab.kluvs.presentation.error

import com.ivangarzab.kluvs.model.AccountError
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.ClubError
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
import kotlin.test.Test
import kotlin.test.assertEquals

class ThrowableDisplayMessageTest {

    @Test
    fun `club error shows its own copy`() {
        assertEquals(UiText.Res(TextKey.CannotRemoveSelf), ClubError.CannotRemoveSelf.toDisplayMessage())
        assertEquals(
            UiText.Res(TextKey.InviteRotationFailed),
            ClubError.InviteRotationFailed(AppError.NoConnection).toDisplayMessage()
        )
    }

    @Test
    fun `account error shows its own copy`() {
        assertEquals(UiText.Res(TextKey.HandleInvalid), AccountError.HandleInvalid.toDisplayMessage())
    }

    @Test
    fun `app error maps to its friendly copy`() {
        assertEquals(UiText.Res(TextKey.NoConnection), AppError.NoConnection.toDisplayMessage())
        assertEquals(UiText.Res(TextKey.Timeout), AppError.Timeout.toDisplayMessage())
        assertEquals(UiText.Res(TextKey.NotAllowed), AppError.Forbidden.toDisplayMessage())
        assertEquals(UiText.Res(TextKey.ServerError), AppError.ServerError.toDisplayMessage())
    }

    @Test
    fun `backend detail is shown as is`() {
        val detail = "That handle is already taken"

        assertEquals(UiText.Raw(detail), AppError.Conflict(detail).toDisplayMessage())
        assertEquals(UiText.Raw(detail), AppError.ValidationError(detail).toDisplayMessage())
        assertEquals(UiText.Raw(detail), AppError.NotFound(detail).toDisplayMessage())
    }

    @Test
    fun `app error without backend detail falls back to our copy`() {
        assertEquals(UiText.Res(TextKey.AlreadyExists), AppError.Conflict().toDisplayMessage())
        assertEquals(UiText.Res(TextKey.InvalidRequest), AppError.ValidationError().toDisplayMessage())
        assertEquals(UiText.Res(TextKey.NotFound), AppError.NotFound().toDisplayMessage())
    }

    @Test
    fun `unexpected exception never leaks its raw message`() {
        val raw = "java.sql.SQLException: relation \"clubs\" does not exist"

        assertEquals(UiText.Res(TextKey.UnknownError), RuntimeException(raw).toDisplayMessage())
        assertEquals(UiText.Res(TextKey.UnknownError), IllegalArgumentException(raw).toDisplayMessage())
    }
}
