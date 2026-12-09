package com.ivangarzab.kluvs.storage.di

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.storage.IosSecureStorage
import com.ivangarzab.kluvs.storage.LOCAL_STORAGE_FILE_NAME
import com.ivangarzab.kluvs.storage.SecureStorage
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

actual val storagePlatformModule = module {
    single<SecureStorage> { IosSecureStorage() }
    // In the app container, so it goes away with the app (unlike the Keychain)
    single(named(LOCAL_STORAGE_PATH)) { localStorageDirectory() + "/$LOCAL_STORAGE_FILE_NAME" }
}

/**
 * `Library/Application Support/datastore/`, created if missing and excluded from iCloud and
 * computer backups, so a restored phone starts with no local flags, like Android.
 */
@OptIn(ExperimentalForeignApi::class)
private fun localStorageDirectory(): String {
    val fileManager = NSFileManager.defaultManager
    val applicationSupport = fileManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    val directory = requireNotNull(applicationSupport?.URLByAppendingPathComponent("datastore"))
    fileManager.createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null)
    if (!directory.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)) {
        Bark.w("Could not exclude the local storage directory from backups (Path: ${directory.path})")
    }
    return requireNotNull(directory.path)
}
