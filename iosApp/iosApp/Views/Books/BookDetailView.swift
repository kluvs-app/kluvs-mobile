import SwiftUI
import Shared
//
//  BookDetailView.swift
//  iosApp
//
import DesignSystem

private func primaryAuthor(_ author: String) -> String {
    let parts = author.components(separatedBy: try! NSRegularExpression(pattern: "\\s*(?:,|&| and )\\s*", options: .caseInsensitive))
    return parts.first?.trimmingCharacters(in: .whitespaces) ?? author
}

private extension String {
    func components(separatedBy regex: NSRegularExpression) -> [String] {
        let range = NSRange(startIndex..., in: self)
        var result: [String] = []
        var lastEnd = startIndex
        regex.enumerateMatches(in: self, range: range) { match, _, _ in
            guard let match, let matchRange = Range(match.range, in: self) else { return }
            result.append(String(self[lastEnd..<matchRange.lowerBound]))
            lastEnd = matchRange.upperBound
        }
        result.append(String(self[lastEnd...]))
        return result
    }
}

/// Book detail screen: cover header, category chips, shelf/like actions, "About",
/// "Details", "About the Author", and "More by this author". Mirrors web's
/// `BooksPage.tsx` detail panel section order, and Android's `BookDetailScreen`.
struct BookDetailView: View {
    let bookId: String

    @StateObject private var viewModel = BookDetailsViewModelWrapper()

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            TopAppBar(header: String(localized: "book_eyebrow"), onNavigateBack: { viewModel.onBackClicked() })

            ScrollView {
                VStack(alignment: .leading, spacing: 4) {
                    if viewModel.isLoadingEnrichment {
                        BookDetailSkeleton()
                            .padding(.horizontal, 16)
                            .padding(.top, 12)
                            .padding(.bottom, 32)
                    } else {
                        if viewModel.isMutationInProgress {
                            ProgressView()
                                .progressViewStyle(LinearProgressViewStyle())
                                .tint(KluvsTheme.colors.accent)
                        }

                        if let currentBook = viewModel.book {
                            content(for: currentBook)
                                .padding(.horizontal, 16)
                                .padding(.top, 12)
                                .padding(.bottom, 32)
                        }
                    }
                }
            }
        }
        .background(KluvsTheme.colors.background)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear {
            // Leaves on its own when the book can't be loaded (see BookDetailsViewModel.load)
            viewModel.load(bookId: bookId)
        }
        .screenEffects(viewModel.screenEffectSource)
    }

    @ViewBuilder
    private func content(for currentBook: Shared.Book) -> some View {
        let volumeInfo = viewModel.enrichment?.volumeInfo

        VStack(alignment: .leading, spacing: 20) {
            // Cover header
            HStack(alignment: .top, spacing: 16) {
                coverView(currentBook)
                    .frame(width: 120, height: 180)
                    .overlay {
                        if viewModel.shelfSource == .session {
                            BookCoverCorner(contentDescription: String(localized: "kluvs_read_corner"))
                        }
                    }
                    .clipShape(RoundedRectangle(cornerRadius: 4))

                VStack(alignment: .leading, spacing: 4) {
                    Text(currentBook.title)
                        .kluvsStyle(KluvsTheme.typography.headline.small, feature: true)
                        .foregroundColor(KluvsTheme.colors.content)
                    if let subtitle = volumeInfo?.subtitle {
                        Text(subtitle)
                            .kluvsStyle(KluvsTheme.typography.title.small)
                            .foregroundColor(KluvsTheme.colors.contentMuted)
                    }
                    Text(currentBook.metaLine(volumeInfo: volumeInfo))
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
            }

            if let categories = volumeInfo?.categories, !categories.isEmpty {
                FlowLayout(spacing: 8) {
                    ForEach(Array(categories.prefix(5)), id: \.self) { category in
                        CategoryChip(text: category)
                    }
                }
            }

            BookDetailActionsView(
                isRegistered: viewModel.isRegistered,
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
                if let description = volumeInfo?.description_ {
                    Text(description)
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.content)
                } else {
                    Text(String(localized: "book_no_description"))
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .italic()
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
                SourceCredit("credits_book_data")
            }

            let detailRows = currentBook.detailRows(volumeInfo: volumeInfo)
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

            if viewModel.isLoadingEnrichment || viewModel.enrichment?.author != nil {
                Divider()
                VStack(alignment: .leading, spacing: 12) {
                    SectionEyebrow(String(localized: "book_about_the_author"))
                    AuthorSectionView(isLoading: viewModel.isLoadingEnrichment, author: viewModel.enrichment?.author)
                    if !viewModel.isLoadingEnrichment {
                        SourceCredit("credits_author_data")
                    }
                }
            }

            let authorBooks = viewModel.enrichment?.authorBooks ?? []
            if !authorBooks.isEmpty {
                Divider()
                VStack(alignment: .leading, spacing: 12) {
                    SectionEyebrow(.localized("book_more_by_x", primaryAuthor(currentBook.author)))
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 12) {
                            ForEach(authorBooks, id: \.id) { authorBook in
                                BookCard(book: authorBook, onTap: { viewModel.onBookClicked(authorBook) })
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

/// Small attribution line under third-party content (Google Books / Wikipedia). Takes a
/// localization key rather than a resolved string so the Markdown links in the value render
/// as tappable — `String(localized:)` would flatten them to plain text.
private struct SourceCredit: View {
    let key: LocalizedStringKey
    init(_ key: LocalizedStringKey) { self.key = key }

    var body: some View {
        Text(key)
            .kluvsStyle(KluvsTheme.typography.finePrint)
            .foregroundColor(KluvsTheme.colors.contentMuted)
            .tint(KluvsTheme.colors.accent)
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
            let size = subview.sizeThatFits(.unspecified)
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
            let size = subview.sizeThatFits(.unspecified)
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
