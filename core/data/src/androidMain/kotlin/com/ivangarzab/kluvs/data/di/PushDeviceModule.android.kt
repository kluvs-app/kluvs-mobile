package com.ivangarzab.kluvs.data.di

import com.ivangarzab.kluvs.data.local.source.NoOpPushDeviceDataSource
import com.ivangarzab.kluvs.data.local.source.PushDeviceDataSource
import com.ivangarzab.kluvs.model.PushPlatform
import org.koin.dsl.module

actual val pushDeviceModule = module {
    single<PushDeviceDataSource> { NoOpPushDeviceDataSource(PushPlatform.ANDROID) }
}
