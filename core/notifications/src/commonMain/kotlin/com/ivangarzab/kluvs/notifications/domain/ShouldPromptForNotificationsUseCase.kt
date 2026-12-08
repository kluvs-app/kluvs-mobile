package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepository
import com.ivangarzab.kluvs.model.NotificationPermission
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.ExperimentalTime

/**
 * UseCase that decides whether to show the app's notification pre-prompt, which leads to the
 * system permission prompt. True only when all of these hold:
 * - the system permission hasn't been answered yet ([NotificationPermission.NOT_DETERMINED]); when it
 *   is already granted or denied, the system prompt can't appear, so the pre-prompt would lead nowhere
 * - the user hasn't gone on to the system prompt before ([NotificationPromptRepository.hasAccepted])
 * - their last "Not now" was at least [cooldown] ago, or never happened
 * - they're in at least one club whose active session has a discussion scheduled in the future
 *
 * Fails closed: when the clubs can't be read, it doesn't prompt.
 *
 * @param authRepository For the signed-in user
 * @param memberRepository For the user's clubs
 * @param clubRepository For each club's active session and its discussions
 * @param notificationPromptRepository For how the user answered the pre-prompt before
 * @param pushNotificationManager For the system's notification permission
 * @param clock The current time
 * @param cooldown How long a "Not now" holds off the pre-prompt
 */
@OptIn(ExperimentalTime::class)
class ShouldPromptForNotificationsUseCase(
    private val authRepository: AuthRepository,
    private val memberRepository: MemberRepository,
    private val clubRepository: ClubRepository,
    private val notificationPromptRepository: NotificationPromptRepository,
    private val pushNotificationManager: PushNotificationManager,
    private val clock: Clock = Clock.System,
    private val cooldown: Duration = NOT_NOW_COOLDOWN
) {
    suspend operator fun invoke(): Boolean {
        val permission = pushNotificationManager.getPermission()
        if (permission != NotificationPermission.NOT_DETERMINED) {
            Bark.d("Not prompting for notifications: permission already $permission")
            return false
        }
        if (notificationPromptRepository.hasAccepted()) {
            Bark.d("Not prompting for notifications: already prompted")
            return false
        }
        val now = clock.now()
        val snoozedAt = notificationPromptRepository.getSnoozedAt()
        if (snoozedAt != null && now < snoozedAt + cooldown) {
            Bark.d("Not prompting for notifications: \"Not now\" cooldown runs until ${snoozedAt + cooldown}")
            return false
        }
        val userId = authRepository.currentUser.value?.id ?: return false
        return hasUpcomingDiscussion(userId, now.toLocalDateTime(TimeZone.currentSystemDefault()))
    }

    private suspend fun hasUpcomingDiscussion(userId: String, now: LocalDateTime): Boolean {
        val clubs = memberRepository.getMemberByUserId(userId).getOrElse { error ->
            Bark.w("Could not read the user's clubs (User ID: $userId). Not prompting for notifications.", error)
            return false
        }.clubs.orEmpty()

        val clubWithUpcoming = clubs.firstOrNull { club ->
            clubRepository.getClub(club.id).getOrNull()
                ?.activeSession
                ?.discussions
                ?.any { it.date > now } == true
        }
        if (clubWithUpcoming == null) {
            Bark.d("Not prompting for notifications: no upcoming discussion (User ID: $userId)")
            return false
        }
        Bark.i("Prompting for notifications: upcoming discussion in club (ID: ${clubWithUpcoming.id})")
        return true
    }

    companion object {
        val NOT_NOW_COOLDOWN: Duration = 14.days
    }
}
