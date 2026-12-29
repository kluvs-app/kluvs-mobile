package com.ivangarzab.kluvs.database.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals

class Migration8To9Test {

    private fun SQLiteConnection.count(sql: String): Int =
        prepare(sql).use { statement ->
            statement.step()
            statement.getLong(0).toInt()
        }

    @Test
    fun `migration drops the servers table and keeps cached clubs`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.use {
            it.execSQL("CREATE TABLE `servers` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `lastFetchedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            it.execSQL(
                """
                CREATE TABLE `clubs` (`id` TEXT NOT NULL, `serverId` TEXT, `name` TEXT NOT NULL, `discordChannel` TEXT,
                    `foundedDate` TEXT, `lastFetchedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))
                """.trimIndent()
            )
            it.execSQL("INSERT INTO `servers` VALUES ('s1', 'Server', 5)")
            it.execSQL("INSERT INTO `clubs` VALUES ('c1', 's1', 'Club', NULL, NULL, 5)")

            MIGRATION_8_9.migrate(it)

            assertEquals(0, it.count("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'servers'"))
            assertEquals(1, it.count("SELECT COUNT(*) FROM `clubs` WHERE `serverId` = 's1'"))
        }
    }
}
