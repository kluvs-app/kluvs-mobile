package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.ProgressRepository
import com.ivangarzab.kluvs.model.ProgressStatus
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.ReadingProgress
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GetSessionProgressUseCaseTest {

    private val progressRepository = mock<ProgressRepository>()
    private val useCase = GetSessionProgressUseCase(progressRepository)

    private fun progress(id: String = "progress-1") = ReadingProgress(
        id = id,
        memberId = "7",
        bookId = "book-1",
        sessionId = "session-1",
        type = ProgressType.PAGE,
        status = ProgressStatus.IN_PROGRESS,
        currentPage = 50
    )

    @Test
    fun `invoke returns the member's entry for the session`() = runTest {
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns
            Result.success(listOf(progress()))

        val result = useCase("session-1")

        assertTrue(result.isSuccess)
        assertEquals(progress(), result.getOrNull())
    }

    @Test
    fun `invoke returns the first entry when several come back`() = runTest {
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns
            Result.success(listOf(progress("progress-1"), progress("progress-2")))

        val result = useCase("session-1")

        assertEquals("progress-1", result.getOrNull()?.id)
    }

    @Test
    fun `invoke returns null when member has no entry for the session`() = runTest {
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns
            Result.success(emptyList())

        val result = useCase("session-1")

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun `invoke propagates repository failure`() = runTest {
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns
            Result.failure(RuntimeException("Network error"))

        val result = useCase("session-1")

        assertTrue(result.isFailure)
    }
}
