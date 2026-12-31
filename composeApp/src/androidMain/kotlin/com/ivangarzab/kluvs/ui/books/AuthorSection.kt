package com.ivangarzab.kluvs.ui.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ivangarzab.kluvs.designsystem.components.text.ClampedText
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.ivangarzab.kluvs.model.Author

/**
 * "About the Author" body: photo + name/description row, then bio below full-width (mirrors
 * web's vertical stack, not a side-by-side avatar/bio layout). The description is a one-line
 * eyebrow under the name, as on web, and a long bio is cut with "Read more". The section eyebrow header and surrounding divider are owned by the
 * caller, matching the Details/More-by sections. Loading is handled by the screen-level
 * skeleton, not this section — see [BookDetailScreenContent].
 */
@Composable
fun AuthorSection(
    modifier: Modifier = Modifier,
    author: Author
) {
    var isBioExpanded by rememberSaveable(author.name) { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (author.imageUrl != null) {
                SubcomposeAsyncImage(
                    model = author.imageUrl,
                    contentDescription = author.name,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = author.name,
                    style = KluvsTheme.typography.title.medium,
                    color = KluvsTheme.colors.content
                )
                val description = author.description
                if (description != null) {
                    Text(
                        text = description.uppercase(),
                        style = KluvsTheme.typography.eyebrow,
                        color = KluvsTheme.colors.contentMuted
                    )
                }
            }
        }
        val bio = author.bio
        if (bio != null) {
            ClampedText(text = bio, isExpanded = isBioExpanded, onExpand = { isBioExpanded = true })
        }
    }
}
