package com.ivangarzab.kluvs.storage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Runs on a real DataStore file in each platform's temporary directory. */
class DataStoreLocalStorageTest {

    private lateinit var scope: CoroutineScope
    private lateinit var storage: LocalStorage

    @BeforeTest
    fun setup() {
        scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val path = "${temporaryDirectory()}/local_storage_test_${Random.nextLong()}.preferences_pb"
        storage = DataStoreLocalStorage(createPreferencesDataStore(path, scope))
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `a key never set reads as null`() = runTest {
        assertNull(storage.getString("missing"))
        assertNull(storage.getBoolean("missing"))
        assertNull(storage.getLong("missing"))
    }

    @Test
    fun `a string is read back`() = runTest {
        storage.setString("key", "value")

        assertEquals("value", storage.getString("key"))
    }

    @Test
    fun `a boolean is read back`() = runTest {
        storage.setBoolean("key", true)

        assertEquals(true, storage.getBoolean("key"))
    }

    @Test
    fun `a long is read back`() = runTest {
        storage.setLong("key", 1_700_000_000_000L)

        assertEquals(1_700_000_000_000L, storage.getLong("key"))
    }

    @Test
    fun `setting a key again replaces its value`() = runTest {
        storage.setLong("key", 1L)
        storage.setLong("key", 2L)

        assertEquals(2L, storage.getLong("key"))
    }

    @Test
    fun `remove clears the key whatever its type`() = runTest {
        storage.setBoolean("flag", true)
        storage.setLong("time", 1L)

        storage.remove("flag")
        storage.remove("time")

        assertNull(storage.getBoolean("flag"))
        assertNull(storage.getLong("time"))
    }

    @Test
    fun `remove leaves other keys alone`() = runTest {
        storage.setString("kept", "value")
        storage.setString("removed", "value")

        storage.remove("removed")

        assertEquals("value", storage.getString("kept"))
    }
}

/**
 * A writable folder for [DataStoreLocalStorageTest]'s DataStore files. The tests run against a
 * real file, and each platform's tests run somewhere different (Android unit tests on the JVM,
 * iOS tests in the simulator), so each one returns its own system temp folder. The files are
 * throwaway: each test uses a new random file name, and the OS clears the folder.
 */
expect fun temporaryDirectory(): String
