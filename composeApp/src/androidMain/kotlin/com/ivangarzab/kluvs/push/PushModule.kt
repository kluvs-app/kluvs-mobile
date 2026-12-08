package com.ivangarzab.kluvs.push

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Android-only push notification classes. The shared `PushNotificationManager` is in `:shared`'s app module. */
val pushModule = module {
    single { PushNotificationPresenter(androidContext()) }
}
