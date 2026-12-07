package com.ivangarzab.kluvs.data.di

import com.ivangarzab.kluvs.data.local.source.IosPushDeviceDataSource
import com.ivangarzab.kluvs.data.local.source.PushDeviceCallbackDataSource
import com.ivangarzab.kluvs.data.local.source.PushDeviceDataSource
import org.koin.dsl.module

/**
 * Binds the iOS [PushDeviceDataSource]. Its [PushDeviceCallbackDataSource] comes from Swift: the
 * app registers it when it starts Koin (`initKoin(pushDeviceDataSource:)` in `:shared`).
 */
actual val pushDeviceModule = module {
    single<PushDeviceDataSource> { IosPushDeviceDataSource(get<PushDeviceCallbackDataSource>()) }
}
