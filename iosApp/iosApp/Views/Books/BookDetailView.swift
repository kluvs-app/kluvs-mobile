import SwiftUI
import Shared
//
//  BookDetailView.swift
//  iosApp
//
import DesignSystem

/// Book detail screen: cover header, genre chips, shelf/like actions, "About",
/// "Details", "About the Author", and "More by this author". Mirrors web's
/// `BooksPage.tsx` detail panel section order, and Android's `BookDetailScreen`.
struct BookDetailView: View {
    let bookId: String

    @StateObject private var viewModel = BookDetailsViewModelWrapper()

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            TopAppBar(header: String(localized: "book_eyebrow"), onNavigateBack: { viewModel.onBackClicked() })

            if viewModel.isMutationInProgress {
                ProgressView()
                    .progressViewStyle(LinearProgressViewStyle())
                    .tint(KluvsTheme.colors.accent)
            }

            if viewModel.detail == nil, let error = viewModel.error {
                ErrorView(error: error, onRetry: { viewModel.onRetry() })
            } else {
                ScrollView {
                    VStack(alignment: .leading, spacing: 20) {
                        // Known before the details when the book is cached from elsewhere
                        if let book = viewModel.book {
                            coverHeader(book)
                        }
                        if let detail = viewModel.detail {
                            sections(for: detail)
                        } else {
                            BookDetailSkeleton(showsHeader: viewModel.book == nil)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 12)
                    .padding(.bottom, 32)
                }
            }
        }
        .background(KluvsTheme.colors.background)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear {
            // Leaves on its own when the book is gone (see BookDetailsViewModel)
            viewModel.load(bookId: bookId)
        }
        .onDisappear { viewModel.onScreenHidden() }
        .screenEffects(viewModel.screenEffectSource)
    }

    /// The cover with the title, subtitle and meta line beside it.
    private func coverHeader(_ book: Shared.Book) -> some View {
        HStack(alignment: .top, spacing: 16) {
            coverView(book)
                .frame(width: 120, height: 180)
                .overlay {
                    if viewModel.shelfSource == .session {
                        BookCoverCorner(contentDescription: String(localized: "kluvs_read_corner"))
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: 4))

            VStack(alignment: .leading, spacing: 4) {
                Text(book.title)
                    .kluvsStyle(KluvsTheme.typography.headline.small, feature: true)
                    .foregroundColor(KluvsTheme.colors.content)
                if let subtitle = viewModel.detail?.subtitle {
                    Text(subtitle)
                        .kluvsStyle(KluvsTheme.typography.title.small)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
                Text(book.metaLine(publisher: viewModel.detail?.publisher))
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
        }
    }

    @ViewBuilder
    private func sections(for detail: Shared.BookDetail) -> some View {
        // Genres, with the source of the book's data after the last one
        FlowLayout(spacing: 8) {
            ForEach(Array(detail.genres.prefix(5)), id: \.self) { genre in
                CategoryChip(text: genre)
            }
            CreditInfo(credit: detail.dataCredit, contentDescription: String(localized: "book_data_source"))
        }
        // Alone on the line, the icon itself starts at the margin, not its touch area
        .offset(x: detail.genres.isEmpty ? -6 : 0)

        BookDetailActionsView(
            shelfStatus: viewModel.shelfStatus,
            isLiked: viewModel.isLiked,
            isMutationInProgress: viewModel.isMutationInProgress,
            onShelfChange: { shelf in
                if let shelf {
                    viewModel.onAssignShelf(shelf)
                } else {
                    viewModel.onRemoveFromShelf()
                }
            },
            onToggleLike: { viewModel.onToggleLike() }
        )

        Divider()

        // About
        VStack(alignment: .leading, spacing: 12) {
            SectionEyebrow(String(localized: "book_about"))
            // `.description` collides with NSObject's inherited debug description — Kotlin/
            // Native exports the real field as `description_` to avoid the clash.
            if let description = detail.description_ {
                Text(description)
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.content)
            } else {
                Text(String(localized: "book_no_description"))
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .italic()
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
        }

        let detailRows = detail.detailRows
        if !detailRows.isEmpty {
            Divider()
            VStack(alignment: .leading, spacing: 4) {
                SectionEyebrow(String(localized: "book_details"))
                ForEach(Array(detailRows.enumerated()), id: \.element.id) { index, row in
                    if index > 0 { Divider() }
                    DetailRowView(label: row.label, value: row.value)
                }
            }
        }

        if let author = detail.author {
            // A name alone would only repeat the line under the title
            if author.description_ != nil || author.bio != nil || author.imageUrl != nil {
                Divider()
                VStack(alignment: .leading, spacing: 12) {
                    HStack(spacing: 0) {
                        SectionEyebrow(String(localized: "book_about_the_author"))
                        if let bioCredit = author.bioCredit {
                            CreditInfo(credit: bioCredit, contentDescription: String(localized: "author_bio_source"))
                        }
                    }
                    AuthorSectionView(author: author)
                }
            }

            if !author.topBooks.isEmpty {
                Divider()
                VStack(alignment: .leading, spacing: 12) {
                    SectionEyebrow(.localized("book_more_by_x", author.name))
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(alignment: .top, spacing: 12) {
                            ForEach(author.topBooks, id: \.key) { topBook in
                                BookCard(
                                    title: topBook.title,
                                    author: author.name,
                                    year: topBook.releaseYear,
                                    imageUrl: topBook.coverUrl,
                                    isImporting: viewModel.importingBookKey == topBook.key,
                                    onTap: { viewModel.onBookClicked(topBook) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func coverView(_ book: Shared.Book) -> some View {
        if let urlString = book.imageUrl, let url = URL(string: urlString) {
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

private struct SectionEyebrow: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text.uppercased())
            .kluvsStyle(KluvsTheme.typography.eyebrow)
            .foregroundColor(KluvsTheme.colors.contentMuted)
    }
}

private struct CategoryChip: View {
    let text: String

    var body: some View {
        Text(text)
            .kluvsStyle(KluvsTheme.typography.label)
            .foregroundColor(KluvsTheme.colors.contentMuted)
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .overlay(Capsule().stroke(KluvsTheme.colors.divider, lineWidth: 1))
    }
}

private struct DetailRowView: View {
    let label: String
    let value: String

    var body: some View {
        HStack(alignment: .top, spacing: 24) {
            Text(label)
                .kluvsStyle(KluvsTheme.typography.caption)
                .foregroundColor(KluvsTheme.colors.contentMuted)
                .frame(width: 90, alignment: .leading)
            Text(value)
                .kluvsStyle(KluvsTheme.typography.caption)
                .foregroundColor(KluvsTheme.colors.content)
        }
        .padding(.vertical, 12)
    }
}

/// Minimal wrapping HStack layout for category chips (mirrors Compose's `FlowRow`).
private struct FlowLayout: Layout {
    var spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let width = proposal.width ?? .infinity
        var rowWidth: CGFloat = 0
        var totalHeight: CGFloat = 0
        var rowHeight: CGFloat = 0

        for subview in subviews {
            // Limited to the line, so a long genre wraps instead of running off the screen
            let size = subview.sizeThatFits(ProposedViewSize(width: width, height: nil))
            if rowWidth + size.width > width, rowWidth > 0 {
                totalHeight += rowHeight + spacing
                rowWidth = 0
                rowHeight = 0
            }
            rowWidth += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
        totalHeight += rowHeight
        return CGSize(width: width, height: totalHeight)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX
        var y = bounds.minY
        var rowHeight: CGFloat = 0

        for subview in subviews {
            let size = subview.sizeThatFits(ProposedViewSize(width: bounds.width, height: nil))
            if x + size.width > bounds.maxX, x > bounds.minX {
                x = bounds.minX
                y += rowHeight + spacing
                rowHeight = 0
            }
            subview.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(size))
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
    }
}

#Preview {
    NavigationStack {
        BookDetailView(bookId: "1")
    }
    .environmentObject(RootSnackbars())
}
