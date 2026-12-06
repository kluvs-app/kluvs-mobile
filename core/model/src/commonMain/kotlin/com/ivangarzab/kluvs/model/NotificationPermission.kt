package com.ivangarzab.kluvs.model

/**
 * The system's notification permission for this app, as the platform reports it.
 */
enum class NotificationPermission {
    GRANTED,
    DENIED,
    /** Never asked yet (iOS before the system prompt, Android 13+ before the runtime request). */
    NOT_DETERMINED
}
