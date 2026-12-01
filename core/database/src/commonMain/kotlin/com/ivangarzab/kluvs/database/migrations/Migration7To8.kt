package com.ivangarzab.kluvs.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Migration from database version 7 to 8.
 *
 * Adds the `discussion_details` and `discussion_attendance_responses` tables, so the Discussion
 * screen can open fully from the cache (book, role, roster) instead of only its bare header.
 * Purely additive: existing data is untouched, and a discussion without a `discussion_details`
 * row is simply fetched on first open.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `discussion_details` (
                `discussionId` TEXT NOT NULL,
                `clubId` TEXT NOT NULL,
                `sessionId` TEXT,
                `title` TEXT NOT NULL,
                `scheduledAt` TEXT NOT NULL,
                `location` TEXT,
                `bookId` TEXT NOT NULL,
                `bookTitle` TEXT NOT NULL,
                `bookAuthor` TEXT,
                `bookPageCount` INTEGER,
                `bookImageUrl` TEXT,
                `myRole` TEXT NOT NULL,
                `totalMembers` INTEGER NOT NULL,
                `lastFetchedAt` INTEGER NOT NULL,
                PRIMARY KEY(`discussionId`)
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `discussion_attendance_responses` (
                `discussionId` TEXT NOT NULL,
                `memberId` TEXT NOT NULL,
                `name` TEXT,
                `status` TEXT NOT NULL,
                PRIMARY KEY(`discussionId`, `memberId`)
            )
            """.trimIndent()
        )
    }
}
