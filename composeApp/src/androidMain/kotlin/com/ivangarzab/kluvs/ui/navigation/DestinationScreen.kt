package com.ivangarzab.kluvs.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.ui.auth.ForgotPasswordScreen
import com.ivangarzab.kluvs.ui.auth.LoginScreen
import com.ivangarzab.kluvs.ui.auth.SignupScreen
import com.ivangarzab.kluvs.ui.books.BookDetailScreen
import com.ivangarzab.kluvs.ui.books.BooksScreen
import com.ivangarzab.kluvs.ui.clubs.ClubDetailsScreen
import com.ivangarzab.kluvs.ui.clubs.ClubsScreen
import com.ivangarzab.kluvs.ui.clubs.DiscussionScreen
import com.ivangarzab.kluvs.ui.join.JoinScreen
import com.ivangarzab.kluvs.ui.me.MeScreen
import com.ivangarzab.kluvs.ui.settings.AccountSettingsScreen
import com.ivangarzab.kluvs.ui.settings.NotificationSettingsScreen
import com.ivangarzab.kluvs.ui.settings.SettingsScreen

/**
 * The screen for a [ScreenKey] on any stack. [userId] is null while signed out; the signed-in
 * screens never show then, since signing out switches the app root away from Home.
 */
@Composable
fun DestinationScreen(key: ScreenKey, userId: String?) {
    val modifier = Modifier.fillMaxSize()
    when (val destination = key.destination) {
        Destination.Login -> LoginScreen(modifier = modifier)
        Destination.Signup -> SignupScreen(modifier = modifier)
        Destination.ForgotPassword -> ForgotPasswordScreen()
        is Destination.Join -> JoinScreen(modifier = modifier, initialToken = destination.token)
        Destination.Books -> BooksScreen(modifier = modifier)
        is Destination.BookDetails -> BookDetailScreen(modifier = modifier, bookId = destination.bookId)
        is Destination.Discussion -> DiscussionScreen(modifier = modifier, discussionId = destination.discussionId)
        Destination.Me, Destination.Clubs, is Destination.ClubDetails, Destination.Settings,
        Destination.NotificationSettings, Destination.AccountSettings -> when (userId) {
            null -> Bark.e("$destination needs a signed-in user")
            else -> SignedInScreen(destination, userId, modifier)
        }
        // The app root's own children: switched to, never on a stack
        Destination.Splash, Destination.Update, Destination.Home -> Bark.e("$destination isn't a stack screen")
    }
}

@Composable
private fun SignedInScreen(destination: Destination, userId: String, modifier: Modifier) {
    when (destination) {
        Destination.Me -> MeScreen(modifier = modifier, userId = userId)
        Destination.Clubs -> ClubsScreen(modifier = modifier, userId = userId)
        is Destination.ClubDetails -> ClubDetailsScreen(modifier = modifier, clubId = destination.clubId, userId = userId)
        Destination.Settings -> SettingsScreen(userId = userId)
        Destination.NotificationSettings -> NotificationSettingsScreen(userId = userId)
        Destination.AccountSettings -> AccountSettingsScreen(userId = userId)
        else -> Bark.e("$destination isn't a signed-in screen")
    }
}
