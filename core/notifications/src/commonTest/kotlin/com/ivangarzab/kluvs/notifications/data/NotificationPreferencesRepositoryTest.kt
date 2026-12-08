package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.cache.CacheTTL
import com.ivangarzab.kluvs.notifications.data.remote.NotificationPreferencesRemoteDataSource
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.NotificationPreferences
import com.ivangarzab.kluvs.model.User
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class NotificationPreferencesRepositoryTest {

    private lateinit var remoteDataSource: NotificationPreferencesRemoteDataSource
    private lateinit var authRepository: AuthRepository
    private lateinit var currentUser: MutableStateFlow<User?>
    private lateinit var repository: NotificationPreferencesRepository
    private var offline = false

    private var now = Instant.fromEpochMilliseconds(1_000_000_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private val allOn = NotificationPreferences()
    private val remindersOff = NotificationPreferences(discussionReminders = false)

    @BeforeTest
    fun setup() {
        remoteDataSource = mock<NotificationPreferencesRemoteDataSource>()
        authRepository = mock<AuthRepository>()
        currentUser = MutableStateFlow(user("user-1"))
        every { authRepository.currentUser } returns currentUser
        offline = false
        repository = NotificationPreferencesRepositoryImpl(
            remoteDataSource,
            authRepository,
            CachePolicy(clock = clock, isOffline = { offline }),
            clock
        )
    }

    @Test
    fun `get fetches from remote on a cache miss`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(remindersOff)

        assertEquals(remindersOff, repository.get().getOrNull())
        verifySuspend(VerifyMode.exactly(1)) { remoteDataSource.getPreferences() }
    }

    @Test
    fun `get serves fresh cached preferences without a network call`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(remindersOff)
        repository.get()

        now += 5.minutes
        val result = repository.get()

        assertEquals(remindersOff, result.getOrNull())
        verifySuspend(VerifyMode.exactly(1)) { remoteDataSource.getPreferences() }
    }

    @Test
    fun `get refetches once the cache is past its TTL`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(remindersOff)
        repository.get()

        now += CacheTTL.NOTIFICATION_PREFERENCES + 1.minutes
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(allOn)

        assertEquals(allOn, repository.get().getOrNull())
        verifySuspend(VerifyMode.exactly(2)) { remoteDataSource.getPreferences() }
    }

    @Test
    fun `get with forceRefresh skips the cache`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(remindersOff)
        repository.get()
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(allOn)

        assertEquals(allOn, repository.get(forceRefresh = true).getOrNull())
    }

    @Test
    fun `get serves stale cache when the remote fails`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(remindersOff)
        repository.get()
        everySuspend { remoteDataSource.getPreferences() } returns Result.failure(AppError.NoConnection)

        assertEquals(remindersOff, repository.get(forceRefresh = true).getOrNull())
    }

    @Test
    fun `get serves the cache without a network call when offline`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(remindersOff)
        repository.get()
        now += CacheTTL.NOTIFICATION_PREFERENCES + 1.minutes
        offline = true

        assertEquals(remindersOff, repository.get().getOrNull())
        verifySuspend(VerifyMode.exactly(1)) { remoteDataSource.getPreferences() }
    }

    @Test
    fun `get surfaces the error when nothing is cached`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.failure(AppError.ServerError)

        assertEquals(AppError.ServerError, repository.get().exceptionOrNull())
    }

    @Test
    fun `get never serves another user's cached preferences`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(remindersOff)
        repository.get()

        currentUser.value = user("user-2")
        everySuspend { remoteDataSource.getPreferences() } returns Result.failure(AppError.NoConnection)

        assertEquals(AppError.NoConnection, repository.get().exceptionOrNull())
    }

    @Test
    fun `update returns and caches what the backend stored`() = runTest {
        everySuspend { remoteDataSource.updatePreferences(remindersOff) } returns Result.success(remindersOff)

        assertEquals(remindersOff, repository.update(remindersOff).getOrNull())
        assertEquals(remindersOff, repository.get().getOrNull())
        verifySuspend(VerifyMode.not) { remoteDataSource.getPreferences() }
    }

    @Test
    fun `update passes a failure through and leaves the cache alone`() = runTest {
        everySuspend { remoteDataSource.getPreferences() } returns Result.success(allOn)
        repository.get()
        everySuspend { remoteDataSource.updatePreferences(remindersOff) } returns
            Result.failure(AppError.ValidationError("Send at least one field"))

        val result = repository.update(remindersOff)

        assertEquals(AppError.ValidationError("Send at least one field"), result.exceptionOrNull())
        assertEquals(allOn, repository.get().getOrNull())
    }

    private fun user(id: String) = User(
        id = id,
        email = "$id@example.com",
        displayName = id,
        avatarUrl = null,
        provider = AuthProvider.EMAIL
    )
}
