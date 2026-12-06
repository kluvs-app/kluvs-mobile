package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.model.AppError
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class UnregisterPushTokenUseCaseTest {

    private lateinit var pushTokenRepository: PushTokenRepository
    private lateinit var unregisterPushToken: UnregisterPushTokenUseCase

    @BeforeTest
    fun setup() {
        pushTokenRepository = mock<PushTokenRepository>()
        everySuspend { pushTokenRepository.getDeviceToken() } returns "device-token"
        everySuspend { pushTokenRepository.unregister(any()) } returns Result.success(Unit)
        unregisterPushToken = UnregisterPushTokenUseCase(pushTokenRepository)
    }

    @Test
    fun `unregisters the device token`() = runTest {
        unregisterPushToken()

        verifySuspend { pushTokenRepository.unregister("device-token") }
    }

    @Test
    fun `does nothing when the device has no token`() = runTest {
        everySuspend { pushTokenRepository.getDeviceToken() } returns null

        unregisterPushToken()

        verifySuspend(VerifyMode.not) { pushTokenRepository.unregister(any()) }
    }

    @Test
    fun `a failed unregistration does not throw`() = runTest {
        everySuspend { pushTokenRepository.unregister(any()) } returns Result.failure(AppError.Unauthorized)

        unregisterPushToken()
    }

    @Test
    fun `an unregistration that throws does not throw`() = runTest {
        everySuspend { pushTokenRepository.unregister(any()) } throws IllegalStateException("boom")

        unregisterPushToken()
    }

    @Test
    fun `gives up on a hung unregistration after the timeout`() = runTest {
        everySuspend { pushTokenRepository.unregister(any()) } calls { awaitCancellation() }

        unregisterPushToken()

        assertEquals(UnregisterPushTokenUseCase.UNREGISTER_TIMEOUT.inWholeMilliseconds, currentTime)
    }
}
