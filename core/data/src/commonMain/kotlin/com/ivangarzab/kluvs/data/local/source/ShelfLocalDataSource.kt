package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.local.mappers.toDomain
import com.ivangarzab.kluvs.data.local.mappers.toEntity
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.model.ShelfEntry
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.model.ShelfStatus

/**
 * Local data source for Shelf entries.
 * Handles CRUD operations with the local Room database.
 */
interface ShelfLocalDataSource {
    suspend fun getShelf(): List<ShelfEntry>
    suspend fun getShelfEntry(bookId: String): ShelfEntry?
    suspend fun insertShelfEntry(entry: ShelfEntry)

    /** Replaces the whole cached shelf with [entries], so books removed elsewhere don't linger. */
    suspend fun replaceShelf(entries: List<ShelfEntry>)

    /**
     * Writes a book the member just put on [shelf] into the cached shelf. The entry takes the age
     * of the cached shelf: a newer one would make the whole shelf count as just fetched. With no
     * shelf cached it writes nothing, since one entry would pass for the whole shelf.
     */
    suspend fun assignShelf(bookId: String, shelf: ShelfStatus)
    suspend fun deleteShelfEntry(bookId: String)
    suspend fun getLastFetchedAt(bookId: String): Long?
    suspend fun deleteAll()
}

/**
 * Implementation of [ShelfLocalDataSource] using Room database.
 */
class ShelfLocalDataSourceImpl(
    private val database: KluvsDatabase
) : ShelfLocalDataSource {

    private val shelfDao = database.shelfDao()
    private val bookDao = database.bookDao()

    override suspend fun getShelf(): List<ShelfEntry> {
        return shelfDao.getShelf().mapNotNull { entry ->
            val bookEntity = bookDao.getBook(entry.bookId) ?: return@mapNotNull null
            entry.toDomain(bookEntity.toDomain())
        }
    }

    override suspend fun getShelfEntry(bookId: String): ShelfEntry? {
        val entry = shelfDao.getShelfEntry(bookId) ?: return null
        val bookEntity = bookDao.getBook(bookId) ?: return null
        return entry.toDomain(bookEntity.toDomain())
    }

    override suspend fun insertShelfEntry(entry: ShelfEntry) {
        Bark.v("Inserting shelf entry (book ID: ${entry.book.id}) into database")
        try {
            bookDao.insertBook(entry.book.toEntity())
            shelfDao.insertShelfEntry(entry.toEntity())
            Bark.d("Successfully inserted shelf entry (book ID: ${entry.book.id}) into database")
        } catch (e: Exception) {
            Bark.e("Failed to insert shelf entry (book ID: ${entry.book.id}) into database. Retry on next sync.", e)
            throw e
        }
    }

    override suspend fun replaceShelf(entries: List<ShelfEntry>) {
        Bark.v("Replacing the shelf in database (${entries.size} entries)")
        try {
            database.withTransaction {
                shelfDao.deleteAll()
                bookDao.insertBooks(entries.map { it.book.toEntity() })
                shelfDao.insertShelfEntries(entries.map { it.toEntity() })
            }
            Bark.d("Successfully replaced the shelf in database (${entries.size} entries)")
        } catch (e: Exception) {
            Bark.e("Failed to replace the shelf in database (${entries.size} entries). Retry on next sync.", e)
            throw e
        }
    }

    override suspend fun assignShelf(bookId: String, shelf: ShelfStatus) {
        database.withTransaction {
            val shelfAge = shelfDao.getShelf().minOfOrNull { it.lastFetchedAt }
            val book = bookDao.getBook(bookId)
            when {
                shelfAge == null -> Bark.d("No cached shelf to add book (ID: $bookId) to")
                book == null -> {
                    // An entry can't show without its book: drop the shelf so the next read fetches it
                    Bark.w("Book (ID: $bookId) isn't cached. Clearing the cached shelf.")
                    shelfDao.deleteAll()
                }
                else -> shelfDao.insertShelfEntry(
                    // The backend marks a shelf the member picks as manual
                    ShelfEntry(shelf = shelf, source = ShelfSource.MANUAL, book = book.toDomain())
                        .toEntity()
                        .copy(lastFetchedAt = shelfAge)
                )
            }
        }
    }

    override suspend fun deleteShelfEntry(bookId: String) {
        val entity = shelfDao.getShelfEntry(bookId)
        if (entity != null) {
            Bark.d("Deleting shelf entry (book ID: $bookId) from database")
            try {
                shelfDao.deleteShelfEntry(entity)
                Bark.d("Successfully deleted shelf entry (book ID: $bookId) from database")
            } catch (e: Exception) {
                Bark.e("Failed to delete shelf entry (book ID: $bookId) from database. Retry on next sync.", e)
                throw e
            }
        }
    }

    override suspend fun getLastFetchedAt(bookId: String): Long? {
        return shelfDao.getLastFetchedAt(bookId)
    }

    override suspend fun deleteAll() {
        Bark.d("Clearing all shelf entries from database")
        try {
            shelfDao.deleteAll()
            Bark.d("Successfully cleared all shelf entries from database")
        } catch (e: Exception) {
            Bark.e("Failed to clear all shelf entries from database. Retry on next sync.", e)
            throw e
        }
    }
}
