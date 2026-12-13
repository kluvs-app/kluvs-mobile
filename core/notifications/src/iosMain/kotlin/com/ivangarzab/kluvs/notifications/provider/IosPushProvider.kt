package com.ivangarzab.kluvs.notifications.provider

import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * The iOS push device as Swift reads it. Firebase Messaging and `UNUserNotificationCenter` are
 * Swift/Objective-C APIs that Kotlin doesn't link against, so Swift implements this
 * (`PushNotificationDelegate`) and hands it to `initKoin(pushProviderCallbacks:)` at launch.
 *
 * Callback-based, because Swift can't implement Kotlin `suspend` functions. Each callback must be
 * called exactly once, on any thread, and never throw: null when there's no token,
 * [NotificationPermission.NOT_DETERMINED] when the permission can't be read.
 */
interface PushProviderCallbacks {

    /** Reads the device's FCM token. */
    fun getToken(onResult: (String?) -> Unit)

    /** Reads the system notification permission. */
    fun getPermission(onResult: (NotificationPermission) -> Unit)
}

/**
 * The iOS [PushProvider]: FCM tokens (over APNs), read through the Swift-implemented
 * [PushProviderCallbacks].
 */
internal class IosPushProvider(
    private val native: PushProviderCallbacks
) : PushProvider {

    override val platform: PushPlatform = PushPlatform.IOS

    override suspend fun getToken(): String? = suspendCancellableCoroutine { continuation ->
        native.getToken { token -> if (continuation.isActive) continuation.resume(token) }
    }

    override suspend fun getPermission(): NotificationPermission = suspendCancellableCoroutine { continuation ->
        native.getPermission { permission -> if (continuation.isActive) continuation.resume(permission) }
    }
}
