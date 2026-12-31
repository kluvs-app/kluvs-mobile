package com.ivangarzab.kluvs.books.presentation

import com.ivangarzab.kluvs.books.domain.AssignShelfUseCase
import com.ivangarzab.kluvs.books.domain.GetBookDetailUseCase
import com.ivangarzab.kluvs.books.domain.GetLikeStatusUseCase
import com.ivangarzab.kluvs.books.domain.GetShelfUseCase
import com.ivangarzab.kluvs.books.domain.RemoveFromShelfUseCase
import com.ivangarzab.kluvs.books.domain.ToggleLikeUseCase
import com.ivangarzab.kluvs.data.domain.ImportBookUseCase
import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.data.repositories.LikeRepository
import com.ivangarzab.kluvs.data.repositories.ShelfRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Author
import com.ivangarzab.kluvs.model.AuthorTopBook
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.ShelfEntry
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.text.TextKey
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.exactly
import dev.mokkery.verify.VerifyMode.Companion.not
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BookDetailsViewModelTest {

    private lateinit var likeRepository: LikeRepository
    private lateinit var shelfRepository: ShelfRepository
    private lateinit var bookRepository: BookRepository
    private lateinit var viewModel: BookDetailsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()
    private val navigator = Navigator()

    private val book = Book(id = "42", title = "The Hobbit", author = "J.R.R. Tolkien", isbn = null)
    private val savedTopBook = AuthorTopBook(bookId = "7", hardcoverBookId = 70, title = "The Silmarillion")
    private val newTopBook = AuthorTopBook(hardcoverBookId = 80, title = "Roverandom")
    private val detail = BookDetail(
        book = book,
        description = "Fetched",
        author = Author(name = "J.R.R. Tolkien", topBooks = listOf(savedTopBook, newTopBook))
    )
    private val cachedDetail = detail.copy(description = "Cached")

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its Navigator from Koin
        startKoin { modules(module { single { navigator } }) }
        likeRepository = mock<LikeRepository>()
        shelfRepository = mock<ShelfRepository>()
        bookRepository = mock<BookRepository>()

        everySuspend { bookRepository.getCachedBookDetail(any()) } returns null
        everySuspend { bookRepository.getCachedBook(any()) } returns null
        everySuspend { bookRepository.getBookDetail("42") } returns Result.success(detail)
        everySuspend { shelfRepository.getShelf(any()) } returns Result.success(emptyList())
        everySuspend { likeRepository.isBookLiked(any()) } returns Result.success(false)

        viewModel = BookDetailsViewModel(
            getBookDetail = GetBookDetailUseCase(bookRepository),
            getShelf = GetShelfUseCase(shelfRepository),
            getLikeStatus = GetLikeStatusUseCase(likeRepository),
            assignShelf = AssignShelfUseCase(shelfRepository),
            removeFromShelf = RemoveFromShelfUseCase(shelfRepository),
            toggleLike = ToggleLikeUseCase(likeRepository),
            importBook = ImportBookUseCase(bookRepository)
        )
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    private val state get() = viewModel.state.value

    /** Collects every navigation command sent from here on. */
    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }

    private fun open(bookId: String): NavCommand = NavCommand.Navigate(Destination.BookDetails(bookId))

    // ---- load ----

    @Test
    fun `load shows the details with the shelf placement and like`() = runTest {
        everySuspend { shelfRepository.getShelf(any()) } returns
            Result.success(listOf(ShelfEntry(ShelfStatus.READ, ShelfSource.SESSION, book = book)))
        everySuspend { likeRepository.isBookLiked("42") } returns Result.success(true)

        viewModel.load("42")

        assertEquals(detail, state.detail)
        assertFalse(state.isLoading)
        assertEquals(ShelfStatus.READ, state.shelfStatus)
        assertEquals(ShelfSource.SESSION, state.shelfSource)
        assertTrue(state.isLiked)
    }

    @Test
    fun `load of the book already open does not load it again`() = runTest {
        viewModel.load("42")
        viewModel.load("42")

        verifySuspend(exactly(1)) { bookRepository.getBookDetail("42") }
    }

    @Test
    fun `load shows cached details while they refresh`() = runTest {
        val refresh = CompletableDeferred<Result<BookDetail>>()
        everySuspend { bookRepository.getCachedBookDetail("42") } returns cachedDetail
        everySuspend { bookRepository.getBookDetail("42") } calls { refresh.await() }

        viewModel.load("42")
        assertEquals(cachedDetail, state.detail)
        assertFalse(state.isLoading)

        refresh.complete(Result.success(detail))
        assertEquals(detail, state.detail)
        verifySuspend(exactly(1)) { likeRepository.isBookLiked("42") }
    }

    @Test
    fun `load shows the cached basic book while the details load`() = runTest {
        everySuspend { bookRepository.getCachedBook("42") } returns book
        everySuspend { bookRepository.getBookDetail("42") } calls { CompletableDeferred<Result<BookDetail>>().await() }

        viewModel.load("42")

        assertEquals(book, state.book)
        assertTrue(state.isLoading)
    }

    @Test
    fun `shelf and like load with the cached basic book and only once`() = runTest {
        val load = CompletableDeferred<Result<BookDetail>>()
        everySuspend { bookRepository.getCachedBook("42") } returns book
        everySuspend { bookRepository.getBookDetail("42") } calls { load.await() }
        everySuspend { shelfRepository.getShelf(any()) } returns
            Result.success(listOf(ShelfEntry(ShelfStatus.READ, ShelfSource.SESSION, book = book)))

        viewModel.load("42")
        assertEquals(ShelfSource.SESSION, state.shelfSource)

        load.complete(Result.success(detail))
        assertEquals(ShelfStatus.READ, state.shelfStatus)
        verifySuspend(exactly(1)) { likeRepository.isBookLiked("42") }
        verifySuspend(exactly(1)) { shelfRepository.getShelf(any()) }
    }

    @Test
    fun `load failure with nothing cached shows an error and Retry loads again`() = runTest {
        everySuspend { bookRepository.getBookDetail("42") } returns Result.failure(AppError.NoConnection)
        viewModel.load("42")
        assertTrue(state.error!!.isNoConnection)
        assertFalse(state.isLoading)

        everySuspend { bookRepository.getBookDetail("42") } returns Result.success(detail)
        viewModel.onRetry()

        assertNull(state.error)
        assertEquals(detail, state.detail)
    }

    @Test
    fun `load of a book that is gone closes the screen`() = runTest {
        val commands = collectNavCommands()
        everySuspend { bookRepository.getBookDetail("42") } returns Result.failure(AppError.NotFound())

        viewModel.load("42")

        assertEquals(listOf<NavCommand>(NavCommand.Back), commands)
    }

    @Test
    fun `a merged book uses the ID it was merged into`() = runTest {
        everySuspend { bookRepository.getBookDetail("1") } returns Result.success(detail)
        everySuspend { likeRepository.toggleLike("42") } returns Result.success(true)

        viewModel.load("1")
        viewModel.onToggleLike()

        verifySuspend { likeRepository.isBookLiked("42") }
        assertTrue(state.isLiked)
    }

    // ---- more by this author ----

    @Test
    fun `onBookClicked opens a book in Kluvs without importing it`() = runTest {
        val commands = collectNavCommands()

        viewModel.onBookClicked(savedTopBook)

        assertEquals(listOf(open("7")), commands)
        verifySuspend(not) { bookRepository.importBook(any(), any()) }
    }

    @Test
    fun `onBookClicked imports a new book once and then opens it by its Kluvs ID`() = runTest {
        val commands = collectNavCommands()
        everySuspend { bookRepository.importBook(80, null) } returns
            Result.success(BookDetail(book = book.copy(id = "8")))
        viewModel.load("42")

        viewModel.onBookClicked(newTopBook)
        viewModel.onBookClicked(state.detail!!.author!!.topBooks.last())

        assertEquals(listOf(open("8"), open("8")), commands)
        verifySuspend(exactly(1)) { bookRepository.importBook(any(), any()) }
    }

    @Test
    fun `a failed import stays on the page with an error snackbar`() = runTest {
        val commands = collectNavCommands()
        val effects = collectScreenEffects()
        everySuspend { bookRepository.importBook(any(), any()) } returns Result.failure(AppError.NoConnection)
        viewModel.load("42")

        viewModel.onBookClicked(newTopBook)

        assertEquals(emptyList(), commands)
        assertNull(state.importingBookKey)
        assertEquals(detail, state.detail)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())
    }

    @Test
    fun `leaving the screen while importing opens nothing`() = runTest {
        val commands = collectNavCommands()
        val import = CompletableDeferred<Result<BookDetail>>()
        everySuspend { bookRepository.importBook(any(), any()) } calls { import.await() }
        viewModel.load("42")

        viewModel.onBookClicked(newTopBook)
        assertEquals(newTopBook.key, state.importingBookKey)
        viewModel.onScreenHidden()
        import.complete(Result.success(BookDetail(book = book.copy(id = "8"))))

        assertNull(state.importingBookKey)
        assertEquals(emptyList(), commands)
    }

    // ---- shelf and like ----

    @Test
    fun `a shelf picked while the placement loads is not replaced by the older answer`() = runTest {
        val shelf = CompletableDeferred<Result<List<ShelfEntry>>>()
        everySuspend { shelfRepository.getShelf(any()) } calls { shelf.await() }
        everySuspend { shelfRepository.assignShelf("42", ShelfStatus.READ) } returns Result.success(ShelfStatus.READ)
        viewModel.load("42")

        viewModel.onAssignShelf(ShelfStatus.READ)
        shelf.complete(Result.success(emptyList()))

        assertEquals(ShelfStatus.READ, state.shelfStatus)
        assertEquals(ShelfSource.MANUAL, state.shelfSource)
    }

    @Test
    fun `onAssignShelf failure shows an error snackbar and keeps the shelf`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { shelfRepository.getShelf(any()) } returns
            Result.success(listOf(ShelfEntry(ShelfStatus.WANT_TO_READ, book = book)))
        everySuspend { shelfRepository.assignShelf(any(), any()) } returns Result.failure(AppError.NoConnection)
        viewModel.load("42")

        viewModel.onAssignShelf(ShelfStatus.READ)

        assertEquals(ShelfStatus.WANT_TO_READ, state.shelfStatus)
        assertFalse(state.isMutationInProgress)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())
    }

    @Test
    fun `onToggleLike shows an error snackbar on failure`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { likeRepository.toggleLike("42") } returns Result.failure(AppError.NoConnection)
        viewModel.load("42")

        viewModel.onToggleLike()

        assertFalse(state.isLiked)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())
    }
}
