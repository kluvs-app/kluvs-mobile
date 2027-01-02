package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.clubs.domain.CreateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteClubUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.FinishSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubDetailsUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCurrentMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ClubError
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.presentation.progress.ProgressLabel
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import com.ivangarzab.kluvs.clubs.domain.LeaveClubUseCase
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarTone
import com.ivangarzab.kluvs.data.domain.GetSessionProgressUseCase
import com.ivangarzab.kluvs.data.domain.ImportBookUseCase
import com.ivangarzab.kluvs.clubs.domain.RemoveMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.ReplaceSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.RotateInviteLinkUseCase
import com.ivangarzab.kluvs.data.domain.SearchBooksUseCase
import com.ivangarzab.kluvs.data.domain.SaveProgressUseCase
import com.ivangarzab.kluvs.data.domain.BuildInviteLinkUseCase
import com.ivangarzab.kluvs.data.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.clubs.domain.ToggleSessionParticipationUseCase
import com.ivangarzab.kluvs.clubs.domain.TransferOwnershipUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateJoinPolicyUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateMemberRoleUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateSessionUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.data.repositories.ProgressRepository
import com.ivangarzab.kluvs.data.repositories.SessionRepository
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.BookSearchPage
import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubMember
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.JoinPolicy
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.model.ProgressStatus
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.ReadingProgress
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.model.Session
import com.ivangarzab.kluvs.model.SessionMember
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import dev.mokkery.answering.calls
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClubDetailsViewModelTest {

    private lateinit var clubRepository: ClubRepository
    private lateinit var memberRepository: MemberRepository
    private lateinit var sessionRepository: SessionRepository
    private lateinit var avatarRepository: AvatarRepository
    private lateinit var discussionRepository: DiscussionRepository
    private lateinit var getClubDetails: GetClubDetailsUseCase
    private lateinit var authRepository: AuthRepository
    private lateinit var getCurrentMember: GetCurrentMemberUseCase
    private lateinit var getSignedInUserId: GetSignedInUserIdUseCase
    private lateinit var bookRepository: BookRepository
    private lateinit var searchBooksUseCase: SearchBooksUseCase
    private lateinit var importBookUseCase: ImportBookUseCase
    private lateinit var updateClubUseCase: UpdateClubUseCase
    private lateinit var updateJoinPolicyUseCase: UpdateJoinPolicyUseCase
    private lateinit var rotateInviteLinkUseCase: RotateInviteLinkUseCase
    private lateinit var deleteClubUseCase: DeleteClubUseCase
    private lateinit var createSessionUseCase: CreateSessionUseCase
    private lateinit var replaceSessionUseCase: ReplaceSessionUseCase
    private lateinit var updateSessionUseCase: UpdateSessionUseCase
    private lateinit var deleteSessionUseCase: DeleteSessionUseCase
    private lateinit var createDiscussionUseCase: CreateDiscussionUseCase
    private lateinit var updateDiscussionUseCase: UpdateDiscussionUseCase
    private lateinit var deleteDiscussionUseCase: DeleteDiscussionUseCase
    private lateinit var updateMemberRoleUseCase: UpdateMemberRoleUseCase
    private lateinit var removeMemberUseCase: RemoveMemberUseCase
    private lateinit var leaveClubUseCase: LeaveClubUseCase
    private lateinit var transferOwnershipUseCase: TransferOwnershipUseCase
    private lateinit var progressRepository: ProgressRepository
    private lateinit var getSessionProgressUseCase: GetSessionProgressUseCase
    private lateinit var saveProgressUseCase: SaveProgressUseCase
    private lateinit var finishSessionUseCase: FinishSessionUseCase
    private lateinit var toggleSessionParticipationUseCase: ToggleSessionParticipationUseCase
    private lateinit var viewModel: ClubDetailsViewModel
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)
    private val navigator = Navigator()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its PlatformEffectHandler and Navigator from Koin
        startKoin {
            modules(module {
                single<PlatformEffectHandler> { platformEffectHandler }
                single { navigator }
            })
        }
        clubRepository = mock<ClubRepository>()
        memberRepository = mock<MemberRepository>()
        sessionRepository = mock<SessionRepository>()
        avatarRepository = mock<AvatarRepository>()
        progressRepository = mock<ProgressRepository>()
        discussionRepository = mock<DiscussionRepository>()
        bookRepository = mock<BookRepository>()

        // Use REAL UseCases with mocked repositories
        getClubDetails = GetClubDetailsUseCase(clubRepository)
        authRepository = mock<AuthRepository>()
        every { authRepository.currentUser } returns MutableStateFlow(
            User(id = "u1", email = null, displayName = null, avatarUrl = null, provider = AuthProvider.EMAIL)
        )
        getCurrentMember = GetCurrentMemberUseCase(memberRepository)
        getSignedInUserId = GetSignedInUserIdUseCase(authRepository)
        searchBooksUseCase = SearchBooksUseCase(bookRepository)
        importBookUseCase = ImportBookUseCase(bookRepository)
        updateClubUseCase = UpdateClubUseCase(clubRepository)
        updateJoinPolicyUseCase = UpdateJoinPolicyUseCase(clubRepository)
        rotateInviteLinkUseCase = RotateInviteLinkUseCase(clubRepository)
        deleteClubUseCase = DeleteClubUseCase(clubRepository)
        createSessionUseCase = CreateSessionUseCase(sessionRepository)
        replaceSessionUseCase = ReplaceSessionUseCase(sessionRepository)
        updateSessionUseCase = UpdateSessionUseCase(sessionRepository)
        deleteSessionUseCase = DeleteSessionUseCase(sessionRepository)
        createDiscussionUseCase = CreateDiscussionUseCase(discussionRepository)
        updateDiscussionUseCase = UpdateDiscussionUseCase(discussionRepository)
        deleteDiscussionUseCase = DeleteDiscussionUseCase(discussionRepository)
        updateMemberRoleUseCase = UpdateMemberRoleUseCase(memberRepository)
        removeMemberUseCase = RemoveMemberUseCase(memberRepository)
        leaveClubUseCase = LeaveClubUseCase(memberRepository)
        transferOwnershipUseCase = TransferOwnershipUseCase(memberRepository)
        getSessionProgressUseCase = GetSessionProgressUseCase(progressRepository)
        saveProgressUseCase = SaveProgressUseCase(progressRepository)
        finishSessionUseCase = FinishSessionUseCase(sessionRepository)
        toggleSessionParticipationUseCase = ToggleSessionParticipationUseCase(sessionRepository)

        viewModel = ClubDetailsViewModel(
            getClubDetails, GetAvatarUrlUseCase(avatarRepository), BuildInviteLinkUseCase(WEB_APP_URL),
            getCurrentMember, getSignedInUserId, searchBooksUseCase, importBookUseCase,
            updateClubUseCase, updateJoinPolicyUseCase, rotateInviteLinkUseCase,
            deleteClubUseCase, createSessionUseCase,
            replaceSessionUseCase, updateSessionUseCase, deleteSessionUseCase, createDiscussionUseCase,
            updateDiscussionUseCase, deleteDiscussionUseCase,
            updateMemberRoleUseCase, removeMemberUseCase,
            leaveClubUseCase, transferOwnershipUseCase,
            getSessionProgressUseCase, saveProgressUseCase, finishSessionUseCase,
            toggleSessionParticipationUseCase
        )

        every { avatarRepository.getAvatarUrl(null) } returns null

        // Default resolution for GetCurrentMemberUseCase's independent lookup (fired on every
        // load for the signed-in user "u1") — most tests don't
        // exercise the participation-toggle/role-change plumbing this feeds, so give it an
        // inert default here rather than repeating it in every test. Individual tests can still
        // override with a more specific stub where they care about the resolved member ID.
        everySuspend { memberRepository.getMemberByUserId(any(), any()) } returns Result.success(
            Member(id = "default-member-id", name = "Current User", userId = "u1")
        )
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns Result.success(emptyList())
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    // -------------------------------------------------------------------------
    // Existing tests (unchanged)
    // -------------------------------------------------------------------------

    @Test
    fun `initial state is loading with no data`() {
        val state = viewModel.state.value
        assertTrue(state.isLoading)
        assertNull(state.error)
        assertNull(state.currentClubDetails)
        assertNull(state.activeSession)
        assertTrue(state.members.isEmpty())
    }

    @Test
    fun `loadClubData updates state with success data from all UseCases`() = runTest {
        val clubId = "club-123"
        val book = Book("book-1", "The Hobbit", "Tolkien", null, 1937, null)
        val futureDiscussion = Discussion(
            id = "d1",
            sessionId = "s1",
            title = "Chapter 1",
            date = LocalDateTime(2026, 1, 15, 19, 0),
            location = "Discord"
        )
        val activeSession = Session(
            id = "session-1",
            clubId = clubId,
            book = book,
            dueDate = LocalDateTime(2026, 3, 15, 0, 0),
            discussions = listOf(futureDiscussion)
        )
        val members = listOf(
            ClubMember(role = Role.OWNER, Member(id = "m1", userId = "u1", name = "Alice", booksRead = 5, clubs = null)),
            ClubMember(role = Role.MEMBER, Member(id = "m2", userId = "u2", name = "Bob", booksRead = 3, clubs = null))
        )
        val club = Club(
            id = clubId,
            name = "Test Club",
            serverId = null,
            discordChannel = null,
            members = members,
            activeSession = activeSession,
            pastSessions = emptyList(),
            shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals("Test Club", state.currentClubDetails?.clubName)
        assertEquals(2, state.currentClubDetails?.memberCount)
        assertEquals("session-1", state.activeSession?.sessionId)
        assertEquals(2, state.members.size)
        assertEquals("Alice", state.members[0].name)
    }

    @Test
    fun `loadClubData resolves currentMemberId even when the club's member roster omits the signed-in user`() = runTest {
        // Regression test: currentMemberId used to be derived by searching this same club's
        // member roster for the signed-in user's userId — a stale/incomplete roster (missing
        // the signed-in user, e.g. a just-joined member not yet reflected in a cached list)
        // silently hid every membership-gated action (participation toggle, change role, remove
        // member) with no error. It's now resolved via GetCurrentMemberIdUseCase, independent
        // of this club's roster entirely.
        val userId = "u1"
        val clubId = "club-123"
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            // Roster deliberately does NOT include a member with userId == "u1".
            members = listOf(ClubMember(role = Role.MEMBER, Member(id = "m2", userId = "u2", name = "Bob", booksRead = 0, clubs = null))),
            activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        // Overrides the generic setup() default so this test can assert on a distinct ID —
        // any() for forceRefresh since GetMemberClubsUseCase always forces it while
        // GetCurrentMemberIdUseCase uses loadClubData's own (here: default false).
        val signedInMember = Member(id = "current-member-id", userId = userId, name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId(userId, any()) } returns Result.success(signedInMember)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        val state = viewModel.state.value
        assertEquals("current-member-id", state.currentMemberId)
        assertTrue(state.members.none { it.userId == userId })
    }

    @Test
    fun `loadClubData sets loading true initially then false after completion`() = runTest {
        val clubId = "club-123"
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `loadClubData handles error from repository`() = runTest {
        val clubId = "club-123"
        everySuspend { clubRepository.getClub(clubId) } returns Result.failure(Exception("Failed to fetch club"))

        viewModel.load(clubId)

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(UiText.Res(TextKey.UnknownError), state.error?.message)
        assertNull(state.currentClubDetails)
        assertNull(state.activeSession)
        assertTrue(state.members.isEmpty())
    }

    @Test
    fun `loadClubData handles club with no active session`() = runTest {
        val clubId = "club-123"
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals("Test Club", state.currentClubDetails?.clubName)
        assertNull(state.activeSession)
        assertTrue(state.members.isEmpty())
    }

    @Test
    fun `loadClubData calculates member count correctly`() = runTest {
        val clubId = "club-123"
        val members = listOf(
            ClubMember(role = Role.OWNER, Member(id = "m1", userId = "u1", name = "Alice", booksRead = 5, clubs = null)),
            ClubMember(role = Role.OWNER, Member(id = "m2", userId = "u2", name = "Bob", booksRead = 3, clubs = null)),
            ClubMember(role = Role.OWNER, Member(id = "m3", userId = "u3", name = "Charlie", booksRead = 4, clubs = null)),
        )
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = members, activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        assertEquals(3, viewModel.state.value.currentClubDetails?.memberCount)
    }

    @Test
    fun `refresh reloads data with same clubId`() = runTest {
        val clubId = "club-123"
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)
        viewModel.refresh()

        val refreshedState = viewModel.state.value
        assertEquals(clubId, refreshedState.currentClubDetails?.clubId)
        assertFalse(refreshedState.isLoading)
    }

    @Test
    fun `refresh does nothing when no clubId has been loaded`() = runTest {
        val initialState = viewModel.state.value

        viewModel.refresh()

        val afterRefreshState = viewModel.state.value
        assertEquals(initialState.isLoading, afterRefreshState.isLoading)
        assertEquals(initialState.currentClubDetails, afterRefreshState.currentClubDetails)
    }

    @Test
    fun `loadClubData clears previous error before loading`() = runTest {
        val clubId = "club-123"
        everySuspend { clubRepository.getClub(clubId) } returns Result.failure(Exception("Error"))

        viewModel.load(clubId)
        assertEquals(UiText.Res(TextKey.UnknownError), viewModel.state.value.error?.message)

        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `load does nothing for the club that is still loading`() = runTest {
        val clubId = "club-123"
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        val response = CompletableDeferred<Result<Club>>()
        everySuspend { clubRepository.getClub(clubId) } calls { response.await() }

        viewModel.load(clubId)
        viewModel.load(clubId)
        response.complete(Result.success(club))

        // One load reads the club once
        verifySuspend(VerifyMode.exactly(1)) { clubRepository.getClub(clubId) }
    }

    @Test
    fun `load replaces the open club with another one`() = runTest {
        everySuspend { clubRepository.getClub("club-1") } returns Result.success(ownedClub("club-1", "First"))
        everySuspend { clubRepository.getClub("club-2") } returns Result.success(ownedClub("club-2", "Second"))

        viewModel.load("club-1")
        viewModel.load("club-2")

        assertEquals("Second", viewModel.state.value.currentClubDetails?.clubName)
    }

    @Test
    fun `loadClubData handles discussions timeline correctly`() = runTest {
        val clubId = "club-123"
        val book = Book("book-1", "The Hobbit", "Tolkien", null, 1937, null)
        val pastDiscussion = Discussion(
            id = "d1", sessionId = "s1", title = "Chapter 1",
            date = LocalDateTime(2024, 1, 1, 19, 0), location = "Discord"
        )
        val futureDiscussion = Discussion(
            id = "d2", sessionId = "s1", title = "Chapter 2",
            date = LocalDateTime(2032, 2, 1, 19, 0), location = "Discord"
        )
        val activeSession = Session(
            id = "session-1", clubId = clubId, book = book,
            dueDate = LocalDateTime(2026, 3, 15, 0, 0),
            discussions = listOf(pastDiscussion, futureDiscussion)
        )
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = activeSession, pastSessions = emptyList(), shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        val timeline = viewModel.state.value.activeSession?.discussions
        assertEquals(2, timeline?.size)
        assertTrue(timeline?.get(0)?.isPast == true)
        assertTrue(timeline?.get(1)?.isNext == true)
    }

    // -------------------------------------------------------------------------
    // New tests — userRole population
    // -------------------------------------------------------------------------

    @Test
    fun `load takes the role from the signed-in member's own membership`() = runTest {
        val clubId = "club-123"
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        assertEquals(Role.OWNER, viewModel.state.value.userRole)
    }

    @Test
    fun `the roster's role wins over the membership's`() = runTest {
        val clubId = "club-123"
        val me = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = null)
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = listOf(ClubMember(role = Role.ADMIN, me)), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(me.copy(clubs = listOf(club)))
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        viewModel.load(clubId)

        assertEquals(Role.ADMIN, viewModel.state.value.userRole)
    }

    // -------------------------------------------------------------------------
    // New tests — mutation operations
    // -------------------------------------------------------------------------

    @Test
    fun `onDeleteClub confirms the delete and leaves the club`() = runTest {
        val effects = collectScreenEffects()
        val commands = collectNavCommands()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Doomed Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { clubRepository.deleteClub(clubId = clubId) } returns Result.success("Club deleted")
        viewModel.load(clubId)

        viewModel.onDeleteClub()

        assertEquals(ScreenEffect.ShowSnackbar.success(TextKey.ClubDeleted), effects.last())
        assertEquals(listOf<NavCommand>(NavCommand.Back), commands)
    }

    @Test
    fun `coming back to the club reloads it quietly from the cache`() = runTest {
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        viewModel.load(clubId)
        // A screen pushed above it (a discussion deleted) already updated the cached club
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club.copy(name = "Reloaded Club"))

        viewModel.load(clubId)

        assertEquals("Reloaded Club", viewModel.state.value.currentClubDetails?.clubName)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `onDiscussionClicked opens the discussion in its club`() = runTest {
        val commands = collectNavCommands()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.MEMBER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        viewModel.load(clubId)

        viewModel.onDiscussionClicked("d1")

        assertEquals(listOf<NavCommand>(NavCommand.Navigate(Destination.Discussion(clubId, "d1"))), commands)
    }

    @Test
    fun `onLeaveClub confirms leaving and leaves the club`() = runTest {
        val effects = collectScreenEffects()
        val commands = collectNavCommands()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.MEMBER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        // state.currentMemberId resolves via the generic getMemberByUserId(any(), any()) stub in
        // setup(), which yields id "default-member-id" — that's the memberId LeaveClubUseCase acts on.
        everySuspend { memberRepository.getMember("default-member-id", forceRefresh = true) } returns Result.success(
            Member(id = "default-member-id", userId = "u1", name = "Current User", booksRead = 0, clubs = listOf(club))
        )
        everySuspend { memberRepository.updateMember(memberId = "default-member-id", clubIds = emptyList()) } returns
            Result.success(Member(id = "default-member-id", userId = "u1", name = "Current User", booksRead = 0, clubs = emptyList()))
        viewModel.load(clubId)

        viewModel.onLeaveClub()

        assertEquals(ScreenEffect.ShowSnackbar.success(TextKey.ClubLeft), effects.last())
        assertEquals(listOf<NavCommand>(NavCommand.Back), commands)
    }

    @Test
    fun `onLeaveClub shows a error snackbar on failure`() = runTest {
        val effects = collectScreenEffects()
        val commands = collectNavCommands()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.MEMBER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { memberRepository.getMember("default-member-id", forceRefresh = true) } returns
            Result.failure(RuntimeException("Not found"))
        viewModel.load(clubId)

        viewModel.onLeaveClub()

        assertTrue(commands.isEmpty())
        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `onTransferOwnership shows a success snackbar on success`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { clubRepository.getClub(clubId, forceRefresh = true) } returns Result.success(club)
        // currentOwnerId is state.currentMemberId, resolved to "default-member-id" per setup()'s
        // generic getMemberByUserId(any(), any()) stub.
        everySuspend {
            memberRepository.updateMember(memberId = "m2", clubRoles = mapOf(clubId to "owner"))
        } returns Result.success(Member(id = "m2", userId = "u2", name = "Bob", booksRead = 0))
        everySuspend {
            memberRepository.updateMember(memberId = "default-member-id", clubRoles = mapOf(clubId to "admin"))
        } returns Result.success(Member(id = "default-member-id", userId = "u1", name = "Current User", booksRead = 0))
        viewModel.load(clubId)

        viewModel.onTransferOwnership("m2")

        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
    }

    @Test
    fun `onTransferOwnership shows a error snackbar on failure`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend {
            memberRepository.updateMember(memberId = "m2", clubRoles = mapOf(clubId to "owner"))
        } returns Result.failure(RuntimeException("Network error"))
        viewModel.load(clubId)

        viewModel.onTransferOwnership("m2")

        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `failed mutation with an unexpected exception shows generic copy not raw text`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend {
            memberRepository.updateMember(memberId = "m2", clubRoles = mapOf(clubId to "owner"))
        } returns Result.failure(RuntimeException("Unable to resolve host kluvs.supabase.co"))
        viewModel.load(clubId)

        viewModel.onTransferOwnership("m2")

        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.UnknownError), effects.last())
    }

    @Test
    fun `failed mutation with a user facing exception keeps its message`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Some Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend {
            memberRepository.updateMember(memberId = "m2", clubRoles = mapOf(clubId to "owner"))
        } returns Result.failure(ClubError.CannotRemoveSelf)
        viewModel.load(clubId)

        viewModel.onTransferOwnership("m2")

        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.CannotRemoveSelf), effects.last())
    }

    @Test
    fun `onUpdateClubName shows a success snackbar on success`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val updatedClub = Club(
            id = clubId, name = "New Name", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(), shameList = emptyList()
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(updatedClub)
        everySuspend { clubRepository.getClub(clubId, forceRefresh = true) } returns Result.success(updatedClub)
        everySuspend { clubRepository.updateClub(clubId = clubId, name = "New Name") } returns Result.success(updatedClub)

        // Load club first so currentClubId and userRole are set
        val club = Club(
            id = clubId, name = "Old Name", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        viewModel.load(clubId)

        viewModel.onUpdateClubName("New Name")

        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
    }

    @Test
    fun `onUpdateClubName shows a error snackbar on failure`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Old Name", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        viewModel.load(clubId)

        everySuspend { clubRepository.updateClub(clubId = clubId, name = "New Name") } returns
            Result.failure(RuntimeException("Network error"))

        viewModel.onUpdateClubName("New Name")

        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    private val hobbit = BookSearchResult(hardcoverBookId = 1, title = "The Hobbit", authors = listOf("J.R.R. Tolkien"))
    private val dune = BookSearchResult(hardcoverBookId = 2, title = "Dune", authors = listOf("Frank Herbert"))
    private val importedHobbit = Book(id = "42", title = "The Hobbit", author = "J.R.R. Tolkien", isbn = null)

    private fun searchForBooks(query: String, vararg results: BookSearchResult) {
        everySuspend { bookRepository.searchBooks(query, any(), any()) } returns
            Result.success(BookSearchPage(results.toList(), nextCursor = null))
        viewModel.onBookSearchQueryChange(query)
        viewModel.onSearchBooks(query)
    }

    @Test
    fun `onBookSearchQueryChange updates the query only and cuts a long one`() = runTest {
        viewModel.onBookSearchQueryChange("a".repeat(250))

        assertEquals("a".repeat(200), viewModel.state.value.bookSearchQuery)
        verifySuspend(VerifyMode.not) { bookRepository.searchBooks(any(), any(), any()) }
    }

    @Test
    fun `clearing the query clears the results without a request`() = runTest {
        searchForBooks("hobbit", hobbit)

        viewModel.onBookSearchQueryChange("")

        assertTrue(viewModel.state.value.bookSearchResults.isEmpty())
        assertFalse(viewModel.state.value.isSearchingBooks)
        verifySuspend(VerifyMode.exactly(1)) { bookRepository.searchBooks(any(), any(), any()) }
    }

    @Test
    fun `onSearchBooks success populates results`() = runTest {
        searchForBooks("hobbit", hobbit)

        assertEquals(listOf(hobbit), viewModel.state.value.bookSearchResults)
        assertFalse(viewModel.state.value.isSearchingBooks)
        assertNull(viewModel.state.value.bookSearchError)
    }

    @Test
    fun `onSearchBooks failure sets error and clears results`() = runTest {
        searchForBooks("hobbit", hobbit)
        everySuspend { bookRepository.searchBooks("dune", any(), any()) } returns
            Result.failure(Exception("Network error"))

        viewModel.onSearchBooks("dune")

        assertTrue(viewModel.state.value.bookSearchResults.isEmpty())
        assertNotNull(viewModel.state.value.bookSearchError)
    }

    @Test
    fun `onSearchBooks doesn't repeat a search`() = runTest {
        searchForBooks("hobbit", hobbit)

        viewModel.onSearchBooks("hobbit")

        verifySuspend(VerifyMode.exactly(1)) { bookRepository.searchBooks(any(), any(), any()) }
    }

    @Test
    fun `onSearchBooks repeats a search that failed`() = runTest {
        everySuspend { bookRepository.searchBooks("hobbit", any(), any()) } returns
            Result.failure(Exception("Network error"))
        viewModel.onSearchBooks("hobbit")

        searchForBooks("hobbit", hobbit)

        assertEquals(listOf(hobbit), viewModel.state.value.bookSearchResults)
        assertNull(viewModel.state.value.bookSearchError)
    }

    @Test
    fun `the same book can be searched for again after clearing the pick`() = runTest {
        searchForBooks("The Hobbit", hobbit.copy(bookId = "42"))
        viewModel.onSelectBook(hobbit.copy(bookId = "42"))
        assertFalse(viewModel.state.value.isBookSearchPending)

        viewModel.onClearSelectedBook()
        searchForBooks("The Hobbit", hobbit)

        assertEquals(listOf(hobbit), viewModel.state.value.bookSearchResults)
    }

    @Test
    fun `a late answer to an older book search is ignored`() = runTest {
        val late = CompletableDeferred<Result<BookSearchPage>>()
        everySuspend { bookRepository.searchBooks("hobbit", any(), any()) } calls { late.await() }

        viewModel.onSearchBooks("hobbit")
        searchForBooks("dune", dune)
        late.complete(Result.success(BookSearchPage(listOf(hobbit), nextCursor = null)))

        assertEquals(listOf(dune), viewModel.state.value.bookSearchResults)
    }

    @Test
    fun `onSelectBook selects a book already in Kluvs without an import`() = runTest {
        searchForBooks("hobbit", hobbit.copy(bookId = "42"))

        viewModel.onSelectBook(hobbit.copy(bookId = "42"))

        assertEquals(importedHobbit, viewModel.state.value.selectedBook)
        assertTrue(viewModel.state.value.bookSearchResults.isEmpty())
        verifySuspend(VerifyMode.not) { bookRepository.importBook(any(), any()) }
    }

    @Test
    fun `onSelectBook imports a new book and selects it`() = runTest {
        everySuspend { bookRepository.importBook(1, null) } returns Result.success(BookDetail(book = importedHobbit))

        viewModel.onSelectBook(hobbit)

        assertEquals(importedHobbit, viewModel.state.value.selectedBook)
        assertNull(viewModel.state.value.importingBookKey)
    }

    @Test
    fun `onSelectBook keeps the cover of the tapped result after an import`() = runTest {
        everySuspend { bookRepository.importBook(1, null) } returns
            Result.success(BookDetail(book = importedHobbit.copy(imageUrl = "hosted")))

        viewModel.onSelectBook(hobbit.copy(coverUrl = "signed"))
        assertEquals("signed", viewModel.state.value.selectedBook?.imageUrl)

        viewModel.onClearSelectedBook()
        viewModel.onSelectBook(hobbit)
        assertEquals("hosted", viewModel.state.value.selectedBook?.imageUrl)
    }

    @Test
    fun `a pick that fails clears the book selected before it and can be retried`() = runTest {
        viewModel.onSelectBook(hobbit.copy(bookId = "42"))
        searchForBooks("dune", dune)
        everySuspend { bookRepository.importBook(2, null) } returns Result.failure(Exception("Network error"))

        viewModel.onSelectBook(dune)

        val state = viewModel.state.value
        assertNull(state.selectedBook)
        assertNull(state.importingBookKey)
        assertNotNull(state.bookSearchError)
        assertEquals(listOf(dune), state.bookSearchResults)
    }

    @Test
    fun `only the last book tapped is selected`() = runTest {
        val slow = CompletableDeferred<Result<BookDetail>>()
        everySuspend { bookRepository.importBook(any(), any()) } calls { slow.await() }

        viewModel.onSelectBook(dune)
        assertEquals(dune.key, viewModel.state.value.importingBookKey)
        viewModel.onSelectBook(hobbit.copy(bookId = "42"))
        slow.complete(Result.success(BookDetail(book = importedHobbit.copy(id = "7", title = "Dune"))))

        assertEquals(importedHobbit, viewModel.state.value.selectedBook)
        assertNull(viewModel.state.value.importingBookKey)
    }

    @Test
    fun `changing the query or closing the sheet selects nothing`() = runTest {
        val slow = CompletableDeferred<Result<BookDetail>>()
        everySuspend { bookRepository.importBook(any(), any()) } calls { slow.await() }

        viewModel.onSelectBook(hobbit)
        viewModel.onBookSearchQueryChange("dune")
        assertNull(viewModel.state.value.importingBookKey)

        viewModel.onSelectBook(hobbit)
        viewModel.onResetBookSearch()
        slow.complete(Result.success(BookDetail(book = importedHobbit)))

        assertNull(viewModel.state.value.selectedBook)
        assertNull(viewModel.state.value.importingBookKey)
    }

    @Test
    fun `onClearSelectedBook resets selection and query`() = runTest {
        viewModel.onSelectBook(hobbit.copy(bookId = "42"))

        viewModel.onClearSelectedBook()

        assertNull(viewModel.state.value.selectedBook)
        assertEquals("", viewModel.state.value.bookSearchQuery)
        assertTrue(viewModel.state.value.bookSearchResults.isEmpty())
    }

    @Test
    fun `onResetBookSearch clears all book search state`() = runTest {
        searchForBooks("hobbit", hobbit)

        viewModel.onResetBookSearch()

        val state = viewModel.state.value
        assertEquals("", state.bookSearchQuery)
        assertTrue(state.bookSearchResults.isEmpty())
        assertFalse(state.isBookSearchPending)
        assertNull(state.bookSearchError)
        assertNull(state.selectedBook)
    }

    @Test
    fun `onDeleteSession does nothing when no active session`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        viewModel.load(clubId)

        // No active session — deleteSession should be a no-op
        viewModel.onDeleteSession()

        assertTrue(effects.isEmpty())
    }

    @Test
    fun `onUpdateClubName does nothing when userRole is null`() = runTest {
        val effects = collectScreenEffects()
        // Nothing loaded — userRole is null
        viewModel.onUpdateClubName("New Name")

        assertTrue(effects.isEmpty())
    }

    @Test
    fun `onUpdateJoinPolicy shows a success snackbar on success`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val updatedClub = club.copy(joinPolicy = JoinPolicy.INVITE_LINK, inviteToken = "tok-1")
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { clubRepository.getClub(clubId, forceRefresh = true) } returns Result.success(updatedClub)
        everySuspend {
            clubRepository.updateClub(clubId = clubId, joinPolicy = JoinPolicy.INVITE_LINK)
        } returns Result.success(updatedClub)
        viewModel.load(clubId)

        viewModel.onUpdateJoinPolicy(JoinPolicy.INVITE_LINK)

        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
        assertEquals(JoinPolicy.INVITE_LINK, viewModel.state.value.currentClubDetails?.joinPolicy)
        assertEquals("$WEB_APP_URL/join/tok-1", viewModel.state.value.currentClubDetails?.inviteUrl)
    }

    @Test
    fun `onUpdateJoinPolicy shows a error snackbar on failure`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        viewModel.load(clubId)

        everySuspend {
            clubRepository.updateClub(clubId = clubId, joinPolicy = JoinPolicy.PRIVATE)
        } returns Result.failure(RuntimeException("Network error"))

        viewModel.onUpdateJoinPolicy(JoinPolicy.PRIVATE)

        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `onUpdateJoinPolicy does nothing when userRole is null`() = runTest {
        val effects = collectScreenEffects()
        viewModel.onUpdateJoinPolicy(JoinPolicy.INVITE_LINK)

        assertTrue(effects.isEmpty())
    }

    @Test
    fun `onRotateInviteLink shows a success snackbar on success`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val rotatedClub = club.copy(joinPolicy = JoinPolicy.INVITE_LINK, inviteToken = "tok-new")
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { clubRepository.getClub(clubId, forceRefresh = true) } returns Result.success(rotatedClub)
        everySuspend {
            clubRepository.updateClub(clubId = clubId, joinPolicy = JoinPolicy.PRIVATE)
        } returns Result.success(club.copy(joinPolicy = JoinPolicy.PRIVATE, inviteToken = null))
        everySuspend {
            clubRepository.updateClub(clubId = clubId, joinPolicy = JoinPolicy.INVITE_LINK)
        } returns Result.success(rotatedClub)
        viewModel.load(clubId)

        viewModel.onRotateInviteLink()

        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
        assertEquals("$WEB_APP_URL/join/tok-new", viewModel.state.value.currentClubDetails?.inviteUrl)
    }

    @Test
    fun `onRotateInviteLink sets a distinct error when reactivation fails after deactivation succeeds`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = Club(
            id = clubId, name = "Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = null, pastSessions = emptyList(),
            shameList = emptyList(), role = Role.OWNER
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend {
            clubRepository.updateClub(clubId = clubId, joinPolicy = JoinPolicy.PRIVATE)
        } returns Result.success(club.copy(joinPolicy = JoinPolicy.PRIVATE, inviteToken = null))
        everySuspend {
            clubRepository.updateClub(clubId = clubId, joinPolicy = JoinPolicy.INVITE_LINK)
        } returns Result.failure(RuntimeException("Network error"))
        viewModel.load(clubId)

        viewModel.onRotateInviteLink()

        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.InviteRotationFailed), effects.last())
    }

    @Test
    fun `onRotateInviteLink does nothing when userRole is null`() = runTest {
        val effects = collectScreenEffects()
        viewModel.onRotateInviteLink()

        assertTrue(effects.isEmpty())
    }

    @Test
    fun `onCopyInviteLink copies the invite URL`() = runTest {
        viewModel.onCopyInviteLink(INVITE_URL)

        verify { platformEffectHandler.handle(PlatformEffect.CopyToClipboard(INVITE_URL)) }
    }

    @Test
    fun `onShareInviteLink shares the invite URL`() = runTest {
        viewModel.onShareInviteLink(INVITE_URL)

        verify { platformEffectHandler.handle(PlatformEffect.ShareText(INVITE_URL)) }
    }

    // -------------------------------------------------------------------------
    // Reading progress & end session
    // -------------------------------------------------------------------------

    /** Loads a club with an active session (incl. participants) as [role]. */
    private suspend fun loadClubWithActiveSession(role: Role = Role.OWNER): String {
        val clubId = "club-1"
        val book = Book("book-1", "The Hobbit", "Tolkien", null, 1937, null, pageCount = 200)
        val session = Session(
            id = "session-1",
            clubId = clubId,
            book = book,
            dueDate = LocalDateTime(2026, 3, 15, 0, 0),
            discussions = emptyList(),
            members = listOf(
                SessionMember(memberId = "m1", memberName = "Alice", isReading = true),
                SessionMember(memberId = "m2", memberName = "Bob", isReading = false)
            )
        )
        val club = Club(
            id = clubId, name = "Test Club", serverId = null, discordChannel = null,
            members = emptyList(), activeSession = session, pastSessions = emptyList(),
            shameList = emptyList(), role = role
        )
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { clubRepository.getClub(clubId, forceRefresh = true) } returns Result.success(club)
        viewModel.load(clubId)
        return clubId
    }

    private fun ownProgress(status: ProgressStatus = ProgressStatus.IN_PROGRESS) = ReadingProgress(
        id = "progress-1",
        memberId = "m1",
        bookId = "book-1",
        sessionId = "session-1",
        type = ProgressType.PAGE,
        status = status,
        currentPage = 50
    )

    @Test
    fun `loadClubData maps session participants into state`() = runTest {
        loadClubWithActiveSession()

        val participants = viewModel.state.value.activeSession?.participants
        assertEquals(2, participants?.size)
        assertEquals("m1", participants?.get(0)?.memberId)
        assertTrue(participants?.get(0)?.isReading == true)
        assertTrue(participants?.get(1)?.isReading == false)
    }

    @Test
    fun `loadClubData populates own progress for the active session`() = runTest {
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns
            Result.success(listOf(ownProgress()))

        loadClubWithActiveSession()

        val progress = viewModel.state.value.ownProgress
        assertNotNull(progress)
        assertEquals("progress-1", progress.progressId)
        assertEquals(25, progress.percent)
        assertEquals(ProgressLabel.Pages(current = 50, total = 200), progress.label)
    }

    @Test
    fun `loadClubData leaves own progress null when fetch fails`() = runTest {
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns
            Result.failure(RuntimeException("Network error"))

        loadClubWithActiveSession()

        assertNull(viewModel.state.value.ownProgress)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `onSaveProgress updates own progress in state immediately`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession()
        everySuspend {
            progressRepository.createProgress(any(), any(), any(), any(), any())
        } returns Result.success(ownProgress())

        viewModel.onSaveProgress(ProgressType.PAGE, currentPage = 50, percentComplete = null, markFinished = false)

        val state = viewModel.state.value
        assertEquals("progress-1", state.ownProgress?.progressId)
        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
        assertFalse(state.isOperationInProgress)
    }

    @Test
    fun `onSaveProgress with existing entry routes to update`() = runTest {
        everySuspend { progressRepository.getProgress(any(), any(), any()) } returns
            Result.success(listOf(ownProgress()))
        loadClubWithActiveSession()
        everySuspend {
            progressRepository.updateProgress(any(), any(), any(), any(), any())
        } returns Result.success(ownProgress(status = ProgressStatus.COMPLETED))

        viewModel.onSaveProgress(ProgressType.PAGE, currentPage = 200, percentComplete = null, markFinished = true)

        assertEquals(ProgressLabel.Finished, viewModel.state.value.ownProgress?.label)
    }

    @Test
    fun `onSaveProgress failure surfaces error result`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession()
        everySuspend {
            progressRepository.createProgress(any(), any(), any(), any(), any())
        } returns Result.failure(RuntimeException("Save failed"))

        viewModel.onSaveProgress(ProgressType.PAGE, currentPage = 50, percentComplete = null, markFinished = false)

        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `onEndSession surfaces credited count and refreshes`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession(role = Role.OWNER)
        everySuspend { sessionRepository.finishSession("session-1") } returns Result.success(2)

        viewModel.onEndSession()

        assertEquals(ScreenEffect.ShowSnackbar.success(TextKey.SessionEnded(creditedCount = 2)), effects.last())
    }

    @Test
    fun `onEndSession as ADMIN succeeds`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession(role = Role.ADMIN)
        everySuspend { sessionRepository.finishSession("session-1") } returns Result.success(1)

        viewModel.onEndSession()

        assertEquals(ScreenEffect.ShowSnackbar.success(TextKey.SessionEnded(creditedCount = 1)), effects.last())
    }

    @Test
    fun `onEndSession as MEMBER is rejected`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession(role = Role.MEMBER)

        viewModel.onEndSession()

        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `onEndSession failure surfaces error result`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession(role = Role.OWNER)
        everySuspend { sessionRepository.finishSession("session-1") } returns
            Result.failure(RuntimeException("Session already finished"))

        viewModel.onEndSession()

        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    private val newBook = Book("42", "Dune", "Frank Herbert", null, 1965, null)

    /** Records the new session ID of every replaceSession call, answering each with [results] in turn. */
    private fun stubReplaceSession(results: List<Result<Session>>): List<String> {
        val newSessionIds = mutableListOf<String>()
        everySuspend { sessionRepository.replaceSession(any(), any(), any(), any(), any()) } calls { (_: String, newId: String) ->
            newSessionIds += newId
            results[newSessionIds.lastIndex]
        }
        return newSessionIds
    }

    private val replacedSession = Session(id = "session-2", clubId = "club-1", book = newBook, dueDate = null)

    @Test
    fun `onChangeBook replaces the active session and closes the sheet`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession(role = Role.ADMIN)
        stubReplaceSession(listOf(Result.success(replacedSession)))
        viewModel.onOpenModal(ClubDetailsSheet.ChangeBook)

        viewModel.onChangeBook(newBook, null)

        verifySuspend { sessionRepository.replaceSession("session-1", any(), "club-1", newBook, null) }
        assertNull(viewModel.activeModal.value)
        assertEquals(ScreenEffect.ShowSnackbar.success(TextKey.SessionUpdated), effects.last())
    }

    @Test
    fun `retrying a failed book change keeps the sheet open and reuses the session ID`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession()
        val newSessionIds = stubReplaceSession(
            listOf(Result.failure(RuntimeException("Network error")), Result.success(replacedSession))
        )
        viewModel.onOpenModal(ClubDetailsSheet.ChangeBook)

        viewModel.onChangeBook(newBook, null)

        assertEquals(ClubDetailsSheet.ChangeBook, viewModel.activeModal.value)
        assertEquals("session-1", viewModel.state.value.activeSession?.sessionId)
        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)

        viewModel.onChangeBook(newBook, null)

        assertNull(viewModel.activeModal.value)
        assertEquals(2, newSessionIds.size)
        assertEquals(1, newSessionIds.distinct().size)
    }

    @Test
    fun `reopening Change Book picks a new session ID and a fresh book search`() = runTest {
        loadClubWithActiveSession()
        val failure = Result.failure<Session>(RuntimeException("Network error"))
        val newSessionIds = stubReplaceSession(listOf(failure, failure))

        repeat(2) {
            viewModel.onOpenModal(ClubDetailsSheet.ChangeBook)
            assertEquals("", viewModel.state.value.bookSearchQuery)
            viewModel.onBookSearchQueryChange("dune")
            viewModel.onChangeBook(newBook, null)
            viewModel.onDismissModal()
        }

        assertEquals(2, newSessionIds.distinct().size)
    }

    @Test
    fun `onChangeBook as MEMBER is rejected`() = runTest {
        val effects = collectScreenEffects()
        loadClubWithActiveSession(role = Role.MEMBER)
        viewModel.onOpenModal(ClubDetailsSheet.ChangeBook)

        viewModel.onChangeBook(newBook, null)

        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    private fun twoClubs() {
        everySuspend { clubRepository.getClub("club-a") } returns Result.success(Club(id = "club-a", name = "Club A", members = emptyList()))
        everySuspend { clubRepository.getClub("club-b") } returns Result.success(Club(id = "club-b", name = "Club B", members = emptyList()))
        everySuspend { clubRepository.getClub("club-b", null, true) } returns Result.success(Club(id = "club-b", name = "Club B", members = emptyList()))
    }

    // -------------------------------------------------------------------------
    // KT-323: a failed forced refresh never removes content from the screen
    // -------------------------------------------------------------------------

    @Test
    fun `a failed forced refresh keeps the club on screen and reports via snackbar`() = runTest {
        val effects = collectScreenEffects()
        twoClubs()
        viewModel.load("club-b")
        assertEquals("Club B", viewModel.state.value.currentClubDetails?.clubName)

        everySuspend { clubRepository.getClub("club-b", null, true) } returns Result.failure(Exception("offline"))
        viewModel.refresh(forceRefresh = true)

        val state = viewModel.state.value
        assertEquals("Club B", state.currentClubDetails?.clubName)
        assertEquals(null, state.error)
        assertEquals(false, state.isLoading)
        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `a failed first load still shows the error page`() = runTest {
        twoClubs()
        everySuspend { clubRepository.getClub("club-a") } returns Result.failure(Exception("offline"))

        viewModel.load("club-a")

        assertEquals(null, viewModel.state.value.currentClubDetails)
        assertNotNull(viewModel.state.value.error)
    }

    // -------------------------------------------------------------------------
    // KT-323 follow-ups: list row patch and in-progress indicator
    // -------------------------------------------------------------------------

    private fun ownedClub(clubId: String, name: String) = Club(
        id = clubId, name = name, serverId = null, discordChannel = null,
        members = emptyList(), activeSession = null, pastSessions = emptyList(),
        shameList = emptyList(), role = Role.OWNER
    )

    @Test
    fun `load retries a club that failed to load`() = runTest {
        everySuspend { clubRepository.getClub("club-1") } returns Result.failure(Exception("offline"))
        viewModel.load("club-1")
        everySuspend { clubRepository.getClub("club-1") } returns Result.success(ownedClub("club-1", "Back Online"))

        viewModel.load("club-1")

        assertEquals("Back Online", viewModel.state.value.currentClubDetails?.clubName)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `the in-progress indicator stays on until the post-mutation refetch finishes`() = runTest {
        val effects = collectScreenEffects()
        val old = ownedClub("club-1", "Old Name")
        val renamed = ownedClub("club-1", "New Name")
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(Member(id = "default-member-id", userId = "u1", name = "Alice", clubs = listOf(old)))
        everySuspend { clubRepository.getClub("club-1") } returns Result.success(old)
        everySuspend { clubRepository.getClub("club-1", forceRefresh = true) } calls {
            delay(1_000)
            Result.success(renamed)
        }
        everySuspend { clubRepository.updateClub(clubId = "club-1", name = "New Name") } returns Result.success(renamed)
        viewModel.load("club-1")

        viewModel.onUpdateClubName("New Name")

        // The success message is already visible, but the refetch is still running
        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
        assertEquals(true, viewModel.state.value.isOperationInProgress)

        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.isOperationInProgress)
        assertEquals("New Name", viewModel.state.value.currentClubDetails?.clubName)
    }

    // ========================================
    // KT-344: CACHE-BACKED RELOAD AFTER DISCUSSION CHANGES
    // ========================================

    private fun clubWithActiveSession(clubId: String) = Club(
        id = clubId, name = "Some Club", serverId = null, discordChannel = null,
        members = emptyList(),
        activeSession = Session(
            id = "session-1",
            clubId = clubId,
            book = Book(id = "b1", title = "Dune", author = "Frank Herbert", edition = null, year = 1965, isbn = null),
            dueDate = null,
            discussions = emptyList()
        ),
        pastSessions = emptyList(), shameList = emptyList(), role = Role.OWNER
    )

    @Test
    fun `onCreateDiscussion reloads the club from cache instead of forcing a refetch`() = runTest {
        val effects = collectScreenEffects()
        val clubId = "club-1"
        val club = clubWithActiveSession(clubId)
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { discussionRepository.createDiscussion(any(), any(), any(), any()) } returns Result.success(
            Discussion(id = "d1", sessionId = "session-1", title = "Ch. 1", date = LocalDateTime(2026, 12, 1, 19, 0))
        )
        viewModel.load(clubId)

        viewModel.onCreateDiscussion("Ch. 1", "Discord", LocalDateTime(2026, 12, 1, 19, 0))

        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
        assertEquals(false, viewModel.state.value.isOperationInProgress)
        verifySuspend(VerifyMode.not) { clubRepository.getClub(clubId, forceRefresh = true) }
    }

    @Test
    fun `cache-backed reload keeps the club on screen while it runs`() = runTest {
        val clubId = "club-1"
        val club = clubWithActiveSession(clubId)
        val member = Member(id = "default-member-id", userId = "u1", name = "Alice", booksRead = 0, clubs = listOf(club))
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.success(member)
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)
        everySuspend { discussionRepository.deleteDiscussion(any()) } returns Result.success(Unit)
        viewModel.load(clubId)
        val shownBefore = viewModel.state.value.currentClubDetails
        val seen = mutableListOf<Boolean>()
        val collector = backgroundScope.launch { viewModel.state.collect { seen += it.currentClubDetails != null } }

        viewModel.onDeleteDiscussion("d1")

        assertTrue(shownBefore != null)
        assertEquals(false, seen.contains(false), "Club details should never be cleared during the reload")
        collector.cancel()
    }

    // ========================================
    // KT-362: VIEWMODEL-DRIVEN SHEETS AND DIALOGS
    // ========================================

    /** Loads [ownedClub] "club-1" and stubs a rename to "New Name" with [renameResult]. */
    private fun stubRename(renameResult: Result<Club>) {
        val old = ownedClub("club-1", "Old Name")
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(Member(id = "default-member-id", userId = "u1", name = "Alice", clubs = listOf(old)))
        everySuspend { clubRepository.getClub("club-1") } returns Result.success(old)
        everySuspend { clubRepository.getClub("club-1", forceRefresh = true) } returns Result.success(old)
        everySuspend { clubRepository.updateClub(clubId = "club-1", name = "New Name") } returns renameResult
        viewModel.load("club-1")
    }

    @Test
    fun `no modal is open initially`() {
        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `onOpenModal opens the sheet and onDismissModal closes it`() = runTest {
        viewModel.onOpenModal(ClubDetailsSheet.ChangeRole("m2"))
        assertEquals(ClubDetailsSheet.ChangeRole("m2"), viewModel.activeModal.value)

        viewModel.onDismissModal()
        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `a dialog replaces the open sheet and dismissing it leaves no modal`() = runTest {
        viewModel.onOpenModal(ClubDetailsSheet.EditClub)
        viewModel.onOpenModal(ClubDetailsDialog.DeleteClub)

        assertEquals(ClubDetailsDialog.DeleteClub, viewModel.activeModal.value)

        viewModel.onDismissModal()

        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `opening Create Session starts from a fresh book search`() = runTest {
        viewModel.onBookSearchQueryChange("leftover")

        viewModel.onOpenModal(ClubDetailsSheet.CreateSession)

        assertEquals("", viewModel.state.value.bookSearchQuery)
    }

    @Test
    fun `dismissing Create Session clears the book search`() = runTest {
        viewModel.onOpenModal(ClubDetailsSheet.CreateSession)
        viewModel.onBookSearchQueryChange("dune")

        viewModel.onDismissModal()

        assertNull(viewModel.activeModal.value)
        assertEquals("", viewModel.state.value.bookSearchQuery)
    }

    @Test
    fun `a successful save closes the sheet it came from`() = runTest {
        stubRename(Result.success(ownedClub("club-1", "New Name")))
        viewModel.onOpenModal(ClubDetailsSheet.EditClub)

        viewModel.onUpdateClubName("New Name")

        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `a failed save leaves the sheet open`() = runTest {
        val effects = collectScreenEffects()
        stubRename(Result.failure(RuntimeException("Network error")))
        viewModel.onOpenModal(ClubDetailsSheet.EditClub)

        viewModel.onUpdateClubName("New Name")

        assertEquals(ClubDetailsSheet.EditClub, viewModel.activeModal.value)
        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `a save that finishes after its sheet was swapped does not close the new sheet`() = runTest {
        val old = ownedClub("club-1", "Old Name")
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(Member(id = "default-member-id", userId = "u1", name = "Alice", clubs = listOf(old)))
        everySuspend { clubRepository.getClub("club-1") } returns Result.success(old)
        everySuspend { clubRepository.getClub("club-1", forceRefresh = true) } returns Result.success(old)
        everySuspend { clubRepository.updateClub(clubId = "club-1", name = "New Name") } calls {
            delay(1_000)
            Result.success(ownedClub("club-1", "New Name"))
        }
        viewModel.load("club-1")
        viewModel.onOpenModal(ClubDetailsSheet.EditClub)

        viewModel.onUpdateClubName("New Name")
        viewModel.onDismissModal()
        viewModel.onOpenModal(ClubDetailsSheet.ShareClub)
        advanceUntilIdle()

        assertEquals(ClubDetailsSheet.ShareClub, viewModel.activeModal.value)
    }

    @Test
    fun `a second tap on Save while the first save runs is ignored`() = runTest {
        loadClubWithActiveSession()
        everySuspend { discussionRepository.createDiscussion(any(), any(), any(), any()) } calls {
            delay(1_000)
            Result.success(Discussion(id = "d1", sessionId = "session-1", title = "Ch. 1", date = LocalDateTime(2026, 12, 1, 19, 0)))
        }
        viewModel.onOpenModal(ClubDetailsSheet.CreateDiscussion)

        viewModel.onCreateDiscussion("Ch. 1", "Discord", LocalDateTime(2026, 12, 1, 19, 0))
        viewModel.onCreateDiscussion("Ch. 1", "Discord", LocalDateTime(2026, 12, 1, 19, 0))
        advanceUntilIdle()

        verifySuspend(VerifyMode.exactly(1)) { discussionRepository.createDiscussion(any(), any(), any(), any()) }
    }

    @Test
    fun `saving progress closes the progress sheet`() = runTest {
        loadClubWithActiveSession()
        everySuspend {
            progressRepository.createProgress(any(), any(), any(), any(), any())
        } returns Result.success(ownProgress())
        viewModel.onOpenModal(ClubDetailsSheet.UpdateProgress)

        viewModel.onSaveProgress(ProgressType.PAGE, currentPage = 50, percentComplete = null, markFinished = false)

        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `confirming a dialog closes it right away`() = runTest {
        loadClubWithActiveSession(role = Role.OWNER)
        everySuspend { sessionRepository.finishSession("session-1") } returns
            Result.failure(RuntimeException("Network error"))
        viewModel.onOpenModal(ClubDetailsDialog.EndSession)

        viewModel.onEndSession()

        assertNull(viewModel.activeModal.value)
    }

    // -------------------------------------------------------------------------
    // Share Club sheet: join policy and invite link
    // -------------------------------------------------------------------------

    /** Loads "club-1" with a cached read of [cached] and a forced (network) read of [remote]. */
    private fun loadClubForSharing(cached: Club, remote: Club) {
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(Member(id = "default-member-id", userId = "u1", name = "Alice", clubs = listOf(cached)))
        everySuspend { clubRepository.getClub("club-1") } returns Result.success(cached)
        everySuspend { clubRepository.getClub("club-1", forceRefresh = true) } returns Result.success(remote)
        viewModel.load("club-1")
    }

    private fun sharedClub() =
        ownedClub("club-1", "Club").copy(joinPolicy = JoinPolicy.INVITE_LINK, inviteToken = "tok-1")

    @Test
    fun `opening Share fetches the invite link when the club came from the cache`() = runTest {
        loadClubForSharing(cached = ownedClub("club-1", "Club"), remote = sharedClub())
        assertNull(viewModel.state.value.currentClubDetails?.joinPolicy)

        viewModel.onOpenModal(ClubDetailsSheet.ShareClub)

        val details = viewModel.state.value.currentClubDetails
        assertEquals(JoinPolicy.INVITE_LINK, details?.joinPolicy)
        assertEquals("$WEB_APP_URL/join/tok-1", details?.inviteUrl)
    }

    @Test
    fun `opening Share is loading until the invite link arrives`() = runTest {
        loadClubForSharing(cached = ownedClub("club-1", "Club"), remote = sharedClub())
        everySuspend { clubRepository.getClub("club-1", forceRefresh = true) } calls {
            delay(1_000)
            Result.success(sharedClub())
        }

        viewModel.onOpenModal(ClubDetailsSheet.ShareClub)
        assertTrue(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.currentClubDetails?.joinPolicy)

        advanceUntilIdle()
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(JoinPolicy.INVITE_LINK, viewModel.state.value.currentClubDetails?.joinPolicy)
    }

    @Test
    fun `opening Share does not fetch when the invite link is already loaded`() = runTest {
        loadClubForSharing(cached = sharedClub(), remote = sharedClub())

        viewModel.onOpenModal(ClubDetailsSheet.ShareClub)

        verifySuspend(VerifyMode.not) { clubRepository.getClub("club-1", forceRefresh = true) }
    }

    @Test
    fun `a quiet reload from the cache keeps the loaded invite link`() = runTest {
        loadClubForSharing(cached = sharedClub(), remote = sharedClub())
        everySuspend { clubRepository.getClub("club-1") } returns Result.success(ownedClub("club-1", "Club"))

        viewModel.load("club-1")

        val details = viewModel.state.value.currentClubDetails
        assertEquals(JoinPolicy.INVITE_LINK, details?.joinPolicy)
        assertEquals("$WEB_APP_URL/join/tok-1", details?.inviteUrl)
    }

    @Test
    fun `a forced refresh that falls back to the cache drops the old invite link`() = runTest {
        // What the repository returns offline: a success, without the fields the cache never has
        loadClubForSharing(cached = sharedClub(), remote = ownedClub("club-1", "Club"))

        viewModel.refresh(forceRefresh = true)

        val details = viewModel.state.value.currentClubDetails
        assertNotNull(details)
        assertNull(details.joinPolicy)
        assertNull(details.inviteUrl)
    }

    private companion object {
        const val WEB_APP_URL = "https://app.kluvs.xyz"
        const val INVITE_URL = "https://app.kluvs.com/join/abc123"
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    /** Collects every navigation command sent from here on. */
    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }

    private fun List<ScreenEffect>.lastSnackbar() = last() as ScreenEffect.ShowSnackbar
}
