package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.kluvs.api.models.JoinRequestDto
import com.ivangarzab.kluvs.data.remote.source.JoinRemoteDataSource
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.InvitePreview
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JoinRepositoryTest {

    private lateinit var remoteDataSource: JoinRemoteDataSource
    private lateinit var repository: JoinRepository

    private val testClubPreview = InvitePreview(
        id = "club-1",
        name = "Freaks & Geeks",
        memberCount = 3,
        memberInitials = listOf("AB", "CD", "E"),
        currentBook = null,
        nextDiscussionAt = null,
        foundedYear = 2019
    )

    @BeforeTest
    fun setup() {
        remoteDataSource = mock<JoinRemoteDataSource>()
        repository = JoinRepositoryImpl(remoteDataSource)
    }

    @Test
    fun `previewInvite success delegates to remote`() = runTest {
        everySuspend { remoteDataSource.previewInvite("token-123") } returns Result.success(testClubPreview)

        val result = repository.previewInvite("token-123")

        assertTrue(result.isSuccess)
        assertEquals(testClubPreview, result.getOrNull())
        verifySuspend { remoteDataSource.previewInvite("token-123") }
    }

    @Test
    fun `previewInvite passes an invalid invite through as NotFound`() = runTest {
        everySuspend { remoteDataSource.previewInvite("bad-token") } returns Result.failure(AppError.NotFound())

        val result = repository.previewInvite("bad-token")

        assertEquals(AppError.NotFound(), result.exceptionOrNull())
    }

    @Test
    fun `joinClub success delegates to remote with mapped request`() = runTest {
        everySuspend { remoteDataSource.joinClub(any()) } returns Result.success("club-1")

        val result = repository.joinClub("token-123")

        assertTrue(result.isSuccess)
        assertEquals("club-1", result.getOrNull())
        verifySuspend { remoteDataSource.joinClub(JoinRequestDto(token = "token-123")) }
    }

    @Test
    fun `a pending invite is taken once`() {
        repository.setPendingInvite("token-1")

        assertEquals("token-1", repository.takePendingInvite())
        assertNull(repository.takePendingInvite())
    }

    @Test
    fun `a newer pending invite replaces the older one`() {
        repository.setPendingInvite("token-1")
        repository.setPendingInvite("token-2")

        assertEquals("token-2", repository.takePendingInvite())
    }
}
