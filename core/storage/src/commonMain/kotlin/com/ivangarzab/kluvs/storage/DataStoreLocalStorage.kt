package com.ivangarzab.kluvs.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import okio.Path.Companion.toPath

/**
 * [LocalStorage] on DataStore Preferences. The app must hold one instance per file:
 * DataStore fails when two are active on the same file.
 */
internal class DataStoreLocalStorage(
    private val dataStore: DataStore<Preferences>
) : LocalStorage {

    override suspend fun getString(key: String): String? = read(stringPreferencesKey(key))

    override suspend fun setString(key: String, value: String) = write(stringPreferencesKey(key), value)

    override suspend fun getBoolean(key: String): Boolean? = read(booleanPreferencesKey(key))

    override suspend fun setBoolean(key: String, value: Boolean) = write(booleanPreferencesKey(key), value)

    override suspend fun getLong(key: String): Long? = read(longPreferencesKey(key))

    override suspend fun setLong(key: String, value: Long) = write(longPreferencesKey(key), value)

    override suspend fun remove(key: String) {
        dataStore.edit { preferences ->
            preferences.asMap().keys
                .filter { it.name == key }
                .forEach { preferences.remove(it) }
        }
    }

    private suspend fun <T> read(key: Preferences.Key<T>): T? = dataStore.data.first()[key]

    private suspend fun <T> write(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }
}

/**
 * File name of the app's [LocalStorage]. `.preferences_pb` is DataStore's usual extension: the
 * file holds Preferences encoded as a protocol buffer. It lives in `files/datastore/` on Android
 * and `Library/Application Support/datastore/` on iOS (see `storagePlatformModule`).
 */
internal const val LOCAL_STORAGE_FILE_NAME = "kluvs.preferences_pb"

/** Creates the DataStore behind [LocalStorage] at [path], an absolute file path. */
internal fun createPreferencesDataStore(
    path: String,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
    scope = scope,
    produceFile = { path.toPath() }
)
