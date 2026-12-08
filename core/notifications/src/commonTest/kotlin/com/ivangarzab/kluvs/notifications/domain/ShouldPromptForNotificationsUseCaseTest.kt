package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepository
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.Session
import com.ivangarzab.kluvs.model.User
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class ShouldPromptForNotificationsUseCaseTest {

    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = now
    }
    private val cooldown = ShouldPromptForNotificationsUseCase.NOT_NOW_COOLDOWN

    private lateinit var authRepository: AuthRepository
    private lateinit var memberRepository: MemberRepository
    private lateinit var clubRepository: ClubRepository
    private lateinit var notificationPromptRepository: NotificationPromptRepository
    private lateinit var pushNotificationManager: PushNotificationManager
    private lateinit var currentUser: MutableStateFlow<User?>
    private lateinit var shouldPrompt: ShouldPromptForNotificationsUseCase

    private val user = User(
        id = "user-1",
        email = "user-1@example.com",
        displayName = "User",
        avatarUrl = null,
        provider = AuthProvider.EMAIL
    )

    @BeforeTest
    fun setup() {
        authRepository = mock<AuthRepository>()
        memberRepository = mock<MemberRepository>()
        clubRepository = mock<ClubRepository>()
        notificationPromptRepository = mock<NotificationPromptRepository>()
        pushNotificationManager = mock<PushNotificationManager>()
        currentUser = MutableStateFlow(user)
        every { authRepository.currentUser } returns currentUser

        // Defaults: system permission not asked yet, never answered, in one club with a discussion tomorrow
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.NOT_DETERMINED
        every { notificationPromptRepository.hasAccepted() } returns false
        every { notificationPromptRepository.getSnoozedAt() } returns null
        givenClubs(clubWithDiscussionAt("club-1", now + 1.days))

        shouldPrompt = ShouldPromptForNotificationsUseCase(
            authRepository,
            memberRepository,
            clubRepository,
            notificationPromptRepository,
            pushNotificationManager,
            clock
        )
    }

    @Test
    fun `prompts when never answered and a discussion is upcoming`() = runTest {
        assertTrue(shouldPrompt())
    }

    @Test
    fun `does not prompt when permission is already granted`() = runTest {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.GRANTED

        assertFalse(shouldPrompt())
    }

    @Test
    fun `does not prompt when permission was denied`() = runTest {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.DENIED

        assertFalse(shouldPrompt())
    }

    @Test
    fun `does not prompt once accepted`() = runTest {
        every { notificationPromptRepository.hasAccepted() } returns true

        assertFalse(shouldPrompt())
    }

    @Test
    fun `does not prompt within the not now cooldown`() = runTest {
        every { notificationPromptRepository.getSnoozedAt() } returns now - 1.days

        assertFalse(shouldPrompt())
    }

    @Test
    fun `does not prompt one millisecond before the cooldown ends`() = runTest {
        every { notificationPromptRepository.getSnoozedAt() } returns now - cooldown + 1.milliseconds

        assertFalse(shouldPrompt())
    }

    @Test
    fun `prompts again exactly when the cooldown ends`() = runTest {
        every { notificationPromptRepository.getSnoozedAt() } returns now - cooldown

        assertTrue(shouldPrompt())
    }

    @Test
    fun `the cooldown is 14 days`() {
        kotlin.test.assertEquals(14.days, cooldown)
    }

    @Test
    fun `does not prompt without an upcoming discussion`() = runTest {
        givenClubs(clubWithDiscussionAt("club-1", now - 1.days))

        assertFalse(shouldPrompt())
    }

    @Test
    fun `does not prompt when the user has no clubs`() = runTest {
        givenClubs()

        assertFalse(shouldPrompt())
    }

    @Test
    fun `does not prompt when the club has no active session`() = runTest {
        everySuspend { memberRepository.getMemberByUserId("user-1", any()) } returns
            Result.success(member(listOf(Club(id = "club-1", name = "Club"))))
        everySuspend { clubRepository.getClub("club-1", any(), any()) } returns
            Result.success(Club(id = "club-1", name = "Club", activeSession = null))

        assertFalse(shouldPrompt())
    }

    @Test
    fun `prompts when any one club has an upcoming discussion`() = runTest {
        givenClubs(
            clubWithDiscussionAt("club-1", now - 1.days),
            clubWithDiscussionAt("club-2", now + 2.days)
        )

        assertTrue(shouldPrompt())
    }

    @Test
    fun `does not prompt when the clubs cannot be read`() = runTest {
        everySuspend { memberRepository.getMemberByUserId("user-1", any()) } returns Result.failure(AppError.NoConnection)

        assertFalse(shouldPrompt())
    }

    @Test
    fun `does not prompt when signed out`() = runTest {
        currentUser.value = null

        assertFalse(shouldPrompt())
    }

    private fun givenClubs(vararg clubs: Club) {
        everySuspend { memberRepository.getMemberByUserId("user-1", any()) } returns
            Result.success(member(clubs.map { Club(id = it.id, name = it.name) }))
        clubs.forEach { club ->
            everySuspend { clubRepository.getClub(club.id, any(), any()) } returns Result.success(club)
        }
    }

    private fun member(clubs: List<Club>) = Member(id = "member-1", name = "Member", userId = "user-1", clubs = clubs)

    private fun clubWithDiscussionAt(clubId: String, at: Instant) = Club(
        id = clubId,
        name = "Club $clubId",
        activeSession = Session(
            id = "session-$clubId",
            clubId = clubId,
            book = Book(id = "book-1", title = "Book", author = "Author", isbn = null),
            dueDate = null,
            discussions = listOf(
                Discussion(
                    id = "discussion-$clubId",
                    title = "Discussion",
                    date = at.toLocalDateTime(TimeZone.currentSystemDefault())
                )
            )
        )
    )
}
