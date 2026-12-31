package com.ivangarzab.kluvs.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.bookcover.BookCoverCorner
import com.ivangarzab.kluvs.designsystem.components.bookcover.BookCoverPlaceholder
import com.ivangarzab.kluvs.designsystem.components.loading.LoadingSpinner
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * A single book tile: cover (with the Corner for Kluvs-session books), title,
 * author, and year. Purely a browsing tile — tapping navigates to the book detail screen,
 * where shelf/like functionality actually lives.
 *
 * @param isImporting shows a spinner over the cover while the book is added to Kluvs to be opened
 */
@Composable
fun BookCard(
    modifier: Modifier = Modifier,
    title: String,
    author: String,
    year: Int?,
    imageUrl: String?,
    shelfSource: ShelfSource? = null,
    isImporting: Boolean = false,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp))) { // radius.sm — design-system/docs/book-cover.md
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f),
                    contentScale = ContentScale.Crop,
                    loading = { BookCoverPlaceholder(modifier = Modifier.fillMaxWidth()) },
                    error = { BookCoverPlaceholder(modifier = Modifier.fillMaxWidth()) }
                )

                if (shelfSource == ShelfSource.SESSION) {
                    BookCoverCorner(contentDescription = stringResource(R.string.kluvs_read_corner))
                }

                if (isImporting) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(KluvsTheme.colors.background.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingSpinner()
                    }
                }
            }

            Column {
                Text(
                    text = title,
                    style = KluvsTheme.typography.title.small,
                    color = KluvsTheme.colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = author,
                    style = KluvsTheme.typography.caption,
                    color = KluvsTheme.colors.contentMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (year != null) {
                    Text(
                        text = year.toBookYearText(),
                        style = KluvsTheme.typography.caption,
                        color = KluvsTheme.colors.contentMuted
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_BookCard_Importing() = KluvsTheme {
    Box(modifier = Modifier.background(color = KluvsTheme.colors.background)) {
        BookCard(
            modifier = Modifier.width(120.dp),
            title = "Roverandom",
            author = "J.R.R. Tolkien",
            year = 1998,
            imageUrl = null,
            isImporting = true
        )
    }
}

@PreviewLightDark
@Composable
fun Preview_BookCard() = KluvsTheme {
    Box(
        modifier = Modifier
            .background(color = KluvsTheme.colors.background)
    ) {
        BookCard(
            modifier = Modifier.width(120.dp),
            title = "The Hobbit",
            author = "J.R.R. Tolkien",
            year = 1937,
            imageUrl = null,
            shelfSource = ShelfSource.SESSION
        )
    }
}
