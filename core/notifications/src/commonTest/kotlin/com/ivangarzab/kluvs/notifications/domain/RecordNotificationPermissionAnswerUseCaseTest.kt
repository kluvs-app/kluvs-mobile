package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.PushNotificationManager
import dev.mokkery.MockMode
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class RecordNotificationPermissionAnswerUseCaseTest {

    private val pushNotificationManager = mock<PushNotificationManager>(MockMode.autoUnit)
    private val recordAnswer = RecordNotificationPermissionAnswerUseCase(pushNotificationManager)

    @Test
    fun `hands a grant to the manager`() = runTest {
        recordAnswer(granted = true)

        verifySuspend { pushNotificationManager.onPermissionAnswered(true) }
    }

    @Test
    fun `hands a denial to the manager`() = runTest {
        recordAnswer(granted = false)

        verifySuspend { pushNotificationManager.onPermissionAnswered(false) }
    }
}
