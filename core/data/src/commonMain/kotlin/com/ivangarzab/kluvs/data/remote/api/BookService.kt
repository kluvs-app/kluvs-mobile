package com.ivangarzab.kluvs.data.remote.api

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.BookDetailDto
import com.ivangarzab.kluvs.api.models.BookImportRequestDto
import com.ivangarzab.kluvs.api.models.BookSearchPageDto
import com.ivangarzab.kluvs.network.utils.JsonHelper.getJsonForSupabaseService
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import io.ktor.http.HttpMethod
import io.ktor.utils.io.InternalAPI

interface BookService {
    /**
     * Searches Hardcover, or Google Books while Hardcover is unavailable.
     *
     * @param limit Max results for this page. Must stay the same from page to page.
     * @param cursor The previous page's `next_cursor`, or null for the first page.
     */
    suspend fun search(query: String, limit: Int, cursor: String?): BookSearchPageDto

    /** Fetches a book in the Kluvs library with its author and default editions. */
    suspend fun getDetail(bookId: Int): BookDetailDto

    /** Adds a book from Hardcover or Google Books to the library, or returns the one already there. */
    suspend fun importBook(request: BookImportRequestDto): BookDetailDto
}

@OptIn(InternalAPI::class)
internal class BookServiceImpl(private val supabase: SupabaseClient) : BookService {

    override suspend fun search(query: String, limit: Int, cursor: String?): BookSearchPageDto {
        Bark.d("Searching books (query: \"$query\", first page: ${cursor == null})")
        return try {
            val response = supabase.functions.invoke("book-search") {
                method = HttpMethod.Get
                url {
                    parameters.append("q", query)
                    parameters.append("limit", limit.toString())
                    if (cursor != null) parameters.append("cursor", cursor)
                }
            }.body<BookSearchPageDto>()
            Bark.v("Book search returned ${response.results.size} results")
            response
        } catch (error: Exception) {
            Bark.e("Failed to search books (query: \"$query\"). Check network/API status.", error)
            throw error
        }
    }

    override suspend fun getDetail(bookId: Int): BookDetailDto {
        Bark.d("Fetching book detail (ID: $bookId)")
        return try {
            val response = supabase.functions.invoke("book-detail") {
                method = HttpMethod.Get
                url { parameters.append("id", bookId.toString()) }
            }.body<BookDetailDto>()
            Bark.v("Book detail fetch succeeded (ID: $bookId)")
            response
        } catch (error: Exception) {
            Bark.e("Failed to fetch book detail (ID: $bookId). Check network/API status.", error)
            throw error
        }
    }

    override suspend fun importBook(request: BookImportRequestDto): BookDetailDto {
        val source = "Hardcover ID: ${request.hardcoverBookId}, Google ID: ${request.googleVolumeId}"
        Bark.d("Importing book ($source)")
        return try {
            val jsonString = getJsonForSupabaseService().encodeToString(request)

            val response = supabase.functions.invoke("book-import") {
                method = HttpMethod.Post
                body = jsonString
            }.body<BookDetailDto>()
            Bark.v("Book imported (ID: ${response.book.id}, $source)")
            response
        } catch (error: Exception) {
            Bark.e("Failed to import book ($source). Check network/API status.", error)
            throw error
        }
    }
}
