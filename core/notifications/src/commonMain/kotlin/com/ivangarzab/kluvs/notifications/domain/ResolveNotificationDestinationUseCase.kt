package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.notifications.NotificationType

/**
 * UseCase that picks the screen a tapped push notification opens, from the notification's data
 * payload (`type`, `club_id`, and `discussion_id` when it's about a discussion):
 * - `discussion_reminder_24h`, `discussion_reminder_1h`, `new_discussion`,
 *   `new_discussion_post`: [Destination.Discussion] (the club's [Destination.ClubDetails] when
 *   the payload has no `discussion_id`)
 * - `session_started`: [Destination.ClubDetails]
 * - `member_joined`: [Destination.ClubDetails], which lists the club's members
 *
 * Returns null, so the app just opens, for an unknown type or a payload without `club_id`.
 */
internal class ResolveNotificationDestinationUseCase {

    operator fun invoke(payload: Map<String, String>): Destination? {
        val clubId = payload[KEY_CLUB_ID]?.takeIf { it.isNotBlank() } ?: return null
        return when (payload[KEY_TYPE]) {
            NotificationType.DISCUSSION_REMINDER_24H,
            NotificationType.DISCUSSION_REMINDER_1H,
            NotificationType.NEW_DISCUSSION,
            NotificationType.NEW_DISCUSSION_POST -> {
                val discussionId = payload[KEY_DISCUSSION_ID]?.takeIf { it.isNotBlank() }
                if (discussionId != null) {
                    Destination.Discussion(clubId = clubId, discussionId = discussionId)
                } else {
                    Destination.ClubDetails(clubId)
                }
            }
            NotificationType.SESSION_STARTED, NotificationType.MEMBER_JOINED -> Destination.ClubDetails(clubId)
            else -> null
        }
    }

    private companion object {
        const val KEY_TYPE = "type"
        const val KEY_CLUB_ID = "club_id"
        const val KEY_DISCUSSION_ID = "discussion_id"
    }
}
