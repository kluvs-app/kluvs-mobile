package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * UseCase that unregisters this device's push token, so the member stops getting push
 * notifications here. Call it right before signing out, while the session can still authorize
 * the request.
 *
 * Never fails, never throws, and gives up after [timeout]: signing out must always go ahead.
 * A failure is logged only.
 *
 * @param pushTokenRepository Repository for the device's push token
 * @param timeout How long sign-out may wait for the backend
 */
class UnregisterPushTokenUseCase(
    private val pushTokenRepository: PushTokenRepository,
    private val timeout: Duration = UNREGISTER_TIMEOUT
) {
    suspend operator fun invoke() {
        try {
            val token = pushTokenRepository.getDeviceToken()
            if (token == null) {
                Bark.d("Skipping push token unregistration: the device has no push token")
                return
            }
            val result = withTimeoutOrNull(timeout) { pushTokenRepository.unregister(token) }
            when {
                result == null -> Bark.w("Push token unregistration took over $timeout. Signing out anyway.")
                result.isFailure -> Bark.w("Push token unregistration failed. Signing out anyway.", result.exceptionOrNull())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.w("Push token unregistration failed unexpectedly. Signing out anyway.", e)
        }
    }

    companion object {
        val UNREGISTER_TIMEOUT: Duration = 3.seconds
    }
}
