package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.persistence.SecureStorage
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Repository for the state of the app's notification pre-prompt on this device: whether the user
 * went on to the system prompt, and when they last chose "Not now".
 *
 * Kept on the device across sign-outs, since the system permission it leads to is per device.
 */
@OptIn(ExperimentalTime::class)
interface NotificationPromptRepository {

    /** Whether the user went on from the pre-prompt to the system prompt. */
    fun hasAccepted(): Boolean

    /** When the user last chose "Not now", or null if they never did. */
    fun getSnoozedAt(): Instant?

    fun setAccepted()

    fun setSnoozedAt(at: Instant)
}

/**
 * Implementation of [NotificationPromptRepository] on [SecureStorage], the app's key-value store.
 * A read that fails reads as "never answered"; a write that fails is logged and dropped.
 */
@OptIn(ExperimentalTime::class)
internal class NotificationPromptRepositoryImpl(
    private val secureStorage: SecureStorage
) : NotificationPromptRepository {

    override fun hasAccepted(): Boolean = read(KEY_ACCEPTED) == true.toString()

    override fun getSnoozedAt(): Instant? =
        read(KEY_SNOOZED_AT)?.toLongOrNull()?.let { Instant.fromEpochMilliseconds(it) }

    override fun setAccepted() {
        write(KEY_ACCEPTED, true.toString())
    }

    override fun setSnoozedAt(at: Instant) {
        write(KEY_SNOOZED_AT, at.toEpochMilliseconds().toString())
    }

    private fun read(key: String): String? =
        try {
            secureStorage.get(key)
        } catch (e: Exception) {
            Bark.e("Failed to read notification prompt state (Key: $key). Treating it as unset.", e)
            null
        }

    private fun write(key: String, value: String) {
        try {
            secureStorage.save(key, value)
        } catch (e: Exception) {
            Bark.e("Failed to save notification prompt state (Key: $key).", e)
        }
    }

    private companion object {
        const val KEY_ACCEPTED = "notification_prompt_accepted"
        const val KEY_SNOOZED_AT = "notification_prompt_snoozed_at"
    }
}
