package com.ivangarzab.kluvs.presentation.progress

import com.ivangarzab.kluvs.model.ProgressStatus
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.ReadingProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OwnProgressInfoTest {

    private fun progress(
        type: ProgressType = ProgressType.PAGE,
        status: ProgressStatus = ProgressStatus.IN_PROGRESS,
        currentPage: Int? = 50,
        percentComplete: Float? = null
    ) = ReadingProgress(
        id = "progress-1",
        memberId = "7",
        bookId = "book-1",
        sessionId = "session-1",
        type = type,
        status = status,
        currentPage = currentPage,
        percentComplete = percentComplete
    )

    @Test
    fun `page-type progress gets percent and page label`() {
        val info = progress(currentPage = 50).toOwnProgressInfo(pageCount = 200)

        assertEquals("progress-1", info.progressId)
        assertEquals(25, info.percent)
        assertEquals(ProgressLabel.Pages(current = 50, total = 200), info.label)
        assertFalse(info.isCompleted)
    }

    @Test
    fun `percent-type progress gets percent label`() {
        val info = progress(type = ProgressType.PERCENT, currentPage = null, percentComplete = 45f)
            .toOwnProgressInfo(pageCount = null)

        assertEquals(45, info.percent)
        assertEquals(ProgressLabel.Percent(45), info.label)
    }

    @Test
    fun `completed progress is labelled Finished`() {
        val info = progress(status = ProgressStatus.COMPLETED, currentPage = 200).toOwnProgressInfo(pageCount = 200)

        assertEquals(ProgressLabel.Finished, info.label)
        assertTrue(info.isCompleted)
        assertEquals(100, info.percent)
    }

    @Test
    fun `percent is capped at 100`() {
        val info = progress(currentPage = 500).toOwnProgressInfo(pageCount = 200)

        assertEquals(100, info.percent)
    }

    @Test
    fun `page-type progress without a page count gets zero percent`() {
        val info = progress(currentPage = 50).toOwnProgressInfo(pageCount = null)

        assertEquals(0, info.percent)
    }
}
