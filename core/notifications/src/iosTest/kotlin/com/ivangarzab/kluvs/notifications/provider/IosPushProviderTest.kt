package com.ivangarzab.kluvs.notifications.provider

import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IosPushProviderTest {

    /** Stands in for Swift's `PushNotificationManager`. */
    private class FakeProviderCallbacks(
        private val token: String?,
        private val permission: NotificationPermission
    ) : PushProviderCallbacks {
        override fun getToken(onResult: (String?) -> Unit) = onResult(token)
        override fun getPermission(onResult: (NotificationPermission) -> Unit) = onResult(permission)
    }

    @Test
    fun `platform is iOS`() {
        val provider = IosPushProvider(FakeProviderCallbacks(null, NotificationPermission.NOT_DETERMINED))

        assertEquals(PushPlatform.IOS, provider.platform)
    }

    @Test
    fun `getToken returns the token Swift reports`() = runTest {
        val provider = IosPushProvider(FakeProviderCallbacks("fcm-token", NotificationPermission.GRANTED))

        assertEquals("fcm-token", provider.getToken())
    }

    @Test
    fun `getToken returns null when Swift has no token`() = runTest {
        val provider = IosPushProvider(FakeProviderCallbacks(null, NotificationPermission.GRANTED))

        assertNull(provider.getToken())
    }

    @Test
    fun `getPermission returns the permission Swift reports`() = runTest {
        val provider = IosPushProvider(FakeProviderCallbacks(null, NotificationPermission.DENIED))

        assertEquals(NotificationPermission.DENIED, provider.getPermission())
    }
}
