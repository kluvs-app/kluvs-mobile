package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.NotificationPreferencesDto
import com.ivangarzab.kluvs.api.models.NotificationPreferencesUpdateDto
import com.ivangarzab.kluvs.model.NotificationPreferences

/**
 * Maps a [NotificationPreferencesDto] from the API to a [NotificationPreferences] domain model.
 */
fun NotificationPreferencesDto.toDomain(): NotificationPreferences {
    return NotificationPreferences(
        discussionReminders = discussionReminders,
        newDiscussion = newDiscussion,
        sessionStarted = sessionStarted,
        memberJoined = memberJoined
    )
}

/**
 * Maps [NotificationPreferences] to an update payload that sets every field.
 */
fun NotificationPreferences.toUpdateDto(): NotificationPreferencesUpdateDto {
    return NotificationPreferencesUpdateDto(
        discussionReminders = discussionReminders,
        newDiscussion = newDiscussion,
        sessionStarted = sessionStarted,
        memberJoined = memberJoined
    )
}
