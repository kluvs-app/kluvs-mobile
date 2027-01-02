package com.ivangarzab.kluvs.database

import androidx.room.RoomDatabase
import com.ivangarzab.kluvs.database.migrations.MIGRATION_1_2
import com.ivangarzab.kluvs.database.migrations.MIGRATION_2_3
import com.ivangarzab.kluvs.database.migrations.MIGRATION_3_4
import com.ivangarzab.kluvs.database.migrations.MIGRATION_4_5
import com.ivangarzab.kluvs.database.migrations.MIGRATION_5_6
import com.ivangarzab.kluvs.database.migrations.MIGRATION_6_7
import com.ivangarzab.kluvs.database.migrations.MIGRATION_7_8
import com.ivangarzab.kluvs.database.migrations.MIGRATION_8_9
import com.ivangarzab.kluvs.database.migrations.MIGRATION_9_10
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * Platform-agnostic database instantiation function.
 * Takes a platform-specific builder and configures the database with:
 * - IO dispatcher for query coroutines
 * - Platform-specific driver (handled in platform implementations)
 */
fun getKluvsDatabase(
    builder: RoomDatabase.Builder<KluvsDatabaseImpl>
): KluvsDatabase {
    return builder
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

internal const val DATABASE_NAME = "kluvs.db"