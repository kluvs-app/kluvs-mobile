package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.kluvs.api.models.DeviceTokenRequestDto
import com.ivangarzab.kluvs.api.models.DeviceTokenResponseDto
import com.ivangarzab.kluvs.data.remote.api.DeviceTokenService
import com.ivangarzab.kluvs.model.AppError
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeviceTokenRemoteDataSourceTest {

    private lateinit var service: DeviceTokenService
    private lateinit var dataSource: DeviceTokenRemoteDataSource

    private val request = DeviceTokenRequestDto(token = "token-1", platform = DeviceTokenRequestDto.Platform.android)

    @BeforeTest
    fun setup() {
        service = mock<DeviceTokenService>()
        dataSource = DeviceTokenRemoteDataSourceImpl(service)
    }

    @Test
    fun `registerToken succeeds when the backend confirms`() = runTest {
        everySuspend { service.register(request) } returns DeviceTokenResponseDto(success = true)

        assertTrue(dataSource.registerToken(request).isSuccess)
    }

    @Test
    fun `registerToken fails as Unknown when the backend reports no success`() = runTest {
        everySuspend { service.register(request) } returns DeviceTokenResponseDto(success = false)

        assertEquals(AppError.Unknown, dataSource.registerToken(request).exceptionOrNull())
    }

    @Test
    fun `registerToken classifies a thrown failure as an AppError`() = runTest {
        everySuspend { service.register(request) } throws IllegalStateException("unexpected body")

        assertEquals(AppError.Unknown, dataSource.registerToken(request).exceptionOrNull())
    }

    @Test
    fun `unregisterToken succeeds when the call does`() = runTest {
        everySuspend { service.unregister("token-1") } returns Unit

        assertTrue(dataSource.unregisterToken("token-1").isSuccess)
    }

    @Test
    fun `unregisterToken classifies a failure as an AppError`() = runTest {
        everySuspend { service.unregister("token-1") } throws AppError.Forbidden

        assertEquals(AppError.Forbidden, dataSource.unregisterToken("token-1").exceptionOrNull())
    }
}
