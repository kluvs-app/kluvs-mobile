package com.ivangarzab.kluvs.model

/**
 * Which kinds of push notification the signed-in user receives. All are on for a user who has
 * never changed them.
 */
data class NotificationPreferences(
    val discussionReminders: Boolean = true,
    val newDiscussion: Boolean = true,
    val newDiscussionPost: Boolean = true,
    val sessionStarted: Boolean = true,
    val memberJoined: Boolean = true
)
