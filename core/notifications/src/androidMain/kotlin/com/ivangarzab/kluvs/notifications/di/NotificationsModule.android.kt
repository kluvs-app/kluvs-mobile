package com.ivangarzab.kluvs.notifications.di

import android.content.Context
import com.ivangarzab.kluvs.notifications.android.PushNotificationPresenter
import com.ivangarzab.kluvs.notifications.provider.AndroidPushProvider
import com.ivangarzab.kluvs.notifications.provider.PushProvider
import com.ivangarzab.kluvs.storage.LocalStorage
import org.koin.dsl.module

actual val notificationsPlatformModule = module {
    single<PushProvider> { AndroidPushProvider(get<Context>(), get<LocalStorage>()) }
    // Created at start: creates the notification channels before FCM shows anything on them
    single(createdAtStart = true) { PushNotificationPresenter(get<Context>()).apply { createChannels() } }
}
