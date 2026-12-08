package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class RecordNotificationPermissionAnswerUseCaseTest {

    private lateinit var pushTokenRepository: PushTokenRepository
    private lateinit var recordAnswer: RecordNotificationPermissionAnswerUseCase

    @BeforeTest
    fun setup() {
        pushTokenRepository = mock<PushTokenRepository>(MockMode.autoUnit)
        every { pushTokenRepository.devicePlatform } returns PushPlatform.ANDROID
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.GRANTED
        everySuspend { pushTokenRepository.getDeviceToken() } returns "device-token"
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.success(Unit)
        recordAnswer = RecordNotificationPermissionAnswerUseCase(
            pushTokenRepository,
            RegisterPushTokenUseCase(pushTokenRepository)
        )
    }

    @Test
    fun `a grant records the answer and registers the device token`() = runTest {
        recordAnswer(granted = true)

        verify { pushTokenRepository.onNotificationPermissionAnswered() }
        verifySuspend { pushTokenRepository.register("device-token", PushPlatform.ANDROID) }
    }

    @Test
    fun `a denial records the answer and registers nothing`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED

        recordAnswer(granted = false)

        verify { pushTokenRepository.onNotificationPermissionAnswered() }
        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }
}
