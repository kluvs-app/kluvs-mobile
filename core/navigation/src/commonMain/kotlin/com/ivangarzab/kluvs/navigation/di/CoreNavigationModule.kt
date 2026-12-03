package com.ivangarzab.kluvs.navigation.di

import com.ivangarzab.kluvs.navigation.Navigator
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val coreNavigationModule = module {
    singleOf(::Navigator)
}
