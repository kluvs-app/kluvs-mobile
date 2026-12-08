package com.ivangarzab.kluvs.di

import com.ivangarzab.kluvs.notifications.provider.PushProviderCallbacks
import org.koin.dsl.module

/**
 * iOS entry point for [initKoin]: also registers the Swift-implemented
 * [PushProviderCallbacks] (Firebase Messaging and `UNUserNotificationCenter`), which the
 * iOS `notificationsPlatformModule` reads the push token and notification permission through.
 */
fun initKoin(pushProviderCallbacks: PushProviderCallbacks) = initKoin {
    modules(module { single<PushProviderCallbacks> { pushProviderCallbacks } })
}
