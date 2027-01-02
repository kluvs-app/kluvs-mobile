package com.ivangarzab.kluvs.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ivangarzab.kluvs.database.entities.BookDetailEntity

/**
 * Data Access Object for cached book details.
 */
@Dao
interface BookDetailDao {
    @Query("SELECT * FROM book_details WHERE bookId = :bookId")
    suspend fun getDetail(bookId: String): BookDetailEntity?

    @Query("SELECT lastFetchedAt FROM book_details WHERE bookId = :bookId")
    suspend fun getLastFetchedAt(bookId: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetails(details: List<BookDetailEntity>)

    @Query("DELETE FROM book_details WHERE bookId = :bookId")
    suspend fun deleteDetail(bookId: String)

    @Query("DELETE FROM book_details")
    suspend fun deleteAll()
}
