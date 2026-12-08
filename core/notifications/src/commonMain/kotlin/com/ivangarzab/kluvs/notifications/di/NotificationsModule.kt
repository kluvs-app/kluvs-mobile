package com.ivangarzab.kluvs.notifications.di

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.auth.persistence.SecureStorage
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.navigation.NavigationReadiness
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.notifications.PushNotificationManagerImpl
import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepository
import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepositoryImpl
import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepository
import com.ivangarzab.kluvs.notifications.data.NotificationPromptRepositoryImpl
import com.ivangarzab.kluvs.notifications.data.PushTokenRepository
import com.ivangarzab.kluvs.notifications.data.PushTokenRepositoryImpl
import com.ivangarzab.kluvs.notifications.data.device.PushDeviceDataSource
import com.ivangarzab.kluvs.notifications.data.remote.DeviceTokenRemoteDataSource
import com.ivangarzab.kluvs.notifications.data.remote.DeviceTokenRemoteDataSourceImpl
import com.ivangarzab.kluvs.notifications.data.remote.DeviceTokenService
import com.ivangarzab.kluvs.notifications.data.remote.DeviceTokenServiceImpl
import com.ivangarzab.kluvs.notifications.data.remote.NotificationPreferencesRemoteDataSource
import com.ivangarzab.kluvs.notifications.data.remote.NotificationPreferencesRemoteDataSourceImpl
import com.ivangarzab.kluvs.notifications.data.remote.NotificationPreferencesService
import com.ivangarzab.kluvs.notifications.data.remote.NotificationPreferencesServiceImpl
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.notifications.domain.RecordNotificationPermissionAnswerUseCase
import com.ivangarzab.kluvs.notifications.domain.RecordNotificationPromptAnswerUseCase
import com.ivangarzab.kluvs.notifications.domain.ResolveNotificationDestinationUseCase
import com.ivangarzab.kluvs.notifications.domain.ShouldPromptForNotificationsUseCase
import com.ivangarzab.kluvs.notifications.domain.UnregisterPushTokenUseCase
import com.ivangarzab.kluvs.notifications.domain.UpdateNotificationPreferencesUseCase
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.CoroutineScope
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.ExperimentalTime

/**
 * Push notifications: the [PushNotificationManager] and everything behind it, plus the UseCases
 * features call. Needs a [NavigationReadiness] and the app-wide [CoroutineScope] from the app.
 */
@OptIn(ExperimentalTime::class)
val coreNotificationsModule = module {
    // The push provider's device side - platform-specific module
    includes(notificationsPlatformModule)

    // Services and remote data sources
    single<DeviceTokenService> { DeviceTokenServiceImpl(get<SupabaseClient>()) }
    single<NotificationPreferencesService> { NotificationPreferencesServiceImpl(get<SupabaseClient>()) }
    single<DeviceTokenRemoteDataSource> { DeviceTokenRemoteDataSourceImpl(get<DeviceTokenService>()) }
    single<NotificationPreferencesRemoteDataSource> {
        NotificationPreferencesRemoteDataSourceImpl(get<NotificationPreferencesService>())
    }

    // Repositories
    single<PushTokenRepository> {
        PushTokenRepositoryImpl(get<DeviceTokenRemoteDataSource>(), get<PushDeviceDataSource>())
    }
    single<NotificationPreferencesRepository> {
        NotificationPreferencesRepositoryImpl(
            get<NotificationPreferencesRemoteDataSource>(),
            get<AuthRepository>(),
            get<CachePolicy>()
        )
    }
    single<NotificationPromptRepository> { NotificationPromptRepositoryImpl(get<SecureStorage>()) }

    // Created at start: registers the push token after every sign-in, from launch
    single<PushNotificationManager>(createdAtStart = true) {
        PushNotificationManagerImpl(
            authRepository = get<AuthRepository>(),
            navigationReadiness = get<NavigationReadiness>(),
            navigator = get<Navigator>(),
            pushTokenRepository = get<PushTokenRepository>(),
            resolveNotificationDestination = ResolveNotificationDestinationUseCase(),
            scope = get<CoroutineScope>()
        )
    }

    // Use Cases features call
    factory { GetNotificationPermissionUseCase(get<PushNotificationManager>()) }
    factory { RecordNotificationPermissionAnswerUseCase(get<PushNotificationManager>()) }
    factory { UnregisterPushTokenUseCase(get<PushNotificationManager>()) }
    factory { RecordNotificationPromptAnswerUseCase(get<NotificationPromptRepository>()) }
    factory { GetNotificationPreferencesUseCase(get<NotificationPreferencesRepository>()) }
    factory { UpdateNotificationPreferencesUseCase(get<NotificationPreferencesRepository>()) }
    factory {
        ShouldPromptForNotificationsUseCase(
            authRepository = get<AuthRepository>(),
            memberRepository = get<MemberRepository>(),
            clubRepository = get<ClubRepository>(),
            notificationPromptRepository = get<NotificationPromptRepository>(),
            pushNotificationManager = get<PushNotificationManager>()
        )
    }
}

/** Binds the platform's [PushDeviceDataSource], and on Android the notification presenter. */
expect val notificationsPlatformModule: Module
