package com.ivangarzab.kluvs.ui.settings

import androidx.annotation.StringRes
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.settings.presentation.NotificationSummary
import com.ivangarzab.kluvs.settings.presentation.NotificationToggle
import com.ivangarzab.kluvs.settings.presentation.NotificationToggleGroup

internal const val FAQ_URL = "https://kluvs.com/faq"
internal const val PRIVACY_POLICY_URL = "https://kluvs.com/privacy"
internal const val TERMS_OF_USE_URL = "https://kluvs.com/terms"
internal const val DATA_DELETION_URL = "https://kluvs.com/delete-account"

/** Opens a link in a Custom Tab dressed in the app's theme. */
@Composable
internal fun rememberCustomTabLauncher(): (String) -> Unit {
    val context = LocalContext.current
    val colors = KluvsTheme.colors
    return remember(colors, context) {
        { url ->
            val isDark = colors.background.luminance() < 0.5f
            val scheme = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(colors.background.toArgb())
                .setNavigationBarColor(colors.background.toArgb())
                .build()
            val intent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setColorScheme(if (isDark) CustomTabsIntent.COLOR_SCHEME_DARK else CustomTabsIntent.COLOR_SCHEME_LIGHT)
                .setColorSchemeParams(CustomTabsIntent.COLOR_SCHEME_DARK, scheme)
                .setColorSchemeParams(CustomTabsIntent.COLOR_SCHEME_LIGHT, scheme)
                .build()
            intent.launchUrl(context, url.toUri())
        }
    }
}

@StringRes
internal fun ThemePreference.labelRes(): Int = when (this) {
    ThemePreference.SYSTEM -> R.string.settings_theme_system
    ThemePreference.DARK -> R.string.settings_theme_dark
    ThemePreference.LIGHT -> R.string.settings_theme_light
}

@Composable
internal fun NotificationSummary.label(): String = when (this) {
    NotificationSummary.AllOn -> stringResource(R.string.settings_summary_all_on)
    is NotificationSummary.SomeOn -> pluralStringResource(R.plurals.settings_summary_some_on, count, count)
    NotificationSummary.Off -> stringResource(R.string.settings_summary_off)
    NotificationSummary.BlockedBySystem -> stringResource(R.string.settings_summary_blocked)
}

@StringRes
internal fun AuthProvider.labelRes(): Int = when (this) {
    AuthProvider.EMAIL -> R.string.account_method_email
    AuthProvider.GOOGLE -> R.string.account_method_google
    AuthProvider.DISCORD -> R.string.account_method_discord
    AuthProvider.APPLE -> R.string.account_method_apple
}

internal fun AuthProvider.icon(): IconType = when (this) {
    AuthProvider.EMAIL -> IconType.Email
    AuthProvider.GOOGLE -> IconType.BrandGoogle
    AuthProvider.DISCORD -> IconType.BrandDiscord
    // Android hides the Apple row, so it never asks for Apple's mark
    AuthProvider.APPLE -> IconType.Email
}

/** "Email, Google, Discord and Apple"; "Google". */
@Composable
internal fun List<AuthProvider>.joinedLabels(): String {
    val labels = map { stringResource(it.labelRes()) }
    return when (labels.size) {
        0 -> ""
        1 -> labels.first()
        else -> stringResource(R.string.settings_and, labels.dropLast(1).joinToString(", "), labels.last())
    }
}

@StringRes
internal fun NotificationToggle.labelRes(): Int = when (this) {
    NotificationToggle.REMINDERS -> R.string.notifications_reminders
    NotificationToggle.NEW_DISCUSSIONS -> R.string.notifications_new_discussions
    NotificationToggle.NEW_POSTS -> R.string.notifications_new_posts
    NotificationToggle.NEW_BOOK -> R.string.notifications_new_book
    NotificationToggle.NEW_MEMBERS -> R.string.notifications_new_members
}

@StringRes
internal fun NotificationToggle.captionRes(): Int = when (this) {
    NotificationToggle.REMINDERS -> R.string.notifications_reminders_caption
    NotificationToggle.NEW_DISCUSSIONS -> R.string.notifications_new_discussions_caption
    NotificationToggle.NEW_POSTS -> R.string.notifications_new_posts_caption
    NotificationToggle.NEW_BOOK -> R.string.notifications_new_book_caption
    NotificationToggle.NEW_MEMBERS -> R.string.notifications_new_members_caption
}

@StringRes
internal fun NotificationToggleGroup.headingRes(): Int = when (this) {
    NotificationToggleGroup.DISCUSSIONS -> R.string.notifications_group_discussions
    NotificationToggleGroup.CLUBS -> R.string.notifications_group_clubs
}
