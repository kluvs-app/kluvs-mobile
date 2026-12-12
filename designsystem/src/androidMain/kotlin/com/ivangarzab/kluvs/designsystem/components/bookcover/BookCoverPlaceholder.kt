package com.ivangarzab.kluvs.designsystem.components.bookcover

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * The design system's "no cover" artwork, shown when a book has no cover image and while one
 * loads. Full bleed, no label. See design-system/docs/book-cover.md.
 *
 * The artwork follows [KluvsTheme] rather than the system setting, which the app can override.
 */
@Composable
fun BookCoverPlaceholder(
    modifier: Modifier = Modifier
) {
    val isDark = KluvsTheme.colors.background.luminance() < 0.5f
    Image(
        painter = painterResource(
            if (isDark) R.drawable.illustration_no_cover_dark else R.drawable.illustration_no_cover_light
        ),
        contentDescription = null,
        modifier = modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
}

@PreviewLightDark
@Composable
fun Preview_BookCoverPlaceholder() = KluvsTheme {
    BookCoverPlaceholder(
        modifier = Modifier
            .width(120.dp)
            .aspectRatio(2f / 3f)
    )
}
