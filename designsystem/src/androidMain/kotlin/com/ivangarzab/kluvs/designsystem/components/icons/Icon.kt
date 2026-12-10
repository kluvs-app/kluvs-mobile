package com.ivangarzab.kluvs.designsystem.components.icons

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.ivangarzab.kluvs.designsystem.R

/**
 * Single entry point for every icon in the app. Callers pick an [IconType] instead of
 * reaching for `R.drawable.ic_*` directly. Every icon is a drawable exported from the
 * design system's registry (`design-system/docs/icons.md`), under the same name.
 *
 * Named to shadow `androidx.compose.material3.Icon` deliberately — callers only ever
 * need this one. The wrapped M3 composable is called fully-qualified below to avoid
 * this declaration shadowing itself.
 */
@Composable
fun Icon(
    type: IconType,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    androidx.compose.material3.Icon(
        painter = painterResource(type.toDrawableRes()),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

internal fun IconType.toDrawableRes(): Int = when (this) {
    IconType.Add -> R.drawable.ic_add
    IconType.Back -> R.drawable.ic_back
    IconType.Book -> R.drawable.ic_book
    IconType.BookOutlined -> R.drawable.ic_book_outlined
    IconType.Check -> R.drawable.ic_check
    IconType.ChevronDown -> R.drawable.ic_chevron_down
    IconType.ChevronRight -> R.drawable.ic_chevron_right
    IconType.Close -> R.drawable.ic_close
    IconType.Club -> R.drawable.ic_club
    IconType.ClubOutlined -> R.drawable.ic_club_outlined
    IconType.Edit -> R.drawable.ic_edit
    IconType.Email -> R.drawable.ic_email
    IconType.Error -> R.drawable.ic_error
    IconType.ExternalLink -> R.drawable.ic_external_link
    IconType.Help -> R.drawable.ic_help
    IconType.Info -> R.drawable.ic_info
    IconType.Like -> R.drawable.ic_like
    IconType.LikeOutlined -> R.drawable.ic_like_outlined
    IconType.Link -> R.drawable.ic_link
    IconType.Location -> R.drawable.ic_location
    IconType.Lock -> R.drawable.ic_lock
    IconType.More -> R.drawable.ic_more
    IconType.Offline -> R.drawable.ic_offline
    IconType.Profile -> R.drawable.ic_profile
    IconType.ProfileOutlined -> R.drawable.ic_profile_outlined
    IconType.Reading -> R.drawable.ic_reading
    IconType.ReadingOff -> R.drawable.ic_reading_off
    IconType.Schedule -> R.drawable.ic_schedule
    IconType.Search -> R.drawable.ic_search
    IconType.SignOut -> R.drawable.ic_sign_out
    IconType.Visibility -> R.drawable.ic_visibility
    IconType.VisibilityOff -> R.drawable.ic_visibility_off
    IconType.BrandDiscord -> R.drawable.brand_discord
    IconType.BrandGoogle -> R.drawable.brand_google
}
