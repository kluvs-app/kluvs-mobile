package com.ivangarzab.kluvs.storage.di

import com.ivangarzab.kluvs.storage.IosSecureStorage
import com.ivangarzab.kluvs.storage.LOCAL_STORAGE_FILE_NAME
import com.ivangarzab.kluvs.storage.SecureStorage
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual val storagePlatformModule = module {
    single<SecureStorage> { IosSecureStorage() }
    // In the app container, so it goes away with the app (unlike the Keychain)
    single(named(LOCAL_STORAGE_PATH)) { documentDirectory() + "/$LOCAL_STORAGE_FILE_NAME" }
}

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    return requireNotNull(documentDirectory?.path)
}
