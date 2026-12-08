package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepository
import dev.mokkery.MockMode
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class SnoozeNotificationPromptUseCaseTest {

    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = now
    }
    private val notificationPromptRepository = mock<NotificationPromptRepository>(MockMode.autoUnit)
    private val snooze = SnoozeNotificationPromptUseCase(notificationPromptRepository, clock)

    @Test
    fun `snoozing starts the cooldown from now`() = runTest {
        snooze()

        verifySuspend { notificationPromptRepository.setSnoozedAt(now) }
    }
}
