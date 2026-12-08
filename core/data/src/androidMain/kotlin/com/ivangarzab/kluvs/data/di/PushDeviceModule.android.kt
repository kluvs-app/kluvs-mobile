package com.ivangarzab.kluvs.data.di

import android.content.Context
import com.ivangarzab.kluvs.data.local.source.AndroidPushDeviceDataSource
import com.ivangarzab.kluvs.data.local.source.PushDeviceDataSource
import org.koin.dsl.module

actual val pushDeviceModule = module {
    single<PushDeviceDataSource> { AndroidPushDeviceDataSource(get<Context>()) }
}
