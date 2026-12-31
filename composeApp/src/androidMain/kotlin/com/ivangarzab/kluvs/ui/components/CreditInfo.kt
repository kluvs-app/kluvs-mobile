package com.ivangarzab.kluvs.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Small info icon that opens a popover with a third-party credit ([CreditText]), for sources that
 * must be credited where their data shows without a line of text on the page.
 *
 * @param url the link of a credit whose resource takes one
 */
@Composable
fun CreditInfo(
    @StringRes creditResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    url: String? = null,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        // Smaller than an IconButton to sit in a line of chips or text; `clickable` still gives it
        // the minimum touch target
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { isOpen = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                type = IconType.Info,
                contentDescription = contentDescription,
                tint = KluvsTheme.colors.contentMuted,
                modifier = Modifier.size(16.dp),
            )
        }
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            shape = RoundedCornerShape(8.dp),
            containerColor = KluvsTheme.colors.cardAlt,
        ) {
            CreditText(
                resId = creditResId,
                modifier = Modifier.widthIn(max = 240.dp).padding(horizontal = 12.dp),
                url = url,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_CreditInfo() = KluvsTheme {
    CreditInfo(
        creditResId = R.string.book_credit_hardcover_x,
        contentDescription = "Book data source",
        url = "https://hardcover.app/books/the-hobbit",
    )
}
