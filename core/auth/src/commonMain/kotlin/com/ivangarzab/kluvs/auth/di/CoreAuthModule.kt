package com.ivangarzab.kluvs.auth.di

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.auth.domain.AuthRepositoryImpl
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.auth.remote.AuthService
import com.ivangarzab.kluvs.auth.remote.AuthServiceImpl
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.storage.SecureStorage
import io.github.jan.supabase.SupabaseClient
import org.koin.dsl.module

/**
 * Koin module for authentication dependencies.
 *
 * Provides:
 * - AuthService (Supabase Auth wrapper)
 * - AuthRepository (Auth state management)
 *
 * Needs [SecureStorage] from `coreStorageModule`.
 */
val coreAuthModule = module {

    // AuthService - wraps Supabase Auth
    single<AuthService> {
        AuthServiceImpl(get<SupabaseClient>())
    }

    // AuthRepository - manages auth state and token storage
    single<AuthRepository> {
        AuthRepositoryImpl(
            authService = get<AuthService>(),
            secureStorage = get<SecureStorage>()
        )
    }

    // Auth UseCases
    factory<SignOutUseCase> {
        SignOutUseCase(
            authRepository = get<AuthRepository>(),
            database = get<KluvsDatabase>()
        )
    }
}