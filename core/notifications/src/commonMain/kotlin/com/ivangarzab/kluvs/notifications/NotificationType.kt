package com.ivangarzab.kluvs.notifications

/**
 * The kinds of push notification the server sends, as the `type` in a notification's data. On
 * Android each one is also the ID of the channel it arrives on.
 */
internal object NotificationType {
    const val NEW_DISCUSSION_POST = "new_discussion_post"
    const val DISCUSSION_REMINDER_24H = "discussion_reminder_24h"
    const val DISCUSSION_REMINDER_1H = "discussion_reminder_1h"
    const val NEW_DISCUSSION = "new_discussion"
    const val SESSION_STARTED = "session_started"
    const val MEMBER_JOINED = "member_joined"
}
