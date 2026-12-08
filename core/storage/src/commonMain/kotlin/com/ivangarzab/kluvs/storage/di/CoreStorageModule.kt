package com.ivangarzab.kluvs.storage.di

import com.ivangarzab.kluvs.storage.DataStoreLocalStorage
import com.ivangarzab.kluvs.storage.LocalStorage
import com.ivangarzab.kluvs.storage.createPreferencesDataStore
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Koin module for on-device storage: [LocalStorage] for local settings and flags, and
 * [com.ivangarzab.kluvs.storage.SecureStorage] for secrets.
 */
val coreStorageModule = module {
    includes(storagePlatformModule)

    // One DataStore for the whole app: DataStore fails when two are active on the same file
    single<LocalStorage> {
        DataStoreLocalStorage(createPreferencesDataStore(get<String>(named(LOCAL_STORAGE_PATH))))
    }
}

/** Qualifier of the absolute path of [LocalStorage]'s file, bound by [storagePlatformModule]. */
internal const val LOCAL_STORAGE_PATH = "localStoragePath"

/** Binds the platform's [com.ivangarzab.kluvs.storage.SecureStorage] and [LocalStorage]'s file path. */
expect val storagePlatformModule: Module
