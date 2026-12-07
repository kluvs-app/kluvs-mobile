package com.ivangarzab.kluvs.data.di

import android.content.Context
import com.ivangarzab.kluvs.data.local.source.AndroidPushDeviceDataSource
import com.ivangarzab.kluvs.data.local.source.PushDeviceDataSource
import org.koin.dsl.bind
import org.koin.dsl.module

actual val pushDeviceModule = module {
    // Also resolvable as itself, so the app can record that the runtime permission was requested
    single { AndroidPushDeviceDataSource(get<Context>()) } bind PushDeviceDataSource::class
}
