package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepository
import com.ivangarzab.kluvs.model.NotificationPromptAnswer
import dev.mokkery.MockMode
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class RecordNotificationPromptAnswerUseCaseTest {

    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = now
    }
    private lateinit var notificationPromptRepository: NotificationPromptRepository
    private lateinit var recordAnswer: RecordNotificationPromptAnswerUseCase

    @BeforeTest
    fun setup() {
        notificationPromptRepository = mock<NotificationPromptRepository>(MockMode.autoUnit)
        recordAnswer = RecordNotificationPromptAnswerUseCase(notificationPromptRepository, clock)
    }

    @Test
    fun `accepting marks the prompt as accepted`() {
        recordAnswer(NotificationPromptAnswer.ACCEPTED)

        verify { notificationPromptRepository.setAccepted() }
        verify(VerifyMode.not) { notificationPromptRepository.setSnoozedAt(any()) }
    }

    @Test
    fun `not now starts the cooldown from now`() {
        recordAnswer(NotificationPromptAnswer.NOT_NOW)

        verify { notificationPromptRepository.setSnoozedAt(now) }
        verify(VerifyMode.not) { notificationPromptRepository.setAccepted() }
    }
}
