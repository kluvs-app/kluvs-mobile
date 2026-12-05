package com.ivangarzab.kluvs.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for everything the Discussion screen shows about one discussion beyond its roster,
 * note and own RSVP (those live in their own tables). A row here means the detail was fetched
 * completely, so it is the marker a cached detail is complete.
 *
 * The discussion's own fields are kept here too: the `discussions` table belongs to the club cache
 * and loses its rows when the club refreshes, so it can't be the only copy.
 */
@Entity(tableName = "discussion_details")
data class DiscussionDetailEntity(
    @PrimaryKey val discussionId: String,
    val clubId: String,
    val sessionId: String?,
    val title: String,
    val scheduledAt: String, // ISO-8601 datetime string
    val location: String?,
    val bookId: String,
    val bookTitle: String,
    val bookAuthor: String?,
    val bookPageCount: Int?,
    val bookImageUrl: String?,
    val myRole: String, // Role enum name
    val totalMembers: Int,
    val lastFetchedAt: Long // Timestamp in milliseconds for TTL check
)
