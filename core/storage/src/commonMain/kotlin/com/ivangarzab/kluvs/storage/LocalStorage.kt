package com.ivangarzab.kluvs.storage

/**
 * Key-value storage for local settings and flags that aren't secret. It lives in the app's own
 * files, so uninstalling the app removes it (on Android it's also kept out of backups).
 *
 * Store secrets in [SecureStorage] instead.
 *
 * A key holds one type of value: read it with the getter for the type it was set with.
 */
interface LocalStorage {

    suspend fun getString(key: String): String?

    suspend fun setString(key: String, value: String)

    suspend fun getBoolean(key: String): Boolean?

    suspend fun setBoolean(key: String, value: Boolean)

    suspend fun getLong(key: String): Long?

    suspend fun setLong(key: String, value: Long)

    /** Removes the value stored under [key], whatever its type. */
    suspend fun remove(key: String)
}
