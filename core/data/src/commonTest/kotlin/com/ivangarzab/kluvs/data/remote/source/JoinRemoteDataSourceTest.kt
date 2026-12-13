package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.kluvs.api.models.ClubPreviewDto
import com.ivangarzab.kluvs.api.models.JoinPreviewResponseDto
import com.ivangarzab.kluvs.api.models.JoinRequestDto
import com.ivangarzab.kluvs.api.models.JoinResponseDto
import com.ivangarzab.kluvs.data.remote.api.JoinService
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import com.ivangarzab.kluvs.model.AppError
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class JoinRemoteDataSourceTest {

    private lateinit var joinService: JoinService
    private lateinit var dataSource: JoinRemoteDataSource

    @BeforeTest
    fun setup() {
        joinService = mock<JoinService>()
        dataSource = JoinRemoteDataSourceImpl(joinService)
    }

    @Test
    fun `previewInvite maps club preview to an invite preview`() = runTest {
        everySuspend { joinService.preview("token-123") } returns JoinPreviewResponseDto(
            valid = true,
            club = ClubPreviewDto(
                id = "club-1",
                name = "Freaks & Geeks",
                memberCount = 0,
                membersPreview = emptyList(),
                currentBook = null,
                nextDiscussionAt = null,
                foundedDate = null,
            )
        )

        val result = dataSource.previewInvite("token-123")

        assertTrue(result.isSuccess)
        assertEquals("Freaks & Geeks", result.getOrNull()?.name)
    }

    @Test
    fun `previewInvite fails for invalid token response`() = runTest {
        everySuspend { joinService.preview("bad-token") } returns
            JoinPreviewResponseDto(
                valid = false,
                club = ClubPreviewDto(
                    id = "club-1",
                    name = "Freaks & Geeks",
                    memberCount = 0,
                    membersPreview = emptyList(),
                    currentBook = null,
                    nextDiscussionAt = null,
                    foundedDate = null,
                )
            )

        val result = dataSource.previewInvite("bad-token")

        assertIs<AppError.NotFound>(result.exceptionOrNull())
    }

    @Test
    fun `previewInvite keeps a not-found failure as NotFound`() = runTest {
        everySuspend { joinService.preview("bad-token") } throws AppError.NotFound("Invalid or expired invite")

        val result = dataSource.previewInvite("bad-token")

        assertIs<AppError.NotFound>(result.exceptionOrNull())
    }

    @Test
    fun `previewInvite keeps a connection failure apart from an invalid invite`() = runTest {
        everySuspend { joinService.preview("token-123") } throws AppError.NoConnection

        val result = dataSource.previewInvite("token-123")

        assertEquals(AppError.NoConnection, result.exceptionOrNull())
    }

    @Test
    fun `previewInvite classifies an unknown failure as Unknown`() = runTest {
        everySuspend { joinService.preview("token-123") } throws Exception("boom")

        val result = dataSource.previewInvite("token-123")

        assertTrue(result.isFailure)
        assertEquals(AppError.Unknown, result.exceptionOrNull())
    }

    @Test
    fun `joinClub returns joined club ID`() = runTest {
        val request = JoinRequestDto(token = "token-123")
        everySuspend { joinService.join(request) } returns JoinResponseDto(
            success = true,
            clubId = "club-1"
        )

        val result = dataSource.joinClub(request)

        assertEquals("club-1", result.getOrNull())
    }

    @Test
    fun `joinClub turns an already-a-member failure into Conflict`() = runTest {
        val request = JoinRequestDto(token = "token-123")
        everySuspend { joinService.join(request) } throws AppError.ValidationError("Already a member")

        val result = dataSource.joinClub(request)

        assertEquals(AppError.Conflict("Already a member"), result.exceptionOrNull())
    }

    @Test
    fun `joinClub keeps other validation failures as they are`() = runTest {
        val request = JoinRequestDto(token = "token-123")
        everySuspend { joinService.join(request) } throws AppError.ValidationError("token is required")

        val result = dataSource.joinClub(request)

        assertEquals(AppError.ValidationError("token is required"), result.exceptionOrNull())
    }
}
