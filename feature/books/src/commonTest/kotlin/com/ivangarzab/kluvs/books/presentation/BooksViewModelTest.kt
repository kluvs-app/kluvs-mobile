package com.ivangarzab.kluvs.books.presentation

import com.ivangarzab.kluvs.books.domain.AssignShelfUseCase
import com.ivangarzab.kluvs.books.domain.GetShelfUseCase
import com.ivangarzab.kluvs.books.domain.RemoveFromShelfUseCase
import com.ivangarzab.kluvs.data.domain.ImportBookUseCase
import com.ivangarzab.kluvs.data.domain.SearchBooksUseCase
import com.ivangarzab.kluvs.books.domain.ToggleLikeUseCase
import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.data.repositories.LikeRepository
import com.ivangarzab.kluvs.data.repositories.ShelfRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.model.ShelfEntry
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BooksViewModelTest {

    private lateinit var shelfRepository: ShelfRepository
    private lateinit var likeRepository: LikeRepository
    private lateinit var bookRepository: BookRepository
    private val navigator = Navigator()
    private lateinit var getShelf: GetShelfUseCase
    private lateinit var assignShelf: AssignShelfUseCase
    private lateinit var removeFromShelf: RemoveFromShelfUseCase
    private lateinit var toggleLike: ToggleLikeUseCase
    private lateinit var searchBooks: SearchBooksUseCase
    private lateinit var viewModel: BooksViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    private val testBook = Book(id = "42", title = "The Hobbit", author = "J.R.R. Tolkien", isbn = "978-0-395-07122-1")
    private val testEntry = ShelfEntry(shelf = ShelfStatus.CURRENTLY_READING, book = testBook)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its Navigator from Koin
        startKoin { modules(module { single { navigator } }) }
        shelfRepository = mock<ShelfRepository>()
        likeRepository = mock<LikeRepository>()
        bookRepository = mock<BookRepository>()

        // Use REAL UseCases with mocked repositories
        getShelf = GetShelfUseCase(shelfRepository)
        assignShelf = AssignShelfUseCase(shelfRepository)
        removeFromShelf = RemoveFromShelfUseCase(shelfRepository)
        toggleLike = ToggleLikeUseCase(likeRepository)
        searchBooks = SearchBooksUseCase(bookRepository)

        viewModel = BooksViewModel(getShelf, assignShelf, removeFromShelf, toggleLike, searchBooks, ImportBookUseCase(bookRepository))
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    // ---- onBookClicked ----

    // A search result that isn't in Kluvs yet has its Google volume ID
    private val newBook = Book(id = "goog-dune", title = "Dune", author = "Frank Herbert", isbn = null, externalGoogleId = "goog-dune")
    private val otherNewBook = Book(id = "goog-emma", title = "Emma", author = "Jane Austen", isbn = null, externalGoogleId = "goog-emma")
    private fun imported(id: String) = Result.success(BookDetail(book = newBook.copy(id = id)))

    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    private fun open(bookId: String): NavCommand = NavCommand.Navigate(Destination.BookDetails(bookId))

    /** Searches so [newBook] and [otherNewBook] are on screen. */
    private fun showNewBooks() {
        everySuspend { bookRepository.searchBooks(any(), any()) } returns
            Result.success(BookSearchResult(listOf(newBook, otherNewBook), total = 2))
        viewModel.search("dune")
    }

    @Test
    fun `onBookClicked opens a book in Kluvs without importing it`() = runTest {
        val commands = collectNavCommands()

        viewModel.onBookClicked(testBook)

        assertEquals(listOf(open("42")), commands)
        verifySuspend(VerifyMode.not) { bookRepository.importBook(any(), any()) }
    }

    @Test
    fun `onBookClicked imports a new book once and then opens it by its Kluvs ID`() = runTest {
        val commands = collectNavCommands()
        everySuspend { bookRepository.importBook(null, "goog-dune") } returns imported("7")
        showNewBooks()

        viewModel.onBookClicked(newBook)
        viewModel.onBookClicked(viewModel.state.value.searchResults.first())

        assertEquals(listOf(open("7"), open("7")), commands)
        verifySuspend(VerifyMode.exactly(1)) { bookRepository.importBook(any(), any()) }
    }

    @Test
    fun `a failed import stays on the list and can be retried`() = runTest {
        val commands = collectNavCommands()
        val effects = collectScreenEffects()
        everySuspend { bookRepository.importBook(any(), any()) } returns Result.failure(AppError.NoConnection)
        viewModel.onBookClicked(newBook)

        assertEquals(emptyList(), commands)
        assertNull(viewModel.state.value.importingBookId)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())

        everySuspend { bookRepository.importBook(any(), any()) } returns imported("7")
        viewModel.onBookClicked(newBook)

        assertEquals(listOf(open("7")), commands)
    }

    @Test
    fun `only the last book tapped opens`() = runTest {
        val commands = collectNavCommands()
        val slow = CompletableDeferred<Result<BookDetail>>()
        everySuspend { bookRepository.importBook(null, "goog-dune") } calls { slow.await() }
        everySuspend { bookRepository.importBook(null, "goog-emma") } returns imported("8")

        viewModel.onBookClicked(newBook)
        assertEquals("goog-dune", viewModel.state.value.importingBookId)
        viewModel.onBookClicked(otherNewBook)
        slow.complete(imported("7"))

        assertEquals(listOf(open("8")), commands)
    }

    @Test
    fun `changing the query or leaving the screen opens nothing and shows no error`() = runTest {
        val commands = collectNavCommands()
        val effects = collectScreenEffects()
        // Like the data sources, which turn every exception into a failure, a cancellation included
        everySuspend { bookRepository.importBook(any(), any()) } calls {
            try {
                CompletableDeferred<Result<BookDetail>>().await()
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        viewModel.onBookClicked(newBook)
        viewModel.onQueryChange("dun")
        assertNull(viewModel.state.value.importingBookId)

        viewModel.onBookClicked(newBook)
        viewModel.onScreenHidden()
        assertNull(viewModel.state.value.importingBookId)

        assertEquals(emptyList(), commands)
        assertEquals(emptyList(), effects)
    }

    // ---- loadShelf ----

    @Test
    fun `loadShelf updates state with entries on success`() = runTest {
        everySuspend { shelfRepository.getShelf() } returns Result.success(listOf(testEntry))

        viewModel.loadShelf()

        val state = viewModel.state.value
        assertTrue(!state.isLoadingShelf)
        assertEquals(1, state.shelfEntries.size)
        assertNull(state.shelfError)
    }

    @Test
    fun `loadShelf updates state with error on failure`() = runTest {
        everySuspend { shelfRepository.getShelf() } returns Result.failure(Exception("Network error"))

        viewModel.loadShelf()

        val state = viewModel.state.value
        assertTrue(!state.isLoadingShelf)
        assertEquals(UiText.Res(TextKey.UnknownError), state.shelfError?.message)
    }

    @Test
    fun `loadShelf flags a connection failure`() = runTest {
        everySuspend { shelfRepository.getShelf() } returns Result.failure(AppError.NoConnection)

        viewModel.loadShelf()

        assertTrue(viewModel.state.value.shelfError!!.isNoConnection)
    }

    // ---- search ----

    @Test
    fun `search updates state with results on success`() = runTest {
        everySuspend { bookRepository.searchBooks(any(), any()) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 1))

        viewModel.search("hobbit")

        val state = viewModel.state.value
        assertTrue(!state.isSearching)
        assertEquals(1, state.searchResults.size)
        assertEquals(1, state.searchTotal)
        assertNull(state.searchError)
    }

    @Test
    fun `search updates state with error on failure`() = runTest {
        everySuspend { bookRepository.searchBooks(any(), any()) } returns Result.failure(Exception("Search failed"))

        viewModel.search("hobbit")

        val state = viewModel.state.value
        assertTrue(!state.isSearching)
        assertEquals(UiText.Res(TextKey.UnknownError), state.searchError?.message)
        assertTrue(state.searchResults.isEmpty())
    }

    @Test
    fun `search with blank query clears results without calling repository`() = runTest {
        viewModel.search("")

        val state = viewModel.state.value
        assertTrue(state.searchResults.isEmpty())
        assertTrue(!state.isSearching)
    }

    @Test
    fun `search replaces previous results and resets paging state on a new query`() = runTest {
        val secondBook = testBook.copy(id = "43", title = "The Fellowship of the Ring")
        everySuspend { bookRepository.searchBooks("hobbit", 0) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 2))
        everySuspend { bookRepository.searchBooks("hobbit", 1) } returns
            Result.success(BookSearchResult(books = listOf(secondBook), total = 2))
        viewModel.onQueryChange("hobbit")
        viewModel.search("hobbit")
        viewModel.loadMoreSearchResults()
        assertEquals(2, viewModel.state.value.searchResults.size)

        val otherBook = testBook.copy(id = "99", title = "Dune")
        everySuspend { bookRepository.searchBooks("dune", 0) } returns
            Result.success(BookSearchResult(books = listOf(otherBook), total = 1))
        viewModel.onQueryChange("dune")
        viewModel.search("dune")

        val state = viewModel.state.value
        assertEquals(1, state.searchResults.size)
        assertEquals("Dune", state.searchResults.first().title)
        assertEquals(1, state.searchTotal)
    }

    // ---- loadMoreSearchResults ----

    @Test
    fun `loadMoreSearchResults appends results and advances offset`() = runTest {
        everySuspend { bookRepository.searchBooks("hobbit", 0) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 2))
        viewModel.onQueryChange("hobbit")
        viewModel.search("hobbit")

        val secondBook = testBook.copy(id = "43", title = "The Fellowship of the Ring")
        everySuspend { bookRepository.searchBooks("hobbit", 1) } returns
            Result.success(BookSearchResult(books = listOf(secondBook), total = 2))

        viewModel.loadMoreSearchResults()

        val state = viewModel.state.value
        assertTrue(!state.isLoadingMore)
        assertEquals(2, state.searchResults.size)
        assertEquals("The Fellowship of the Ring", state.searchResults.last().title)
        verifySuspend { bookRepository.searchBooks("hobbit", 1) }
    }

    @Test
    fun `loadMoreSearchResults drops books already present from an overlapping next page`() = runTest {
        // Google Books' pagination isn't guaranteed non-overlapping between calls, so the
        // "next page" can repeat a book already in searchResults. A repeated grid key crashes
        // Compose's LazyVerticalGrid outright, so these must never reach the state as dupes.
        everySuspend { bookRepository.searchBooks("hobbit", 0) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 3))
        viewModel.onQueryChange("hobbit")
        viewModel.search("hobbit")

        val secondBook = testBook.copy(id = "43", title = "The Fellowship of the Ring")
        everySuspend { bookRepository.searchBooks("hobbit", 1) } returns
            Result.success(BookSearchResult(books = listOf(testBook, secondBook), total = 3))

        viewModel.loadMoreSearchResults()

        val state = viewModel.state.value
        assertEquals(listOf("42", "43"), state.searchResults.map { it.id })
    }

    @Test
    fun `loadMoreSearchResults does nothing once all results are loaded`() = runTest {
        everySuspend { bookRepository.searchBooks("hobbit", 0) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 1))
        viewModel.onQueryChange("hobbit")
        viewModel.search("hobbit")

        viewModel.loadMoreSearchResults()

        verifySuspend(mode = dev.mokkery.verify.VerifyMode.exactly(1)) { bookRepository.searchBooks(any(), any()) }
    }

    @Test
    fun `loadMoreSearchResults does nothing without a prior search`() = runTest {
        viewModel.loadMoreSearchResults()

        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { bookRepository.searchBooks(any(), any()) }
    }

    // ---- shelf mutations ----

    @Test
    fun `onAssignShelf updates matching shelf entry on success`() = runTest {
        // Refresh after a successful mutation refetches the shelf (with forceRefresh=true), so the
        // mock must match any argument, not just the getShelf() default.
        everySuspend { shelfRepository.getShelf(any()) } returns Result.success(
            listOf(testEntry.copy(shelf = ShelfStatus.READ))
        )
        everySuspend { shelfRepository.assignShelf(any(), any()) } returns Result.success(ShelfStatus.READ)

        viewModel.onAssignShelf("42", ShelfStatus.READ)

        val state = viewModel.state.value
        assertTrue(!state.isMutationInProgress)
        assertEquals(ShelfStatus.READ, state.shelfEntries.first { it.book.id == "42" }.shelf)
    }

    @Test
    fun `onAssignShelf shows an error snackbar on failure`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { shelfRepository.assignShelf(any(), any()) } returns Result.failure(AppError.NoConnection)

        viewModel.onAssignShelf("42", ShelfStatus.READ)

        val state = viewModel.state.value
        assertTrue(!state.isMutationInProgress)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())
    }

    @Test
    fun `onRemoveFromShelf removes entry from state on success`() = runTest {
        everySuspend { shelfRepository.getShelf() } returns Result.success(listOf(testEntry))
        viewModel.loadShelf()

        everySuspend { shelfRepository.removeFromShelf(any()) } returns Result.success(Unit)
        viewModel.onRemoveFromShelf("42")

        val state = viewModel.state.value
        assertTrue(state.shelfEntries.none { it.book.id == "42" })
    }

    @Test
    fun `onRemoveFromShelf shows an error snackbar on failure`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { shelfRepository.removeFromShelf(any()) } returns Result.failure(AppError.NoConnection)

        viewModel.onRemoveFromShelf("42")

        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())
    }

    // ---- like ----

    @Test
    fun `onToggleLike adds book to likedBookIds when liked`() = runTest {
        everySuspend { likeRepository.toggleLike(any()) } returns Result.success(true)

        viewModel.onToggleLike("42")

        assertTrue(viewModel.state.value.likedBookIds.contains("42"))
    }

    @Test
    fun `onToggleLike removes book from likedBookIds when unliked`() = runTest {
        everySuspend { likeRepository.toggleLike(any()) } returns Result.success(false)

        viewModel.onToggleLike("42")

        assertTrue(!viewModel.state.value.likedBookIds.contains("42"))
    }

    @Test
    fun `onToggleLike leaves state unchanged on failure`() = runTest {
        everySuspend { likeRepository.toggleLike(any()) } returns Result.failure(Exception("Toggle failed"))

        viewModel.onToggleLike("42")

        assertTrue(viewModel.state.value.likedBookIds.isEmpty())
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }
}
