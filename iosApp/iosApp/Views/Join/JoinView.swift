import SwiftUI
import Shared
import DesignSystem

// design-system tokens.json § spacing (the iOS DesignSystem has no spacing tokens yet)
private let gutter: CGFloat = 20            // spacing.5
private let nameToMembers: CGFloat = 24     // spacing.6
private let membersToCount: CGFloat = 12    // spacing.3
private let countToCard: CGFloat = 32       // spacing.8
private let cardPadding: CGFloat = 16       // spacing.4
// design-system tokens.json § radius.card and docs/book-cover.md (`md`)
private let cardRadius: CGFloat = 12
private let coverWidth: CGFloat = 80

/// The Join screen, the first screen of the Join flow (design-system/docs/screens/join.md).
/// It's presented from an invite Universal Link (`initialToken` set: phase 1 is skipped and the
/// invitation loads right away) and from "Join with a code" on the Clubs list (phase 1, an
/// empty code field). Joining closes the flow and opens the club in the Clubs tab, with
/// "Welcome to {club}". Renders `JoinState` top to bottom as its KDoc describes. Mirrors
/// Android's `JoinScreen`.
struct JoinView: View {
    var initialToken: String? = nil

    @StateObject private var viewModel = JoinViewModelWrapper()

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            TopAppBar(header: String(localized: "join_title"), onNavigateBack: { viewModel.onBackClicked() })

            if viewModel.invitation is Shared.InvitationStatus.Invalid {
                EmptyState(
                    heading: String(localized: "join_invalid_heading"),
                    body: String(localized: "join_invalid_body"),
                    illustration: .inviteInvalid
                ) {
                    SecondaryButton(text: String(localized: "join_try_another_code"), action: { viewModel.onTryAnotherCode() })
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                content
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(KluvsTheme.colors.background)
        .toolbar(.hidden, for: .navigationBar)
        .screenEffects(viewModel.screenEffectSource)
        .task {
            viewModel.onStart(initialToken: initialToken)
        }
    }

    private var content: some View {
        VStack(spacing: 0) {
            VStack(alignment: .leading, spacing: 0) {
                if viewModel.showsCodeField {
                    InputField(
                        label: String(localized: "join_code_label"),
                        value: Binding(
                            get: { viewModel.codeInput },
                            set: { viewModel.onCodeChanged($0) }
                        ),
                        error: viewModel.codeError,
                        helperText: String(localized: "join_code_hint"),
                        placeholder: String(localized: "join_code_placeholder"),
                        enabled: viewModel.isCodeFieldEnabled,
                        keyboardType: .URL
                    )
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .padding(.top, 16)
                }

                if viewModel.showsCodeLine, let shortCode = viewModel.shortCode {
                    CodeLine(code: shortCode, onChange: { viewModel.onChangeCode() })
                        .padding(.top, 4)
                }

                invitationSpace
            }
            .padding(.horizontal, gutter)

            if viewModel.showsJoin {
                PrimaryButton(
                    text: String(localized: viewModel.isJoining ? "join_in_progress" : "join_action"),
                    action: { viewModel.onJoinClicked() },
                    enabled: viewModel.canJoin,
                    fillWidth: true
                )
                .padding(.horizontal, gutter)
                .padding(.top, 12)
                .padding(.bottom, 12)
            }
        }
    }

    /// The space between the field or code line and Join: the invitation, centered vertically as
    /// a group, or its spinner or section error.
    @ViewBuilder
    private var invitationSpace: some View {
        switch viewModel.invitation {
        case let loaded as Shared.InvitationStatus.Loaded:
            GeometryReader { geometry in
                ScrollView {
                    InvitationView(invitation: loaded)
                        .padding(.vertical, 24)
                        .frame(width: geometry.size.width)
                        .frame(minHeight: geometry.size.height)
                }
                .scrollBounceBehavior(.basedOnSize)
                .scrollIndicators(.hidden)
            }
        case is Shared.InvitationStatus.Loading:
            LoadingSpinner()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        case is Shared.InvitationStatus.CouldNotLoad:
            EmptyState(
                heading: String(localized: "join_unreachable_heading"),
                body: String(localized: "join_unreachable_body"),
                illustration: .connectionError,
                inline: true
            ) {
                PrimaryButton(text: String(localized: "button_retry"), action: { viewModel.onRetry() })
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        default:
            Spacer()
        }
    }
}

/// Phase 2's code line: `ic_link`, the code shortened in the middle in Mono, and "Change".
private struct CodeLine: View {
    let code: String
    let onChange: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            // screen.join.code-icon: 16
            Icon(type: .link, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                .frame(width: 16, height: 16)
            Text(code)
                .kluvsStyle(KluvsTheme.typography.mono)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .lineLimit(1)
                .frame(maxWidth: .infinity, alignment: .leading)
            TextButton(text: String(localized: "button_change"), action: onChange)
        }
        .frame(height: 40)
    }
}

/// The invitation: who's inviting, the member row, the count line and the Now reading card.
private struct InvitationView: View {
    let invitation: Shared.InvitationStatus.Loaded

    private var preview: Shared.InvitePreview { invitation.preview }

    var body: some View {
        VStack(spacing: 0) {
            Text(String(localized: "join_invited_to").uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)

            Text(preview.name)
                .kluvsStyle(KluvsTheme.typography.headline.medium)
                .foregroundColor(KluvsTheme.colors.content)
                .multilineTextAlignment(.center)
                .padding(.top, 8)

            FillAvatarStack(initials: preview.memberInitials, total: Int(preview.memberCount))
                .padding(.top, nameToMembers)

            Text(preview.countLine)
                .kluvsStyle(KluvsTheme.typography.caption)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .padding(.top, membersToCount)

            NowReadingCard(book: preview.currentBook, nextDiscussion: invitation.nextDiscussion)
                .padding(.top, countToCard)
        }
        .frame(maxWidth: .infinity)
    }
}

/// The Now reading Standard Card, or "Between books" when the club has no current read.
private struct NowReadingCard: View {
    let book: Shared.InviteBook?
    let nextDiscussion: Shared.NextDiscussionInfo?

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        Group {
            if let book {
                HStack(alignment: .top, spacing: 16) {
                    // No Corner: the viewer hasn't read it with Kluvs yet
                    BookCoverImage(imageUrl: book.imageUrl, width: coverWidth)
                    bookInfo(book)
                }
            } else {
                VStack(spacing: 4) {
                    Text("join_between_books_heading")
                        .kluvsStyle(KluvsTheme.typography.title.medium, feature: true)
                        .foregroundColor(KluvsTheme.colors.content)
                    Text("join_between_books_body")
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
            }
        }
        .padding(cardPadding)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(KluvsTheme.colors.card)
        .clipShape(RoundedRectangle(cornerRadius: cardRadius))
        .overlay {
            // Standard Card, light style: 1px border (docs/cards.md)
            if colorScheme == .light {
                RoundedRectangle(cornerRadius: cardRadius).strokeBorder(KluvsTheme.colors.divider, lineWidth: 1)
            }
        }
    }

    private func bookInfo(_ book: Shared.InviteBook) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(String(localized: "join_now_reading").uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)

            Text(book.title)
                .kluvsStyle(KluvsTheme.typography.title.medium, feature: true)
                .foregroundColor(KluvsTheme.colors.content)
                .padding(.top, 6)

            if let author = book.author {
                Text(author)
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .padding(.top, 2)
            }

            if let nextDiscussion {
                Spacer(minLength: 12)
                Rectangle()
                    .fill(KluvsTheme.colors.divider)
                    .frame(height: 1)
                HStack(alignment: .top, spacing: 8) {
                    Icon(type: .schedule, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                        .frame(width: 16, height: 16)
                        .padding(.top, 1)
                    VStack(alignment: .leading, spacing: 0) {
                        Text(nextDiscussion.whenText)
                            .kluvsStyle(KluvsTheme.typography.label)
                            .foregroundColor(KluvsTheme.colors.content)
                        Text(nextDiscussion.hintText)
                            .kluvsStyle(KluvsTheme.typography.caption)
                            .foregroundColor(KluvsTheme.colors.contentMuted)
                    }
                }
                .padding(.top, 12)
            }
        }
        .frame(maxWidth: .infinity, minHeight: coverWidth * 3 / 2, alignment: .topLeading)
    }
}

// MARK: - Previews

private func previewInvitation(
    memberCount: Int32 = 42,
    book: Shared.InviteBook? = Shared.InviteBook(title: "The Left Hand of Darkness", author: "Ursula K. Le Guin", imageUrl: nil),
    nextDiscussion: Shared.NextDiscussionInfo? = Shared.NextDiscussionInfo(daysAway: 1, date: Shared.Kotlinx_datetimeLocalDateTime(year: 2027, month: 1, day: 5, hour: 19, minute: 0, second: 0, nanosecond: 0))
) -> Shared.InvitationStatus.Loaded {
    let initials = ["MR", "DO", "AS", "BC", "CD", "DP", "EF", "GH", "IJ", "KL", "MN", "OP", "QR", "ST"]
    let preview = Shared.InvitePreview(
        id: "club-1",
        name: "The Tuesday Night Readers",
        memberCount: memberCount,
        memberInitials: Array(initials.prefix(Int(memberCount))),
        currentBook: book,
        nextDiscussionAt: nil,
        foundedYear: 2019
    )
    return Shared.InvitationStatus.Loaded(
        preview: preview,
        nextDiscussion: book == nil ? nil : nextDiscussion
    )
}

#Preview("Invitation") {
    InvitationView(invitation: previewInvitation())
        .padding(.horizontal, gutter)
        .frame(maxHeight: .infinity)
        .background(KluvsTheme.colors.background)
}

#Preview("Invitation — one member, between books") {
    InvitationView(invitation: previewInvitation(memberCount: 1, book: nil))
        .padding(.horizontal, gutter)
        .frame(maxHeight: .infinity)
        .background(KluvsTheme.colors.background)
}

#Preview("Invitation — no author, no discussion") {
    InvitationView(invitation: previewInvitation(
        book: Shared.InviteBook(title: "Beowulf", author: nil, imageUrl: nil),
        nextDiscussion: nil
    ))
    .padding(.horizontal, gutter)
    .frame(maxHeight: .infinity)
    .background(KluvsTheme.colors.background)
}

#Preview("Code line") {
    CodeLine(code: "152b059d…6c7652", onChange: {})
        .padding(.horizontal, gutter)
        .background(KluvsTheme.colors.background)
}

#Preview("Screen") {
    JoinView()
        .environmentObject(RootSnackbars())
}
