package com.ivangarzab.kluvs.notifications.data.remote

import com.ivangarzab.kluvs.api.models.NotificationPreferencesDto
import com.ivangarzab.kluvs.api.models.NotificationPreferencesUpdateDto
import com.ivangarzab.kluvs.model.NotificationPreferences

/**
 * Maps a [NotificationPreferencesDto] from the API to a [NotificationPreferences] domain model.
 */
internal fun NotificationPreferencesDto.toDomain(): NotificationPreferences {
    return NotificationPreferences(
        discussionReminders = discussionReminders,
        newDiscussion = newDiscussion,
        newDiscussionPost = newDiscussionPost,
        sessionStarted = sessionStarted,
        memberJoined = memberJoined
    )
}

/**
 * Maps [NotificationPreferences] to an update payload that sets every field.
 */
internal fun NotificationPreferences.toUpdateDto(): NotificationPreferencesUpdateDto {
    return NotificationPreferencesUpdateDto(
        discussionReminders = discussionReminders,
        newDiscussion = newDiscussion,
        newDiscussionPost = newDiscussionPost,
        sessionStarted = sessionStarted,
        memberJoined = memberJoined
    )
}
