package com.ivangarzab.kluvs.presentation.di

import org.koin.core.module.Module
import org.koin.dsl.module

val corePresentationModule = module {
    // PlatformEffectHandler - platform-specific module
    includes(platformEffectHandlerModule)
}

expect val platformEffectHandlerModule: Module
