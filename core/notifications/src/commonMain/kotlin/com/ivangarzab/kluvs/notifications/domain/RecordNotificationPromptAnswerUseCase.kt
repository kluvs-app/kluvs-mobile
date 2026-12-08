package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepository
import com.ivangarzab.kluvs.model.NotificationPromptAnswer
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * UseCase that records how the user answered the notification pre-prompt, for
 * [ShouldPromptForNotificationsUseCase]: [NotificationPromptAnswer.ACCEPTED] stops it for good,
 * [NotificationPromptAnswer.NOT_NOW] starts its cooldown.
 *
 * @param notificationPromptRepository Where the answer is kept
 * @param clock The current time, when the cooldown starts
 */
@OptIn(ExperimentalTime::class)
class RecordNotificationPromptAnswerUseCase(
    private val notificationPromptRepository: NotificationPromptRepository,
    private val clock: Clock = Clock.System
) {
    operator fun invoke(answer: NotificationPromptAnswer) {
        Bark.i("Notification pre-prompt answered: $answer")
        when (answer) {
            NotificationPromptAnswer.ACCEPTED -> notificationPromptRepository.setAccepted()
            NotificationPromptAnswer.NOT_NOW -> notificationPromptRepository.setSnoozedAt(clock.now())
        }
    }
}
