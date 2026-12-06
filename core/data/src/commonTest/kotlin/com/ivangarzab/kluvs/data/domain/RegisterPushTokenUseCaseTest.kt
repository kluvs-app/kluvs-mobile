package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class RegisterPushTokenUseCaseTest {

    private lateinit var pushTokenRepository: PushTokenRepository
    private lateinit var registerPushToken: RegisterPushTokenUseCase

    @BeforeTest
    fun setup() {
        pushTokenRepository = mock<PushTokenRepository>()
        every { pushTokenRepository.devicePlatform } returns PushPlatform.ANDROID
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.GRANTED
        everySuspend { pushTokenRepository.getDeviceToken() } returns "device-token"
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.success(Unit)
        registerPushToken = RegisterPushTokenUseCase(pushTokenRepository)
    }

    @Test
    fun `registers the device token when permission is granted`() = runTest {
        registerPushToken()

        verifySuspend { pushTokenRepository.register("device-token", PushPlatform.ANDROID) }
    }

    @Test
    fun `registers the given token instead of reading the device's`() = runTest {
        registerPushToken("fresh-token")

        verifySuspend { pushTokenRepository.register("fresh-token", PushPlatform.ANDROID) }
        verifySuspend(VerifyMode.not) { pushTokenRepository.getDeviceToken() }
    }

    @Test
    fun `skips registration when permission is denied`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED

        registerPushToken()

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `skips registration when permission was never asked`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.NOT_DETERMINED

        registerPushToken("fresh-token")

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `skips registration when the device has no token`() = runTest {
        everySuspend { pushTokenRepository.getDeviceToken() } returns null

        registerPushToken()

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `a failed registration does not throw`() = runTest {
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.failure(AppError.ServerError)

        registerPushToken()
    }

    @Test
    fun `a registration that throws does not throw`() = runTest {
        everySuspend { pushTokenRepository.register(any(), any()) } throws IllegalStateException("boom")

        registerPushToken()
    }
}
