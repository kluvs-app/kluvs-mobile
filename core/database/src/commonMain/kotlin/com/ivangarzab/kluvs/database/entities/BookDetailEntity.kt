package com.ivangarzab.kluvs.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity caching everything the book page shows about one book.
 *
 * The details are one JSON string rather than child tables: the database has no TypeConverters,
 * and the data is read and written as a whole. The JSON encoding lives in `:core:data`'s mappers.
 *
 * @property bookId Kluvs book ID the details were requested with. A merged book's old ID keeps its
 * own row, holding the details of the book it was merged into.
 */
@Entity(tableName = "book_details")
data class BookDetailEntity(
    @PrimaryKey val bookId: String,
    val detailJson: String,
    val lastFetchedAt: Long // Timestamp in milliseconds for TTL check
)
