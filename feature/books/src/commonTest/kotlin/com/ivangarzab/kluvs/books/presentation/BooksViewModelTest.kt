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
import com.ivangarzab.kluvs.model.BookSearchPage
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

    private val newBook = BookSearchResult(hardcoverBookId = 1, title = "Dune", authors = listOf("Frank Herbert"))
    private val otherNewBook = BookSearchResult(googleVolumeId = "goog-emma", title = "Emma", authors = listOf("Jane Austen"))
    private fun imported(id: String) = Result.success(BookDetail(book = testBook.copy(id = id)))

    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    private fun open(bookId: String): NavCommand = NavCommand.Navigate(Destination.BookDetails(bookId))

    /** Finds [results] for [query], from [cursor] on. */
    private fun found(query: String, vararg results: BookSearchResult, cursor: String? = null, next: String? = null) {
        everySuspend { bookRepository.searchBooks(query, any(), cursor) } returns
            Result.success(BookSearchPage(results.toList(), next))
    }

    private fun type(query: String) {
        viewModel.onQueryChange(query)
        viewModel.search(query)
    }

    @Test
    fun `a book already in Kluvs opens without an import`() = runTest {
        val commands = collectNavCommands()

        viewModel.onBookClicked(testBook)
        viewModel.onSearchResultClicked(newBook.copy(bookId = "7"))

        assertEquals(listOf(open("42"), open("7")), commands)
        verifySuspend(VerifyMode.not) { bookRepository.importBook(any(), any()) }
    }

    @Test
    fun `a new book is imported once and then opens by its Kluvs ID`() = runTest {
        val commands = collectNavCommands()
        everySuspend { bookRepository.importBook(1, null) } returns imported("7")
        found("dune", newBook, otherNewBook)
        type("dune")

        viewModel.onSearchResultClicked(newBook)
        viewModel.onSearchResultClicked(viewModel.state.value.searchResults.first())

        assertEquals(listOf(open("7"), open("7")), commands)
        verifySuspend(VerifyMode.exactly(1)) { bookRepository.importBook(any(), any()) }
    }

    @Test
    fun `a failed import stays on the list and can be retried`() = runTest {
        val commands = collectNavCommands()
        val effects = collectScreenEffects()
        everySuspend { bookRepository.importBook(any(), any()) } returns Result.failure(AppError.NoConnection)
        viewModel.onSearchResultClicked(newBook)

        assertEquals(emptyList(), commands)
        assertNull(viewModel.state.value.importingBookKey)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())

        everySuspend { bookRepository.importBook(any(), any()) } returns imported("7")
        viewModel.onSearchResultClicked(newBook)

        assertEquals(listOf(open("7")), commands)
    }

    @Test
    fun `only the last book tapped opens`() = runTest {
        val commands = collectNavCommands()
        val slow = CompletableDeferred<Result<BookDetail>>()
        everySuspend { bookRepository.importBook(1, null) } calls { slow.await() }
        everySuspend { bookRepository.importBook(null, "goog-emma") } returns imported("8")

        viewModel.onSearchResultClicked(newBook)
        assertEquals(newBook.key, viewModel.state.value.importingBookKey)
        viewModel.onSearchResultClicked(otherNewBook)
        slow.complete(imported("7"))

        assertEquals(listOf(open("8")), commands)
    }

    @Test
    fun `changing the query or leaving the screen opens nothing and shows no error`() = runTest {
        val commands = collectNavCommands()
        val effects = collectScreenEffects()
        everySuspend { bookRepository.importBook(any(), any()) } calls { neverAnswers() }

        viewModel.onSearchResultClicked(newBook)
        viewModel.onQueryChange("dun")
        assertNull(viewModel.state.value.importingBookKey)

        viewModel.onSearchResultClicked(newBook)
        viewModel.onScreenHidden()
        assertNull(viewModel.state.value.importingBookKey)

        assertEquals(emptyList(), commands)
        assertEquals(emptyList(), effects)
    }

    /** Like the data sources, which turn every exception into a failure, a cancellation included. */
    private suspend fun <T> neverAnswers(): Result<T> = try {
        CompletableDeferred<Result<T>>().await()
    } catch (e: Exception) {
        Result.failure(e)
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
    fun `search shows its results`() = runTest {
        found("dune", newBook)

        type("dune")

        val state = viewModel.state.value
        assertEquals(listOf(newBook), state.searchResults)
        assertTrue(!state.isSearching)
        assertTrue(!state.hasMoreSearchResults)
        assertNull(state.searchError)
    }

    @Test
    fun `a failed search shows an error instead of the old results`() = runTest {
        found("dune", newBook, next = "2")
        type("dune")
        everySuspend { bookRepository.searchBooks("emma", any(), any()) } returns Result.failure(Exception("Search failed"))

        type("emma")

        val state = viewModel.state.value
        assertEquals(UiText.Res(TextKey.UnknownError), state.searchError?.message)
        assertTrue(!state.isSearching)
        assertTrue(state.searchResults.isEmpty())
        assertTrue(!state.hasMoreSearchResults)
    }

    @Test
    fun `clearing the query clears the results and drops the search in flight`() = runTest {
        found("dune", newBook)
        type("dune")
        everySuspend { bookRepository.searchBooks("emma", any(), any()) } calls { neverAnswers() }
        type("emma")

        viewModel.onQueryChange("")

        val state = viewModel.state.value
        assertTrue(state.searchResults.isEmpty())
        assertTrue(!state.isSearching)
        assertNull(state.searchError)
    }

    @Test
    fun `a late answer to an older search is ignored`() = runTest {
        val late = CompletableDeferred<Result<BookSearchPage>>()
        everySuspend { bookRepository.searchBooks("dune", any(), any()) } calls { late.await() }
        found("emma", otherNewBook)

        type("dune")
        type("emma")
        late.complete(Result.success(BookSearchPage(listOf(newBook), "2")))

        val state = viewModel.state.value
        assertEquals(listOf(otherNewBook), state.searchResults)
        assertTrue(!state.hasMoreSearchResults)
    }

    @Test
    fun `a typed query is pending until its answer arrives`() = runTest {
        val answer = CompletableDeferred<Result<BookSearchPage>>()
        everySuspend { bookRepository.searchBooks("dune", any(), any()) } calls { answer.await() }

        viewModel.onQueryChange("dune")
        assertTrue(viewModel.state.value.isSearchPending)
        viewModel.search("dune")
        assertTrue(viewModel.state.value.isSearchPending)
        answer.complete(Result.success(BookSearchPage(emptyList(), null)))
        assertTrue(!viewModel.state.value.isSearchPending)

        viewModel.onQueryChange("")
        assertTrue(!viewModel.state.value.isSearchPending)
    }

    @Test
    fun `the query is cut at the longest one the backend accepts`() = runTest {
        viewModel.onQueryChange("a".repeat(250))

        assertEquals(200, viewModel.state.value.query.length)
    }

    // ---- loadMoreSearchResults ----

    @Test
    fun `loadMoreSearchResults adds the new books of the next page`() = runTest {
        found("dune", newBook, next = "2")
        // A repeated key crashes Compose's LazyVerticalGrid
        found("dune", newBook, otherNewBook, cursor = "2")
        type("dune")

        viewModel.loadMoreSearchResults()
        viewModel.loadMoreSearchResults() // That was the last page

        val state = viewModel.state.value
        assertEquals(listOf(newBook, otherNewBook), state.searchResults)
        assertTrue(!state.isLoadingMore)
        verifySuspend(VerifyMode.exactly(2)) { bookRepository.searchBooks(any(), any(), any()) }
    }

    @Test
    fun `loadMoreSearchResults keeps to the query that found the results`() = runTest {
        found("dune", newBook, next = "2")
        found("dune", otherNewBook, cursor = "2")
        type("dune")

        viewModel.onQueryChange("dune m") // Typed, but not searched yet
        viewModel.loadMoreSearchResults()

        assertEquals(listOf(newBook, otherNewBook), viewModel.state.value.searchResults)
    }

    @Test
    fun `a new search drops the page still loading`() = runTest {
        found("dune", newBook, next = "2")
        everySuspend { bookRepository.searchBooks("dune", any(), "2") } calls { neverAnswers() }
        found("emma", otherNewBook)
        type("dune")
        viewModel.loadMoreSearchResults()
        assertTrue(viewModel.state.value.isLoadingMore)

        type("emma")

        assertEquals(listOf(otherNewBook), viewModel.state.value.searchResults)
        assertTrue(!viewModel.state.value.isLoadingMore)
    }

    @Test
    fun `a page that fails to load can be loaded again`() = runTest {
        found("dune", newBook, next = "2")
        everySuspend { bookRepository.searchBooks("dune", any(), "2") } returns Result.failure(AppError.NoConnection)
        type("dune")
        viewModel.loadMoreSearchResults()

        found("dune", otherNewBook, cursor = "2")
        viewModel.loadMoreSearchResults()

        assertEquals(listOf(newBook, otherNewBook), viewModel.state.value.searchResults)
    }

    @Test
    fun `loadMoreSearchResults does nothing without a prior search`() = runTest {
        viewModel.loadMoreSearchResults()

        verifySuspend(VerifyMode.not) { bookRepository.searchBooks(any(), any(), any()) }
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
