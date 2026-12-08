package com.ivangarzab.kluvs.notifications.di

import com.ivangarzab.kluvs.notifications.provider.IosPushProvider
import com.ivangarzab.kluvs.notifications.provider.PushProviderCallbacks
import com.ivangarzab.kluvs.notifications.provider.PushProvider
import org.koin.dsl.module

/**
 * Binds the iOS [PushProvider]. Its [PushProviderCallbacks] comes from Swift: the
 * app registers it when it starts Koin (`initKoin(pushProviderCallbacks:)` in `:shared`).
 */
actual val notificationsPlatformModule = module {
    single<PushProvider> { IosPushProvider(get<PushProviderCallbacks>()) }
}
