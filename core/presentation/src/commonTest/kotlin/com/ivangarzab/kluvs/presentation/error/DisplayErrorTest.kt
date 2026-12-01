package com.ivangarzab.kluvs.presentation.error

import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.UserFacingException
import kotlin.test.Test
import kotlin.test.assertEquals

class DisplayErrorTest {

    @Test
    fun `no connection is flagged`() {
        assertEquals(
            DisplayError(AppError.NoConnection.toUserMessage(), isNoConnection = true),
            AppError.NoConnection.toDisplayError()
        )
    }

    @Test
    fun `other app errors are not flagged`() {
        assertEquals(
            DisplayError(AppError.Timeout.toUserMessage(), isNoConnection = false),
            AppError.Timeout.toDisplayError()
        )
    }

    @Test
    fun `user facing exception keeps its own message and is not flagged`() {
        assertEquals(
            DisplayError("Pick a different handle", isNoConnection = false),
            UserFacingException("Pick a different handle").toDisplayError()
        )
    }
}
