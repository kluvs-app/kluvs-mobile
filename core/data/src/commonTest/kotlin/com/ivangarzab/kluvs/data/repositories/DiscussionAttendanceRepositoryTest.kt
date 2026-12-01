package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.kluvs.api.models.DiscussionAttendanceUpsertRequestDto
import com.ivangarzab.kluvs.data.local.source.DiscussionAttendanceLocalDataSource
import com.ivangarzab.kluvs.data.remote.source.DiscussionAttendanceRemoteDataSource
import com.ivangarzab.kluvs.model.AttendanceStatus
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiscussionAttendanceRepositoryTest {

    private lateinit var remoteDataSource: DiscussionAttendanceRemoteDataSource
    private lateinit var localDataSource: DiscussionAttendanceLocalDataSource
    private lateinit var repository: DiscussionAttendanceRepository

    @BeforeTest
    fun setup() {
        remoteDataSource = mock<DiscussionAttendanceRemoteDataSource>()
        localDataSource = mock<DiscussionAttendanceLocalDataSource>()
        repository = DiscussionAttendanceRepositoryImpl(remoteDataSource, localDataSource)

        everySuspend { localDataSource.setMyStatus(any(), any(), any()) } returns Unit
        everySuspend { localDataSource.clearMyStatus(any(), any()) } returns Unit
    }

    @Test
    fun `setAttendance success delegates to remote with mapped request and caches result`() = runTest {
        everySuspend { remoteDataSource.upsertAttendance(any()) } returns Result.success(AttendanceStatus.YES)

        val result = repository.setAttendance("discussion-1", AttendanceStatus.YES, "m1")

        assertTrue(result.isSuccess)
        assertEquals(AttendanceStatus.YES, result.getOrNull())
        verifySuspend {
            remoteDataSource.upsertAttendance(
                DiscussionAttendanceUpsertRequestDto(
                    discussionId = "discussion-1",
                    status = DiscussionAttendanceUpsertRequestDto.Status.yes
                )
            )
        }
        verifySuspend { localDataSource.setMyStatus("discussion-1", AttendanceStatus.YES, "m1") }
    }

    @Test
    fun `clearAttendance success delegates to remote and clears cache`() = runTest {
        everySuspend { remoteDataSource.clearAttendance("discussion-1") } returns Result.success(Unit)

        val result = repository.clearAttendance("discussion-1", "m1")

        assertTrue(result.isSuccess)
        verifySuspend { remoteDataSource.clearAttendance("discussion-1") }
        verifySuspend { localDataSource.clearMyStatus("discussion-1", "m1") }
    }
}
