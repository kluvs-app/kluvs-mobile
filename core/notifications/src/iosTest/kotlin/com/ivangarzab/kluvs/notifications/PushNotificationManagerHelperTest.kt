package com.ivangarzab.kluvs.notifications

import dev.mokkery.MockMode
import dev.mokkery.mock
import dev.mokkery.verify
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class PushNotificationManagerHelperTest {

    private lateinit var manager: PushNotificationManager
    private lateinit var helper: PushNotificationManagerHelper

    @BeforeTest
    fun setup() {
        manager = mock<PushNotificationManager>(MockMode.autoUnit)
        startKoin {
            modules(module { single<PushNotificationManager> { manager } })
        }
        helper = PushNotificationManagerHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `onPushTokenChanged hands the token to the manager`() {
        helper.onPushTokenChanged("new-token")

        verify { manager.onPushTokenChanged("new-token") }
    }

    @Test
    fun `onNotificationOpened hands the data to the manager`() {
        val data = mapOf("type" to "member_joined", "club_id" to "club-1")

        helper.onNotificationOpened(data)

        verify { manager.onNotificationOpened(data) }
    }
}
