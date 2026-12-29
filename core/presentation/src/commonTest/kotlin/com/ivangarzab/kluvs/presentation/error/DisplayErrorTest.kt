package com.ivangarzab.kluvs.presentation.error

import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.ClubError
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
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
    fun `club error keeps its own copy and is not flagged`() {
        assertEquals(
            DisplayError(UiText.Res(TextKey.CannotRemoveSelf), isNoConnection = false),
            ClubError.CannotRemoveSelf.toDisplayError()
        )
    }
}
