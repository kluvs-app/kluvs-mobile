package com.ivangarzab.kluvs.database.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals

class Migration9To10Test {

    private fun SQLiteConnection.count(sql: String): Int =
        prepare(sql).use { statement ->
            statement.step()
            statement.getLong(0).toInt()
        }

    @Test
    fun `migration replaces book_enrichment with book_details and keeps cached books`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.use {
            it.execSQL(
                """
                CREATE TABLE `book_enrichment` (`cacheKey` TEXT NOT NULL, `volumeInfoJson` TEXT, `authorJson` TEXT,
                    `authorBooksJson` TEXT NOT NULL, `lastFetchedAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))
                """.trimIndent()
            )
            it.execSQL("CREATE TABLE `books` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, PRIMARY KEY(`id`))")
            it.execSQL("INSERT INTO `book_enrichment` VALUES ('goog|Tolkien', NULL, NULL, '[]', 5)")
            it.execSQL("INSERT INTO `books` VALUES ('42', 'The Hobbit')")

            MIGRATION_9_10.migrate(it)

            assertEquals(0, it.count("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'book_enrichment'"))
            assertEquals(1, it.count("SELECT COUNT(*) FROM `books` WHERE `id` = '42'"))
            it.execSQL("INSERT INTO `book_details` (`bookId`, `detailJson`, `lastFetchedAt`) VALUES ('42', '{}', 5)")
            assertEquals(1, it.count("SELECT COUNT(*) FROM `book_details`"))
        }
    }
}
