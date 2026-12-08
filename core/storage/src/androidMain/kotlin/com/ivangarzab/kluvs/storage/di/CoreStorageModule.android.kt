package com.ivangarzab.kluvs.storage.di

import android.content.Context
import com.ivangarzab.kluvs.storage.AndroidSecureStorage
import com.ivangarzab.kluvs.storage.LOCAL_STORAGE_FILE_NAME
import com.ivangarzab.kluvs.storage.SecureStorage
import org.koin.core.qualifier.named
import org.koin.dsl.module

actual val storagePlatformModule = module {
    single<SecureStorage> { AndroidSecureStorage(get()) }
    // Excluded from backups by composeApp's res/xml backup rules: keep the paths in sync
    single(named(LOCAL_STORAGE_PATH)) {
        get<Context>().filesDir.resolve("datastore/$LOCAL_STORAGE_FILE_NAME").absolutePath
    }
}
