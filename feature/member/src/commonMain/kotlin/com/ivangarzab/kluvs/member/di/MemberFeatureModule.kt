package com.ivangarzab.kluvs.member.di

import com.ivangarzab.kluvs.member.domain.GetOnYourShelfUseCase
import com.ivangarzab.kluvs.member.domain.GetReadingLogUseCase
import com.ivangarzab.kluvs.member.presentation.MeViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val memberFeatureModule = module {
    // UseCases
    factoryOf(::GetOnYourShelfUseCase)
    factoryOf(::GetReadingLogUseCase)

    // ViewModels
    factoryOf(::MeViewModel)
}
