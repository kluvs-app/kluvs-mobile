package com.ivangarzab.kluvs.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Migration from database version 9 to 10.
 *
 * Replaces the `book_enrichment` cache table, keyed by Google Books ID and author, with
 * `book_details`, keyed by Kluvs book ID. Old rows aren't converted: they lack most of what the
 * book page now shows, and a book without a `book_details` row is simply fetched on first open.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `book_enrichment`")
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `book_details` (
                `bookId` TEXT NOT NULL,
                `detailJson` TEXT NOT NULL,
                `lastFetchedAt` INTEGER NOT NULL,
                PRIMARY KEY(`bookId`)
            )
            """.trimIndent()
        )
    }
}
