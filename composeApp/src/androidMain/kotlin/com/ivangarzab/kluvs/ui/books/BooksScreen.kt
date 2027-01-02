package com.ivangarzab.kluvs.ui.books

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.books.presentation.BooksState
import com.ivangarzab.kluvs.books.presentation.BooksViewModel
import com.ivangarzab.kluvs.designsystem.components.appbars.SearchTopAppBar
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.model.ShelfEntry
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.presentation.state.ScreenState
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.components.EmptyState
import com.ivangarzab.kluvs.designsystem.components.illustrations.IllustrationType
import com.ivangarzab.kluvs.designsystem.components.ErrorScreen
import com.ivangarzab.kluvs.designsystem.components.buttons.SecondaryButton
import com.ivangarzab.kluvs.designsystem.components.loading.LoadingSpinner
import com.ivangarzab.kluvs.designsystem.components.loading.PullToRefreshContainer
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.OnScreenHidden
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import com.ivangarzab.kluvs.ui.components.resolve
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

private val SHELF_SECTIONS = listOf(
    ShelfStatus.CURRENTLY_READING,
    ShelfStatus.READ,
    ShelfStatus.WANT_TO_READ,
    ShelfStatus.NOT_FINISHED
)

private enum class BooksView { Shelf, Search }

private const val SEARCH_DEBOUNCE_MS = 400L

@Composable
fun BooksScreen(
    modifier: Modifier = Modifier,
    viewModel: BooksViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()

    // Runs each time the shelf comes back on screen, so a shelf change made on a book's detail
    // screen shows up here
    LaunchedEffect(Unit) {
        viewModel.loadShelf()
    }

    OnScreenHidden(viewModel::onScreenHidden)

    ScreenEffectHost(viewModel.screenEffects)

    Box(modifier = modifier) {
        BooksScreenContent(
            modifier = Modifier.fillMaxSize(),
            state = state,
            onRetryShelf = { viewModel.loadShelf() },
            onRefreshShelf = { viewModel.loadShelf(forceRefresh = true) },
            onQueryChange = viewModel::onQueryChange,
            onSearch = viewModel::search,
            onLoadMoreSearchResults = viewModel::loadMoreSearchResults,
            onBookClick = viewModel::onBookClicked,
            onSearchResultClick = viewModel::onSearchResultClicked
        )
    }
}

@Composable
fun BooksScreenContent(
    modifier: Modifier = Modifier,
    state: BooksState,
    onRetryShelf: () -> Unit = {},
    onRefreshShelf: () -> Unit = onRetryShelf,
    onQueryChange: (String) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onLoadMoreSearchResults: () -> Unit = {},
    onBookClick: (Book) -> Unit = {},
    onSearchResultClick: (BookSearchResult) -> Unit = {}
) {
    // Saved, so coming back from a book found by searching shows the results again
    var view by rememberSaveable { mutableStateOf(BooksView.Shelf) }

    // Debounce search, matching web's 400ms delay. Results already on screen aren't searched again.
    LaunchedEffect(state.query) {
        if (view == BooksView.Search && state.query != state.searchedQuery) {
            delay(SEARCH_DEBOUNCE_MS)
            onSearch(state.query)
        }
    }

    Column(modifier = modifier) {
        SearchTopAppBar(
            header = stringResource(R.string.books),
            title = stringResource(R.string.your_shelf_title),
            isSearchActive = view == BooksView.Search,
            onSearchActiveChange = { active ->
                view = if (active) BooksView.Search else BooksView.Shelf
                if (!active) onQueryChange("")
            },
            searchQuery = state.query,
            onSearchQueryChange = onQueryChange,
            isSearchLoading = state.isSearching,
            searchPlaceholder = stringResource(R.string.search_books_hint),
        )

        if (state.isMutationInProgress) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        when (view) {
            BooksView.Shelf -> {
                ShelfContent(
                    modifier = Modifier.weight(1f),
                    state = state,
                    onRetry = onRetryShelf,
                    onRefresh = onRefreshShelf,
                    onBookClick = onBookClick,
                    onSearchBooks = { view = BooksView.Search }
                )
            }
            BooksView.Search -> {
                SearchContent(
                    modifier = Modifier.weight(1f),
                    state = state,
                    onRetry = { onSearch(state.query) },
                    onLoadMore = onLoadMoreSearchResults,
                    onResultClick = onSearchResultClick
                )
            }
        }
    }
}

@Composable
private fun ShelfContent(
    modifier: Modifier = Modifier,
    state: BooksState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit = onRetry,
    onBookClick: (Book) -> Unit,
    onSearchBooks: () -> Unit = {}
) {
    val shelfError = state.shelfError
    val screenState = when {
        state.shelfEntries.isNotEmpty() -> ScreenState.Content
        state.isLoadingShelf -> ScreenState.Loading
        shelfError != null -> ScreenState.Error(shelfError)
        else -> ScreenState.Empty
    }

    AnimatedContent(
        targetState = screenState,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "ShelfTransition",
        modifier = modifier
    ) { targetState ->
        when (targetState) {
            is ScreenState.Loading -> BooksShelfSkeleton(modifier = Modifier.fillMaxSize())
            is ScreenState.Error -> ErrorScreen(
                message = targetState.error.message.resolve(),
                isNoConnection = targetState.error.isNoConnection,
                onRetry = onRetry
            )
            is ScreenState.Empty -> {
                EmptyState(
                    modifier = Modifier.fillMaxSize(),
                    heading = stringResource(R.string.shelf_empty_heading),
                    illustration = IllustrationType.EMPTY_SHELF,
                    body = stringResource(R.string.shelf_empty_body),
                    action = { SecondaryButton(text = stringResource(R.string.shelf_empty_action), onClick = onSearchBooks) },
                )
            }
            is ScreenState.Content -> {
                PullToRefreshContainer(
                    isLoading = state.isLoadingShelf,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val entriesBySection = state.shelfEntries.groupBy { it.shelf }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SHELF_SECTIONS.forEach { section ->
                            val entries = entriesBySection[section].orEmpty()
                            if (entries.isNotEmpty()) {
                                item(key = section.name) {
                                    ShelfSection(
                                        section = section,
                                        entries = entries,
                                        onBookClick = onBookClick
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfSection(
    modifier: Modifier = Modifier,
    section: ShelfStatus,
    entries: List<ShelfEntry>,
    onBookClick: (Book) -> Unit
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(
                text = stringResource(section.labelRes()).uppercase(),
                style = KluvsTheme.typography.eyebrow,
                color = KluvsTheme.colors.contentMuted
            )
            Text(
                text = entries.size.toString(),
                style = KluvsTheme.typography.finePrint,
                color = KluvsTheme.colors.contentMuted
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(entries, key = { it.book.id }) { entry ->
                BookCard(
                    modifier = Modifier.width(120.dp),
                    title = entry.book.title,
                    author = entry.book.author,
                    year = entry.book.year,
                    imageUrl = entry.book.imageUrl,
                    shelfSource = entry.source,
                    onClick = { onBookClick(entry.book) }
                )
            }
        }
    }
}

@Composable
private fun SearchContent(
    modifier: Modifier = Modifier,
    state: BooksState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit = {},
    onResultClick: (BookSearchResult) -> Unit
) {
    val searchError = state.searchError

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.query.isBlank() -> {
                SearchEmptyState(
                    heading = stringResource(R.string.start_typing),
                    body = stringResource(R.string.start_typing_hint),
                    illustration = IllustrationType.BOOK_SEARCH,
                )
            }
            state.isSearchPending && state.searchResults.isEmpty() -> LoadingScreen()
            searchError != null -> ErrorScreen(
                message = searchError.message.resolve(),
                isNoConnection = searchError.isNoConnection,
                onRetry = onRetry
            )
            state.searchResults.isEmpty() -> {
                // Text only, by design (design-system/docs/states.md)
                SearchEmptyState(
                    heading = stringResource(R.string.no_matches),
                    body = stringResource(R.string.no_books_found_for_x, state.query),
                )
            }
            else -> {
                // A new search starts from the top
                val gridState = key(state.searchedQuery) { rememberLazyGridState() }

                LaunchedEffect(gridState, state.searchResults.size, state.nextSearchCursor) {
                    snapshotFlow {
                        val lastVisibleIndex = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                        // Not the grid's item count: it includes the loading spinner
                        lastVisibleIndex >= state.searchResults.size - 4
                    }.collect { isNearEnd ->
                        if (isNearEnd) onLoadMore()
                    }
                }

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    gridItems(state.searchResults, key = { it.key }) { result ->
                        BookCard(
                            modifier = Modifier.fillMaxWidth(),
                            title = result.title,
                            author = result.author,
                            year = result.releaseYear,
                            imageUrl = result.coverUrl,
                            isImporting = state.importingBookKey == result.key,
                            onClick = { onResultClick(result) }
                        )
                    }
                    if (state.isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingSpinner()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyState(heading: String, body: String, illustration: IllustrationType? = null) {
    // Neither the "haven't searched yet" nor the "no matches" variant has a real destination
    // to send the user to, so this carries no action.
    EmptyState(modifier = Modifier.fillMaxSize(), heading = heading, body = body, illustration = illustration)
}

@PreviewLightDark
@Composable
fun Preview_BooksScreen_Empty() = KluvsTheme {
    BooksScreenContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = BooksState(isLoadingShelf = false)
    )
}

@PreviewLightDark
@Composable
fun Preview_BooksScreen_WithShelf() = KluvsTheme {
    BooksScreenContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = BooksState(
            isLoadingShelf = false,
            shelfEntries = fakeShelfEntries()
        )
    )
}

private fun fakeShelfEntries(): List<ShelfEntry> = listOf(
    ShelfEntry(
        shelf = ShelfStatus.CURRENTLY_READING,
        source = ShelfSource.SESSION,
        book = Book(id = "1", title = "The Hobbit", author = "J.R.R. Tolkien", year = 1937, isbn = "978-0-395-07122-1")
    ),
    ShelfEntry(
        shelf = ShelfStatus.CURRENTLY_READING,
        book = Book(id = "2", title = "Dune", author = "Frank Herbert", year = 1965, isbn = "978-0-441-01359-3")
    ),
    ShelfEntry(
        shelf = ShelfStatus.READ,
        source = ShelfSource.SESSION,
        book = Book(id = "3", title = "Project Hail Mary", author = "Andy Weir", year = 2021, isbn = "978-0-593-13520-4")
    ),
    ShelfEntry(
        shelf = ShelfStatus.WANT_TO_READ,
        book = Book(id = "4", title = "The Fifth Season", author = "N.K. Jemisin", year = 2015, isbn = "978-0-316-22929-6")
    ),
    ShelfEntry(
        shelf = ShelfStatus.NOT_FINISHED,
        book = Book(id = "5", title = "Infinite Jest", author = "David Foster Wallace", year = 1996, isbn = "978-0-316-92004-9")
    )
)

@PreviewLightDark
@Composable
private fun Preview_BooksSearch_StartTyping() = KluvsTheme {
    SearchContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = BooksState(isLoadingShelf = false),
        onRetry = {},
        onResultClick = {},
    )
}

@PreviewLightDark
@Composable
private fun Preview_BooksSearch_NoMatches() = KluvsTheme {
    SearchContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = BooksState(isLoadingShelf = false, query = "hobbbit", searchedQuery = "hobbbit"),
        onRetry = {},
        onResultClick = {},
    )
}
