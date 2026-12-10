import SwiftUI
import Shared

/// The view for a `Destination` on any stack, mirroring Android's `DestinationScreen`. `userId`
/// is nil while signed out; the signed-in screens never show then, since signing out switches
/// the app root away from Home.
struct DestinationView: View {
    let destination: any Shared.Destination
    let userId: String?

    var body: some View {
        switch destination {
        case is Shared.DestinationLogin:
            AuthView(mode: .login)
        case is Shared.DestinationSignup:
            AuthView(mode: .signup)
        case is Shared.DestinationForgotPassword:
            ForgotPasswordView()
        case let join as Shared.DestinationJoin:
            JoinView(initialToken: join.token)
        case is Shared.DestinationBooks:
            BooksView()
        case let book as Shared.DestinationBookDetails:
            BookDetailView(bookId: book.bookId)
        case let discussion as Shared.DestinationDiscussion:
            DiscussionView(discussionId: discussion.discussionId)
        case is Shared.DestinationMe, is Shared.DestinationClubs, is Shared.DestinationClubDetails,
             is Shared.DestinationSettings, is Shared.DestinationNotificationSettings,
             is Shared.DestinationAccountSettings:
            if let userId {
                signedInView(userId: userId)
            } else {
                let _ = Bark.e("\(destination) needs a signed-in user")
                EmptyView()
            }
        default:
            // The app root's own children: switched to, never on a stack
            let _ = Bark.e("\(destination) isn't a stack screen")
            EmptyView()
        }
    }

    @ViewBuilder
    private func signedInView(userId: String) -> some View {
        switch destination {
        case is Shared.DestinationMe:
            MeView(userId: userId)
        case is Shared.DestinationClubs:
            ClubsView(userId: userId)
        case let club as Shared.DestinationClubDetails:
            ClubDetailView(userId: userId, clubId: club.clubId)
        case is Shared.DestinationSettings:
            SettingsView(userId: userId)
        case is Shared.DestinationNotificationSettings:
            NotificationSettingsView(userId: userId)
        case is Shared.DestinationAccountSettings:
            AccountSettingsView(userId: userId)
        default:
            let _ = Bark.e("\(destination) isn't a signed-in screen")
            EmptyView()
        }
    }
}
