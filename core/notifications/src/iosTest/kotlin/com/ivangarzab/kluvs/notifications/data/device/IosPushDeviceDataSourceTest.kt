package com.ivangarzab.kluvs.notifications.data.device

import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IosPushDeviceDataSourceTest {

    /** Stands in for Swift's `PushNotificationManager`. */
    private class FakeCallbackDataSource(
        private val token: String?,
        private val permission: NotificationPermission
    ) : PushDeviceCallbackDataSource {
        override fun getToken(onResult: (String?) -> Unit) = onResult(token)
        override fun getPermission(onResult: (NotificationPermission) -> Unit) = onResult(permission)
    }

    @Test
    fun `platform is iOS`() {
        val dataSource = IosPushDeviceDataSource(FakeCallbackDataSource(null, NotificationPermission.NOT_DETERMINED))

        assertEquals(PushPlatform.IOS, dataSource.platform)
    }

    @Test
    fun `getToken returns the token Swift reports`() = runTest {
        val dataSource = IosPushDeviceDataSource(FakeCallbackDataSource("fcm-token", NotificationPermission.GRANTED))

        assertEquals("fcm-token", dataSource.getToken())
    }

    @Test
    fun `getToken returns null when Swift has no token`() = runTest {
        val dataSource = IosPushDeviceDataSource(FakeCallbackDataSource(null, NotificationPermission.GRANTED))

        assertNull(dataSource.getToken())
    }

    @Test
    fun `getPermission returns the permission Swift reports`() = runTest {
        val dataSource = IosPushDeviceDataSource(FakeCallbackDataSource(null, NotificationPermission.DENIED))

        assertEquals(NotificationPermission.DENIED, dataSource.getPermission())
    }
}
