package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.storage.LocalStorage
import kotlinx.coroutines.CancellationException
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Repository for the state of the app's notification pre-prompt on this device: when the user
 * last chose "Not now". Whether they went on to the system prompt needs no record here: the
 * system permission keeps that answer.
 *
 * Kept on the device across sign-outs, since the system permission it leads to is per device.
 */
@OptIn(ExperimentalTime::class)
interface NotificationPromptRepository {

    /** When the user last chose "Not now", or null if they never did. */
    suspend fun getSnoozedAt(): Instant?

    suspend fun setSnoozedAt(at: Instant)
}

/**
 * Implementation of [NotificationPromptRepository] on [LocalStorage], so it goes away with the app.
 * A read that fails reads as "never answered"; a write that fails is logged and dropped.
 */
@OptIn(ExperimentalTime::class)
internal class NotificationPromptRepositoryImpl(
    private val localStorage: LocalStorage
) : NotificationPromptRepository {

    override suspend fun getSnoozedAt(): Instant? =
        try {
            localStorage.getLong(KEY_SNOOZED_AT)?.let { Instant.fromEpochMilliseconds(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to read notification prompt state (Key: $KEY_SNOOZED_AT). Treating it as unset.", e)
            null
        }

    override suspend fun setSnoozedAt(at: Instant) {
        try {
            localStorage.setLong(KEY_SNOOZED_AT, at.toEpochMilliseconds())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to save notification prompt state (Key: $KEY_SNOOZED_AT).", e)
        }
    }

    private companion object {
        const val KEY_SNOOZED_AT = "notification_prompt_snoozed_at"
    }
}
