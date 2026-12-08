package com.ivangarzab.kluvs.notifications.di

import com.ivangarzab.kluvs.notifications.data.device.IosPushDeviceDataSource
import com.ivangarzab.kluvs.notifications.data.device.PushDeviceCallbackDataSource
import com.ivangarzab.kluvs.notifications.data.device.PushDeviceDataSource
import org.koin.dsl.module

/**
 * Binds the iOS [PushDeviceDataSource]. Its [PushDeviceCallbackDataSource] comes from Swift: the
 * app registers it when it starts Koin (`initKoin(pushDeviceDataSource:)` in `:shared`).
 */
actual val notificationsPlatformModule = module {
    single<PushDeviceDataSource> { IosPushDeviceDataSource(get<PushDeviceCallbackDataSource>()) }
}
