package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * UseCase that records "Not now" on the notification pre-prompt, which starts the cooldown
 * [ShouldPromptForNotificationsUseCase] checks.
 *
 * @param notificationPromptRepository Where the time is kept
 * @param clock The current time, when the cooldown starts
 */
@OptIn(ExperimentalTime::class)
class SnoozeNotificationPromptUseCase(
    private val notificationPromptRepository: NotificationPromptRepository,
    private val clock: Clock = Clock.System
) {
    suspend operator fun invoke() {
        Bark.i("Notification pre-prompt snoozed")
        notificationPromptRepository.setSnoozedAt(clock.now())
    }
}
