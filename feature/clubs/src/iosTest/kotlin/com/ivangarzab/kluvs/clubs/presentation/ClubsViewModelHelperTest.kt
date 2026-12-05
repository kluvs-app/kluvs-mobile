package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.clubs.domain.CreateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.GetMemberClubsUseCase
import com.ivangarzab.kluvs.data.domain.JoinClubUseCase
import com.ivangarzab.kluvs.data.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.Member
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClubsViewModelHelperTest {

    private lateinit var clubRepository: ClubRepository
    private lateinit var memberRepository: MemberRepository
    private lateinit var viewModel: ClubsViewModel
    private lateinit var testScope: CoroutineScope
    private lateinit var helper: ClubsViewModelHelper
    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        clubRepository = mock<ClubRepository>()
        memberRepository = mock<MemberRepository>()
        val avatarRepository = mock<AvatarRepository>()
        val joinRepository = mock<JoinRepository>()
        testScope = CoroutineScope(testDispatcher + Job())

        viewModel = ClubsViewModel(
            GetMemberClubsUseCase(memberRepository, clubRepository, avatarRepository),
            CreateClubUseCase(clubRepository, memberRepository),
            PreviewInviteUseCase(joinRepository),
            JoinClubUseCase(joinRepository)
        )

        startKoin {
            modules(
                module {
                    single<ClubsViewModel> { viewModel }
                    single<CoroutineScope> { testScope }
                }
            )
        }

        helper = ClubsViewModelHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `observeState immediately calls callback with current state`() = runTest {
        var received: ClubsState? = null

        val closeable = helper.observeState { received = it }

        assertTrue(received?.isLoading == true)
        closeable.close()
    }

    @Test
    fun `loadUserClubs delivers the member's clubs`() = runTest {
        val club = Club(id = "club-1", name = "Test Club", members = emptyList())
        everySuspend { clubRepository.getClub("club-1", any(), any()) } returns Result.success(club)
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(Member(id = "m1", userId = "u1", name = "Alice", clubs = listOf(club)))
        var received: ClubsState? = null
        val closeable = helper.observeState { received = it }

        helper.loadUserClubs("u1")

        assertEquals(listOf("club-1"), received?.clubs?.map { it.id })
        closeable.close()
    }

    @Test
    fun `closeable stops receiving updates when closed`() = runTest {
        val received = mutableListOf<ClubsState>()
        val closeable = helper.observeState { received.add(it) }
        val sizeBefore = received.size

        closeable.close()
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(Member(id = "m1", userId = "u1", name = "Alice", clubs = emptyList()))
        helper.loadUserClubs("u1")

        assertEquals(sizeBefore, received.size)
    }
}
