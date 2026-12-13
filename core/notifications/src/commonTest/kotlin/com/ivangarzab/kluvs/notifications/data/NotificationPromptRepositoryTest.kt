package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.kluvs.storage.LocalStorage
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class NotificationPromptRepositoryTest {

    private lateinit var localStorage: LocalStorage
    private lateinit var repository: NotificationPromptRepository

    @BeforeTest
    fun setup() {
        localStorage = mock<LocalStorage>()
        everySuspend { localStorage.getLong(any()) } returns null
        everySuspend { localStorage.setLong(any(), any()) } returns Unit
        repository = NotificationPromptRepositoryImpl(localStorage)
    }

    @Test
    fun `nothing stored reads as never snoozed`() = runTest {
        assertNull(repository.getSnoozedAt())
    }

    @Test
    fun `setSnoozedAt is read back by getSnoozedAt`() = runTest {
        val at = Instant.fromEpochMilliseconds(1_700_000_000_000)

        repository.setSnoozedAt(at)
        verifySuspend { localStorage.setLong("notification_prompt_snoozed_at", 1_700_000_000_000) }

        everySuspend { localStorage.getLong("notification_prompt_snoozed_at") } returns 1_700_000_000_000
        assertEquals(at, repository.getSnoozedAt())
    }

    @Test
    fun `a storage failure reads as never snoozed and writes never throw`() = runTest {
        everySuspend { localStorage.getLong(any()) } throws IllegalStateException("storage unavailable")
        everySuspend { localStorage.setLong(any(), any()) } throws IllegalStateException("storage unavailable")

        assertNull(repository.getSnoozedAt())
        repository.setSnoozedAt(Instant.fromEpochMilliseconds(0))
    }
}
