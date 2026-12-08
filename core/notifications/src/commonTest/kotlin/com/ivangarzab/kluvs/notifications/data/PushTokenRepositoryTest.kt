package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.kluvs.api.models.DeviceTokenRequestDto
import com.ivangarzab.kluvs.notifications.data.device.PushDeviceDataSource
import com.ivangarzab.kluvs.notifications.data.remote.DeviceTokenRemoteDataSource
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PushTokenRepositoryTest {

    private lateinit var remoteDataSource: DeviceTokenRemoteDataSource
    private lateinit var pushDeviceDataSource: PushDeviceDataSource
    private lateinit var repository: PushTokenRepository

    @BeforeTest
    fun setup() {
        remoteDataSource = mock<DeviceTokenRemoteDataSource>()
        pushDeviceDataSource = mock<PushDeviceDataSource>()
        every { pushDeviceDataSource.platform } returns PushPlatform.IOS
        repository = PushTokenRepositoryImpl(remoteDataSource, pushDeviceDataSource)
    }

    @Test
    fun `register sends the token with its platform`() = runTest {
        everySuspend { remoteDataSource.registerToken(any()) } returns Result.success(Unit)

        val result = repository.register("token-1", PushPlatform.ANDROID)

        assertTrue(result.isSuccess)
        verifySuspend {
            remoteDataSource.registerToken(
                DeviceTokenRequestDto(token = "token-1", platform = DeviceTokenRequestDto.Platform.android)
            )
        }
    }

    @Test
    fun `register maps iOS to the ios platform`() = runTest {
        everySuspend { remoteDataSource.registerToken(any()) } returns Result.success(Unit)

        repository.register("token-1", PushPlatform.IOS)

        verifySuspend {
            remoteDataSource.registerToken(
                DeviceTokenRequestDto(token = "token-1", platform = DeviceTokenRequestDto.Platform.ios)
            )
        }
    }

    @Test
    fun `register passes a failure through`() = runTest {
        everySuspend { remoteDataSource.registerToken(any()) } returns Result.failure(AppError.Unauthorized)

        val result = repository.register("token-1", PushPlatform.ANDROID)

        assertEquals(AppError.Unauthorized, result.exceptionOrNull())
    }

    @Test
    fun `unregister delegates to remote`() = runTest {
        everySuspend { remoteDataSource.unregisterToken("token-1") } returns Result.success(Unit)

        val result = repository.unregister("token-1")

        assertTrue(result.isSuccess)
        verifySuspend { remoteDataSource.unregisterToken("token-1") }
    }

    @Test
    fun `unregister passes a failure through`() = runTest {
        everySuspend { remoteDataSource.unregisterToken("token-1") } returns Result.failure(AppError.NoConnection)

        assertEquals(AppError.NoConnection, repository.unregister("token-1").exceptionOrNull())
    }

    @Test
    fun `devicePlatform comes from the platform`() {
        assertEquals(PushPlatform.IOS, repository.devicePlatform)
    }

    @Test
    fun `getDeviceToken returns the platform token`() = runTest {
        everySuspend { pushDeviceDataSource.getToken() } returns "token-1"

        assertEquals("token-1", repository.getDeviceToken())
    }

    @Test
    fun `getDeviceToken returns null when the platform throws`() = runTest {
        everySuspend { pushDeviceDataSource.getToken() } throws IllegalStateException("no Firebase")

        assertNull(repository.getDeviceToken())
    }

    @Test
    fun `getNotificationPermission returns the platform permission`() = runTest {
        everySuspend { pushDeviceDataSource.getPermission() } returns NotificationPermission.DENIED

        assertEquals(NotificationPermission.DENIED, repository.getNotificationPermission())
    }

    @Test
    fun `getNotificationPermission is not determined when the platform throws`() = runTest {
        everySuspend { pushDeviceDataSource.getPermission() } throws IllegalStateException("boom")

        assertEquals(NotificationPermission.NOT_DETERMINED, repository.getNotificationPermission())
    }
}
