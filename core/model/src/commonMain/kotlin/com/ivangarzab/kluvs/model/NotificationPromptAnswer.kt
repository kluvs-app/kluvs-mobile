package com.ivangarzab.kluvs.model

/**
 * How the user answered the app's own notification pre-prompt (shown before the system one).
 */
enum class NotificationPromptAnswer {
    /** Went on to the system prompt, whatever they answer there. Never pre-prompted again. */
    ACCEPTED,
    /** "Not now": asked again after a cooldown. */
    NOT_NOW
}
