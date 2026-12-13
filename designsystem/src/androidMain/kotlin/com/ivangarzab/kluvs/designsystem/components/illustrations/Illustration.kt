package com.ivangarzab.kluvs.designsystem.components.illustrations

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R

// design-system tokens.json § component.illustration.size.mobile
private val ILLUSTRATION_SIZE = 240.dp

// design-system tokens.json § component.illustration.inline-size.mobile
private val ILLUSTRATION_INLINE_SIZE = 160.dp

/**
 * The woodcut spot illustrations from design-system/docs/illustrations.md, one per empty, error
 * or blocking screen.
 */
enum class IllustrationType(@DrawableRes internal val drawable: Int) {
    BOOK_SEARCH(R.drawable.illustration_book_search),
    CONNECTION_ERROR(R.drawable.illustration_connection_error),
    EMPTY_BOARD(R.drawable.illustration_empty_board),
    EMPTY_CLUBS(R.drawable.illustration_empty_clubs),
    EMPTY_DISCUSSIONS(R.drawable.illustration_empty_discussions),
    EMPTY_MEMBERS(R.drawable.illustration_empty_members),
    EMPTY_SHELF(R.drawable.illustration_empty_shelf),
    EMPTY_TRACKING(R.drawable.illustration_empty_tracking),
    ERROR(R.drawable.illustration_error),
    FORCE_UPDATE(R.drawable.illustration_force_update),
    INVITE_INVALID(R.drawable.illustration_invite_invalid),
    NO_SESSION(R.drawable.illustration_no_session),
}

/**
 * Draws the [type] illustration at the token size. The same PNG is used on light and dark,
 * untinted, and it must sit directly on the screen background, never on a card or bar.
 *
 * @param isInline the smaller inline size, for a state inside one section of a screen.
 */
@Composable
fun Illustration(
    type: IllustrationType,
    modifier: Modifier = Modifier,
    isInline: Boolean = false,
) {
    Image(
        modifier = modifier.size(if (isInline) ILLUSTRATION_INLINE_SIZE else ILLUSTRATION_SIZE),
        painter = painterResource(type.drawable),
        contentDescription = null,
    )
}
