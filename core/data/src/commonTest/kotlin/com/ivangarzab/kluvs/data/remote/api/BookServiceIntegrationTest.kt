package com.ivangarzab.kluvs.data.remote.api

import com.ivangarzab.kluvs.api.models.BookImportRequestDto
import com.ivangarzab.kluvs.network.BuildKonfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/**
 * Integration tests for [BookService] using local Supabase instance with seed data.
 *
 * Requires local Supabase running from kluvs-backend with TEST_SUPABASE_URL / TEST_SUPABASE_KEY
 * set in ~/.gradle/gradle.properties. Run via:
 *   ./gradlew :core:data:testDebugUnitTest
 *
 * Test data is defined in /kluvs-backend/supabase/seed.sql:
 *
 * Books (seeded — all sourced from Google Books with external_google_id set):
 * - 1: "The Republic" by Plato (ISBN: 978-0140455113, year: -380, pages: 416)
 * - 2: "Nicomachean Ethics" by Aristotle (ISBN: 978-0199213610, year: -350, pages: 304)
 * - 3: "Capital" by Karl Marx (ISBN: 978-0140445688, year: 1867, pages: 1152)
 * - 4: "1984" by George Orwell (ISBN: 978-0451524935, year: 1949, pages: 328)
 * - 5: "Brave New World" by Aldous Huxley (ISBN: 978-0060850524, year: 1932, pages: 288)
 * - 6: "The Prospect of a Humanitarian Artificial Intelligence" by Carlos Montemayor (ISBN: 978-1350348400, year: 2021, pages: 296)
 * - 7: "Ficciones" by Jorge Luis Borges (ISBN: 978-8499089183, year: 1944, pages: 224)
 * - 8: "Diarios de Motocicleta" by Ernesto "Che" Guevara (ISBN: 978-8408068523, year: 1993, pages: 163)
 * - 9: "Meditations" by Marcus Aurelius (ISBN: 978-0140449334, year: 180, pages: 304)
 *
 * NOTE: search() and importing a new book call Hardcover or Google Books, whose keys the CI
 * Supabase instance does not have configured, so they are NOT tested here.
 */
class BookServiceIntegrationTest {

    private lateinit var bookService: BookService

    @BeforeTest
    fun setup() {
        val url = BuildKonfig.TEST_SUPABASE_URL
        val key = BuildKonfig.TEST_SUPABASE_KEY
        println("DEBUG: TEST_SUPABASE_URL = $url")
        println("DEBUG: TEST_SUPABASE_KEY = $key")

        val supabase = createSupabaseClient(
            supabaseUrl = url,
            supabaseKey = key,
        ) {
            defaultSerializer = KotlinXSerializer(Json {
                ignoreUnknownKeys = true
                isLenient = true
                encodeDefaults = true
                prettyPrint = true
            })

            install(Functions)
        }

        bookService = BookServiceImpl(supabase)
    }

    @Test
    fun testGetDetailOfSeededBook() = runTest {
        val detail = bookService.getDetail(1)

        assertEquals(1, detail.book.id)
        assertEquals("The Republic", detail.book.title)
    }

    @Test
    fun testGetDetailOfUnknownBookFails() = runTest {
        assertFails { bookService.getDetail(999_999) }
    }

    @Test
    fun testImportReturnsExistingBookForKnownGoogleVolume() = runTest {
        // The volume ID of a seeded book ("The Republic")
        val detail = bookService.importBook(BookImportRequestDto(googleVolumeId = "aPwPjVIxbGQC"))

        assertEquals(1, detail.book.id)
    }
}
