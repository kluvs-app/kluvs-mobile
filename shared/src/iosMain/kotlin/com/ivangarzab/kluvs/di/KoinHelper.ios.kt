package com.ivangarzab.kluvs.di

import com.ivangarzab.kluvs.data.local.source.PushDeviceCallbackDataSource
import org.koin.dsl.module

/**
 * iOS entry point for [initKoin]: also registers the Swift-implemented
 * [PushDeviceCallbackDataSource] (Firebase Messaging and `UNUserNotificationCenter`), which the
 * iOS `pushDeviceModule` reads the push token and notification permission through.
 */
fun initKoin(pushDeviceDataSource: PushDeviceCallbackDataSource) = initKoin {
    modules(module { single<PushDeviceCallbackDataSource> { pushDeviceDataSource } })
}
