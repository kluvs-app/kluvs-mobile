package com.ivangarzab.kluvs.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.books.presentation.BookDetailsState
import com.ivangarzab.kluvs.books.presentation.BookDetailsViewModel
import com.ivangarzab.kluvs.designsystem.components.ErrorScreen
import com.ivangarzab.kluvs.designsystem.components.bookcover.BookCoverCorner
import com.ivangarzab.kluvs.designsystem.components.bookcover.BookCoverPlaceholder
import com.ivangarzab.kluvs.model.Author
import com.ivangarzab.kluvs.model.AuthorBioSource
import com.ivangarzab.kluvs.model.AuthorTopBook
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.feature
import com.ivangarzab.kluvs.ui.components.CreditInfo
import com.ivangarzab.kluvs.ui.components.OnScreenHidden
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import com.ivangarzab.kluvs.ui.components.resolve
import org.koin.compose.viewmodel.koinViewModel

/**
 * Book detail screen: cover header, genre chips, shelf/like actions, "About",
 * "Details", "About the Author", and "More by this author". Mirrors web's
 * `BooksPage.tsx` detail panel section order (see [kluvs-frontend] for reference).
 */
@Composable
fun BookDetailScreen(
    modifier: Modifier = Modifier,
    bookId: String,
    viewModel: BookDetailsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(bookId) {
        viewModel.load(bookId)
    }

    OnScreenHidden(viewModel::onScreenHidden)

    ScreenEffectHost(viewModel.screenEffects)

    Box(modifier = modifier) {
        BookDetailScreenContent(
            modifier = Modifier.fillMaxSize(),
            state = state,
            onNavigateBack = viewModel::onBackClicked,
            onRetry = viewModel::onRetry,
            onBookClick = viewModel::onBookClicked,
            onAssignShelf = viewModel::onAssignShelf,
            onRemoveFromShelf = viewModel::onRemoveFromShelf,
            onToggleLike = viewModel::onToggleLike
        )
    }
}

@Composable
fun BookDetailScreenContent(
    modifier: Modifier = Modifier,
    state: BookDetailsState,
    onNavigateBack: () -> Unit = {},
    onRetry: () -> Unit = {},
    onBookClick: (AuthorTopBook) -> Unit = {},
    onAssignShelf: (ShelfStatus) -> Unit = {},
    onRemoveFromShelf: () -> Unit = {},
    onToggleLike: () -> Unit = {}
) {
    Column(
        modifier = modifier.background(color = KluvsTheme.colors.background)
    ) {
        TopAppBar(
            header = stringResource(R.string.book_eyebrow),
            onNavigateBack = onNavigateBack,
        )

        if (state.isMutationInProgress) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val detail = state.detail
        val error = state.error
        when {
            detail != null -> BookDetailBody(
                state = state,
                detail = detail,
                onBookClick = onBookClick,
                onAssignShelf = onAssignShelf,
                onRemoveFromShelf = onRemoveFromShelf,
                onToggleLike = onToggleLike
            )
            error != null -> ErrorScreen(
                message = error.message.resolve(),
                isNoConnection = error.isNoConnection,
                onRetry = onRetry
            )
            else -> BookDetailSkeleton(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).padding(bottom = 32.dp),
                header = state.book?.let { book -> { CoverHeader(book = book, shelfSource = state.shelfSource) } }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookDetailBody(
    state: BookDetailsState,
    detail: BookDetail,
    onBookClick: (AuthorTopBook) -> Unit,
    onAssignShelf: (ShelfStatus) -> Unit,
    onRemoveFromShelf: () -> Unit,
    onToggleLike: () -> Unit
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        CoverHeader(
            book = detail.book,
            subtitle = detail.subtitle,
            publisher = detail.publisher,
            shelfSource = state.shelfSource
        )

        // Genres, with the source of the book's data after the last one
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            detail.genres.take(5).forEach { genre ->
                CategoryChip(genre)
            }
            val (creditResId, creditUrl) = detail.dataCredit()
            CreditInfo(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    // Alone on the line, the icon itself starts at the margin, not its touch area
                    .offset(x = if (detail.genres.isEmpty()) (-6).dp else 0.dp),
                creditResId = creditResId,
                contentDescription = stringResource(R.string.book_data_source),
                url = creditUrl
            )
        }

        BookDetailActions(
            shelfStatus = state.shelfStatus,
            isLiked = state.isLiked,
            isMutationInProgress = state.isMutationInProgress,
            onShelfChange = { shelf ->
                if (shelf == null) onRemoveFromShelf() else onAssignShelf(shelf)
            },
            onToggleLike = onToggleLike
        )

        HorizontalDivider()

        // About
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionEyebrow(stringResource(R.string.book_about))
            val description = detail.description
            Text(
                text = description ?: stringResource(R.string.book_no_description),
                style = KluvsTheme.typography.body.medium,
                fontStyle = if (description == null) FontStyle.Italic else FontStyle.Normal,
                color = if (description == null) {
                    KluvsTheme.colors.contentMuted
                } else {
                    KluvsTheme.colors.content
                }
            )
        }

        val detailRows = detail.detailRows()
        if (detailRows.isNotEmpty()) {
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionEyebrow(stringResource(R.string.book_details))
                detailRows.forEachIndexed { index, (labelRes, value) ->
                    if (index > 0) HorizontalDivider()
                    DetailRow(label = stringResource(labelRes), value = value)
                }
            }
        }

        val author = detail.author ?: return@Column

        // A name alone would only repeat the line under the title
        if (author.description != null || author.bio != null || author.imageUrl != null) {
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionEyebrow(stringResource(R.string.book_about_the_author))
                    author.bioCredit()?.let { (creditResId, creditUrl) ->
                        CreditInfo(
                            creditResId = creditResId,
                            contentDescription = stringResource(R.string.author_bio_source),
                            url = creditUrl
                        )
                    }
                }
                AuthorSection(modifier = Modifier.fillMaxWidth(), author = author)
            }
        }

        if (author.topBooks.isNotEmpty()) {
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionEyebrow(stringResource(R.string.book_more_by_x, author.name))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(author.topBooks, key = { it.key }) { topBook ->
                        BookCard(
                            modifier = Modifier.width(120.dp),
                            title = topBook.title,
                            author = author.name,
                            year = topBook.releaseYear,
                            imageUrl = topBook.coverUrl,
                            isImporting = state.importingBookKey == topBook.key,
                            onClick = { onBookClick(topBook) }
                        )
                    }
                }
            }
        }
    }
}

/** The cover with the title, subtitle and meta line beside it. */
@Composable
private fun CoverHeader(
    book: Book,
    subtitle: String? = null,
    publisher: String? = null,
    shelfSource: ShelfSource? = null
) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(4.dp))
        ) {
            SubcomposeAsyncImage(
                model = book.imageUrl,
                contentDescription = book.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = { BookCoverPlaceholder(modifier = Modifier.fillMaxWidth()) },
                error = { BookCoverPlaceholder(modifier = Modifier.fillMaxWidth()) }
            )
            if (shelfSource == ShelfSource.SESSION) {
                BookCoverCorner(contentDescription = stringResource(R.string.kluvs_read_corner))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = book.title,
                style = KluvsTheme.typography.headline.small.feature(),
                color = KluvsTheme.colors.content
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = KluvsTheme.typography.title.small,
                    color = KluvsTheme.colors.contentMuted
                )
            }
            Text(
                text = book.metaLine(publisher),
                style = KluvsTheme.typography.caption,
                color = KluvsTheme.colors.contentMuted
            )
        }
    }
}

@Composable
private fun SectionEyebrow(text: String) {
    Text(
        text = text.uppercase(),
        style = KluvsTheme.typography.eyebrow,
        color = KluvsTheme.colors.contentMuted
    )
}

@Composable
private fun CategoryChip(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .border(1.dp, KluvsTheme.colors.divider, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        style = KluvsTheme.typography.label,
        color = KluvsTheme.colors.contentMuted
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.width(90.dp),
            style = KluvsTheme.typography.caption,
            color = KluvsTheme.colors.contentMuted
        )
        Text(
            text = value,
            style = KluvsTheme.typography.caption,
            color = KluvsTheme.colors.content
        )
    }
}

@PreviewLightDark
@Composable
fun Preview_BookDetailScreen() = KluvsTheme {
    BookDetailScreenContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = BookDetailsState(
            detail = BookDetail(
                book = Book(id = "1", title = "The Hobbit", author = "J.R.R. Tolkien", year = 1937, isbn = null),
                subtitle = "There and Back Again",
                description = "In a hole in the ground there lived a hobbit.",
                genres = listOf("Fantasy", "Classics", "Adventure"),
                hardcoverUrl = "https://hardcover.app/books/the-hobbit",
                author = Author(
                    name = "J.R.R. Tolkien",
                    description = "English writer",
                    bio = List(10) { "Tolkien wrote for years before he published." }.joinToString(" "),
                    bioSource = AuthorBioSource.WIKIPEDIA,
                    topBooks = listOf(AuthorTopBook(hardcoverBookId = 2, title = "Roverandom", releaseYear = 1998))
                )
            ),
            isLoading = false,
            shelfStatus = ShelfStatus.CURRENTLY_READING
        )
    )
}

@PreviewLightDark
@Composable
private fun Preview_BookDetailScreen_Loading() = KluvsTheme {
    BookDetailScreenContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = BookDetailsState(
            book = Book(id = "1", title = "The Hobbit", author = "J.R.R. Tolkien", year = 1937, isbn = null)
        )
    )
}
