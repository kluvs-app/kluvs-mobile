import SwiftUI
import Shared
//
//  BookCard.swift
//  iosApp
//
import DesignSystem

/// A single book tile: cover (with the Corner for Kluvs-session books), title,
/// author, and year. Purely a browsing tile — tapping navigates to the book detail screen,
/// where shelf/like functionality actually lives. `isImporting` shows a spinner over the cover
/// while the book is added to Kluvs to be opened.
struct BookCard: View {
    let title: String
    let author: String
    let year: KotlinInt?
    let imageUrl: String?
    var shelfSource: Shared.ShelfSource? = nil
    var isImporting: Bool = false
    var onTap: () -> Void = {}

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            // Explicit frame, not `.aspectRatio(_, contentMode: .fit)` — `.fit` sizes off
            // whichever branch of `coverView` is active (loaded image vs. placeholder) instead
            // of always landing on exactly 120x180, which is what made cards look inconsistently
            // sized card-to-card. Mirrors Android's `fillMaxWidth().aspectRatio(2f/3f)`, which
            // pins the width first rather than letting content dictate the frame.
            coverView
                .frame(width: 120, height: 180)
                .overlay {
                    if shelfSource == .session {
                        BookCoverCorner(contentDescription: String(localized: "kluvs_read_corner"))
                    }
                }
                .overlay {
                    if isImporting {
                        KluvsTheme.colors.background.opacity(0.6)
                        LoadingSpinner()
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: 4)) // radius.sm — design-system/docs/book-cover.md

            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .kluvsStyle(KluvsTheme.typography.title.small)
                    .foregroundColor(KluvsTheme.colors.content)
                    .lineLimit(2)
                    .frame(maxWidth: .infinity, alignment: .topLeading)
                Text(author)
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .lineLimit(1)
                // Always reserve the year line's height, even when there's no year to show —
                // `year` is nullable, and omitting the row entirely made those cards shorter.
                Text(year?.bookYearText ?? " ")
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(year != nil ? KluvsTheme.colors.contentMuted : .clear)
            }
        }
        .frame(width: 120)
        .contentShape(Rectangle())
        .onTapGesture(perform: onTap)
    }

    @ViewBuilder
    private var coverView: some View {
        if let urlString = imageUrl, let url = URL(string: urlString) {
            AsyncImage(url: url) { phase in
                switch phase {
                case .success(let image):
                    image.resizable().aspectRatio(contentMode: .fill)
                default:
                    BookCoverPlaceholder()
                }
            }
        } else {
            BookCoverPlaceholder()
        }
    }
}

#Preview {
    HStack(alignment: .top, spacing: 12) {
        BookCard(title: "The Hobbit", author: "J.R.R. Tolkien", year: 1937, imageUrl: nil, shelfSource: .session)
        BookCard(title: "Roverandom", author: "J.R.R. Tolkien", year: 1998, imageUrl: nil, isImporting: true)
    }
    .padding()
}
