package com.ivangarzab.kluvs.ui.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class KluvsImageLoaderTest {

    private val signed = "https://api.test/functions/v1/book-cover" +
        "?u=https%3A%2F%2Fassets.hardcover.app%2Fedition%2F1%2Fa+b.jpg&sig=abc"

    // Named after the SHA-256 of "https://assets.hardcover.app/edition/1/a b.jpg"
    private val hash = "1e00ff2d7fb1eada4b44eeb86d7db00033e8d84c7ff442ee0c5cfb52d008d82a"
    private val hosted = "https://api.test/storage/v1/object/public/book_covers/hardcover/$hash.jpg"

    @Test
    fun `both URLs of a cover share one cache key`() {
        assertEquals("book-cover-$hash", bookCoverCacheKey(hosted))
        assertEquals("book-cover-$hash", bookCoverCacheKey(signed))
    }

    @Test
    fun `different covers have different cache keys`() {
        assertNotEquals(bookCoverCacheKey(signed), bookCoverCacheKey(signed.replace("a+b", "c")))
    }

    @Test
    fun `a badly encoded cover URL has no shared cache key`() {
        assertNull(bookCoverCacheKey("https://api.test/functions/v1/book-cover?u=https%3A%2F%2&sig=abc"))
    }

    @Test
    fun `other images have no shared cache key`() {
        assertNull(bookCoverCacheKey("https://books.google.com/books/content?id=1&img=1"))
        assertNull(bookCoverCacheKey("https://api.test/storage/v1/object/public/avatars/1.jpg"))
    }
}
