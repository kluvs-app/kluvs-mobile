package com.ivangarzab.kluvs.notifications.di

import android.content.Context
import com.ivangarzab.kluvs.notifications.android.PushNotificationPresenter
import com.ivangarzab.kluvs.notifications.data.device.AndroidPushDeviceDataSource
import com.ivangarzab.kluvs.notifications.data.device.PushDeviceDataSource
import org.koin.dsl.module

actual val notificationsPlatformModule = module {
    single<PushDeviceDataSource> { AndroidPushDeviceDataSource(get<Context>()) }
    // Created at start: creates the notification channel before FCM shows anything on it
    single(createdAtStart = true) { PushNotificationPresenter(get<Context>()).apply { createChannel() } }
}
