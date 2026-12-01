package com.ivangarzab.kluvs.database.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Migration7To8Test {

    private fun SQLiteConnection.count(table: String): Int =
        prepare("SELECT COUNT(*) FROM `$table`").use { statement ->
            statement.step()
            statement.getLong(0).toInt()
        }

    private fun SQLiteConnection.columns(table: String): List<String> =
        prepare("PRAGMA table_info(`$table`)").use { statement ->
            buildList {
                while (statement.step()) add(statement.getText(1))
            }
        }

    /** The version 7 tables the migration must leave alone: what a user's discussion already has cached. */
    private fun SQLiteConnection.createVersion7Tables() {
        execSQL(
            """
            CREATE TABLE `discussion_notes` (`discussionId` TEXT NOT NULL, `id` TEXT NOT NULL, `memberId` TEXT NOT NULL,
                `content` TEXT NOT NULL, `visibility` TEXT NOT NULL, `createdAt` TEXT, `updatedAt` TEXT,
                `lastFetchedAt` INTEGER NOT NULL, PRIMARY KEY(`discussionId`))
            """.trimIndent()
        )
        execSQL(
            """
            CREATE TABLE `discussion_attendance` (`discussionId` TEXT NOT NULL, `status` TEXT NOT NULL,
                `lastFetchedAt` INTEGER NOT NULL, PRIMARY KEY(`discussionId`))
            """.trimIndent()
        )
        execSQL("INSERT INTO `discussion_notes` VALUES ('d1', 'n1', 'm1', 'My thoughts', 'PRIVATE', NULL, NULL, 5)")
        execSQL("INSERT INTO `discussion_attendance` VALUES ('d1', 'YES', 5)")
    }

    @Test
    fun `migration keeps existing discussion notes and RSVPs`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.use {
            it.createVersion7Tables()

            MIGRATION_7_8.migrate(it)

            assertEquals(1, it.count("discussion_notes"))
            assertEquals(1, it.count("discussion_attendance"))
        }
    }

    @Test
    fun `migration adds the empty discussion detail tables`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.use {
            it.createVersion7Tables()

            MIGRATION_7_8.migrate(it)

            assertEquals(0, it.count("discussion_details"))
            assertEquals(0, it.count("discussion_attendance_responses"))
            assertEquals(
                listOf(
                    "discussionId", "clubId", "sessionId", "title", "scheduledAt", "location", "bookId", "bookTitle",
                    "bookAuthor", "bookPageCount", "bookImageUrl", "myRole", "totalMembers", "lastFetchedAt"
                ),
                it.columns("discussion_details")
            )
            assertEquals(listOf("discussionId", "memberId", "name", "status"), it.columns("discussion_attendance_responses"))
        }
    }

    @Test
    fun `migrated tables accept a detail and its roster`() {
        val connection = BundledSQLiteDriver().open(":memory:")
        connection.use {
            MIGRATION_7_8.migrate(it)

            it.execSQL("INSERT INTO `discussion_details` VALUES ('d1', 'c1', 's1', 'Part One', '2026-08-01T18:00', NULL, '7', 'Dune', NULL, NULL, NULL, 'MEMBER', 3, 5)")
            it.execSQL("INSERT INTO `discussion_attendance_responses` VALUES ('d1', 'm2', 'Ana', 'YES')")

            assertTrue(it.count("discussion_details") == 1 && it.count("discussion_attendance_responses") == 1)
        }
    }
}
