package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.PushNotificationManager
import dev.mokkery.MockMode
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class UnregisterPushTokenUseCaseTest {

    private val pushNotificationManager = mock<PushNotificationManager>(MockMode.autoUnit)

    @Test
    fun `unregisters the device through the manager`() = runTest {
        UnregisterPushTokenUseCase(pushNotificationManager)()

        verifySuspend { pushNotificationManager.unregisterDevice() }
    }
}
