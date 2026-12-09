package com.ivangarzab.kluvs.di

import com.ivangarzab.kluvs.app.AppCoordinator
import com.ivangarzab.kluvs.app.ConnectivityCoordinator
import com.ivangarzab.kluvs.app.PendingJoinCoordinator
import com.ivangarzab.kluvs.auth.di.authFeatureModule
import com.ivangarzab.kluvs.auth.di.coreAuthModule
import com.ivangarzab.kluvs.books.di.booksFeatureModule
import com.ivangarzab.kluvs.clubs.di.clubsFeatureModule
import com.ivangarzab.kluvs.data.di.coreDataModule
import com.ivangarzab.kluvs.join.di.joinFeatureModule
import com.ivangarzab.kluvs.member.di.memberFeatureModule
import com.ivangarzab.kluvs.settings.di.settingsFeatureModule
import com.ivangarzab.kluvs.network.di.coreNetworkModule
import com.ivangarzab.kluvs.navigation.HomeNavigation
import com.ivangarzab.kluvs.navigation.di.coreNavigationModule
import com.ivangarzab.kluvs.notifications.di.coreNotificationsModule
import com.ivangarzab.kluvs.presentation.di.corePresentationModule
import com.ivangarzab.kluvs.storage.di.coreStorageModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/**
 * The purpose of this function is to initialize [org.koin.core.Koin] and all of its relevant modules.
 */
fun initKoin(appDeclaration: KoinAppDeclaration = {}) = startKoin {
    appDeclaration()
    modules(
        appModule,
        // core modules
        coreNetworkModule,
        coreStorageModule,
        coreDataModule,
        coreNotificationsModule,
        coreNavigationModule,
        corePresentationModule,
        coreAuthModule,
        //feature modules
        authFeatureModule,
        clubsFeatureModule,
        memberFeatureModule,
        settingsFeatureModule,
        booksFeatureModule,
        joinFeatureModule
    )
}

fun initKoin() = initKoin {}

private val appModule = module {
    single<CoroutineScope> {
        CoroutineScope(SupervisorJob())
    }
    // Cross-platform navigation ViewModel
    // Singleton - survives navigation
    // Also tells push notifications when a tapped one's screen can open (Home shows)
    singleOf(::AppCoordinator) { bind<HomeNavigation>() }
    // Singleton - survives navigation, needed to resume a join after sign-in
    singleOf(::PendingJoinCoordinator)
    // Singleton - forwards connectivity state to the shell (offline banner)
    singleOf(::ConnectivityCoordinator)
}