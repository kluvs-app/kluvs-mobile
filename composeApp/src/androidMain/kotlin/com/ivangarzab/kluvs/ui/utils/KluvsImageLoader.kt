package com.ivangarzab.kluvs.ui.utils

import coil3.EventListener
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.NullRequestDataException
import com.ivangarzab.bark.Bark
import java.net.URLDecoder
import java.security.MessageDigest

/** The app's image loader: Coil's defaults, plus shared book cover caching and logged failures. */
fun kluvsImageLoader(context: PlatformContext): ImageLoader =
    ImageLoader.Builder(context)
        .components { add(BookCoverCacheInterceptor) }
        .eventListener(ImageFailureLogger)
        .build()

/** Caches a book cover once, whichever of its two URLs it's loaded from. */
private val BookCoverCacheInterceptor = Interceptor { chain ->
    val key = bookCoverCacheKey(chain.request.data.toString())
    if (key == null) {
        chain.proceed()
    } else {
        val request = chain.request.newBuilder()
            .memoryCacheKey(key)
            .diskCacheKey(key)
            .build()
        chain.withRequest(request).proceed()
    }
}

private object ImageFailureLogger : EventListener() {
    override fun onError(request: ImageRequest, result: ErrorResult) {
        // No URL to load, e.g. a book without a cover
        if (result.throwable is NullRequestDataException) return
        // Without the query, which can hold a signature
        val url = request.data.toString()
        val id = bookCoverCacheKey(url) ?: url.substringBefore('?')
        Bark.w("Failed to load image (ID: $id). Showing the placeholder.", result.throwable)
    }
}

private val hostedCover = Regex("/book_covers/hardcover/([0-9a-f]{64})\\.")
private val signedCover = Regex("/functions/v1/book-cover\\?(?:.*&)?u=([^&]+)")

/**
 * The cache key shared by both URLs of a book cover, or null for any other image. The backend sends
 * a signed `/book-cover` link until the cover is stored, then the stored file, which is named after
 * the SHA-256 of the source URL inside that link.
 */
internal fun bookCoverCacheKey(url: String): String? {
    val hash = hostedCover.find(url)?.groupValues?.get(1)
        ?: signedCover.find(url)?.let { decodeOrNull(it.groupValues[1]) }?.let(::sha256)
        ?: return null
    return "book-cover-$hash"
}

/** Null for a malformed encoding, which [URLDecoder] throws on. */
private fun decodeOrNull(text: String): String? =
    runCatching { URLDecoder.decode(text, "UTF-8") }.getOrNull()

private fun sha256(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        .joinToString("") { "%02x".format(it) }
