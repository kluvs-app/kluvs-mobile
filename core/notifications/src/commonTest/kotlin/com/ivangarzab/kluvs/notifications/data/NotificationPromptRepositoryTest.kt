package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.kluvs.auth.persistence.SecureStorage
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class NotificationPromptRepositoryTest {

    private lateinit var secureStorage: SecureStorage
    private lateinit var repository: NotificationPromptRepository

    @BeforeTest
    fun setup() {
        secureStorage = mock<SecureStorage>()
        every { secureStorage.get(any()) } returns null
        every { secureStorage.save(any(), any()) } returns Unit
        repository = NotificationPromptRepositoryImpl(secureStorage)
    }

    @Test
    fun `nothing stored reads as never answered`() {
        assertFalse(repository.hasAccepted())
        assertNull(repository.getSnoozedAt())
    }

    @Test
    fun `setAccepted is read back by hasAccepted`() {
        repository.setAccepted()
        verify { secureStorage.save("notification_prompt_accepted", "true") }

        every { secureStorage.get("notification_prompt_accepted") } returns "true"
        assertTrue(repository.hasAccepted())
    }

    @Test
    fun `setSnoozedAt is read back by getSnoozedAt`() {
        val at = Instant.fromEpochMilliseconds(1_700_000_000_000)

        repository.setSnoozedAt(at)
        verify { secureStorage.save("notification_prompt_snoozed_at", "1700000000000") }

        every { secureStorage.get("notification_prompt_snoozed_at") } returns "1700000000000"
        assertEquals(at, repository.getSnoozedAt())
    }

    @Test
    fun `an unreadable snooze time reads as none`() {
        every { secureStorage.get("notification_prompt_snoozed_at") } returns "not-a-number"

        assertNull(repository.getSnoozedAt())
    }

    @Test
    fun `a storage failure reads as never answered and writes never throw`() {
        every { secureStorage.get(any()) } throws IllegalStateException("keychain unavailable")
        every { secureStorage.save(any(), any()) } throws IllegalStateException("keychain unavailable")

        assertFalse(repository.hasAccepted())
        assertNull(repository.getSnoozedAt())
        repository.setAccepted()
        repository.setSnoozedAt(Instant.fromEpochMilliseconds(0))
    }
}
