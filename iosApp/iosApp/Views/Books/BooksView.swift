//
//  BooksView.swift
//  iosApp
//
import SwiftUI
import Shared
import DesignSystem

private let shelfSections: [Shared.ShelfStatus] = [.currentlyReading, .read, .wantToRead, .notFinished]
private let searchDebounceNanoseconds: UInt64 = 400_000_000

struct BooksView: View {
    @StateObject private var viewModel = BooksViewModelWrapper()
    @State private var isSearchActive = false
    @State private var searchTask: Task<Void, Never>?

    var body: some View {
        VStack(spacing: 0) {
            BooksTopBar(
                isSearchActive: Binding(
                    get: { isSearchActive },
                    set: { newValue in
                        isSearchActive = newValue
                        // Closing search also clears the query — matches the old
                        // onBackClick behavior this binding replaces.
                        if !newValue { viewModel.onQueryChange("") }
                    }
                ),
                isSearching: viewModel.isSearching,
                query: Binding(
                    get: { viewModel.query },
                    set: { viewModel.onQueryChange($0) }
                )
            )

            if viewModel.isMutationInProgress {
                ProgressView()
                    .progressViewStyle(LinearProgressViewStyle())
                    .tint(KluvsTheme.colors.accent)
            }

            if isSearchActive {
                SearchContent(viewModel: viewModel)
            } else {
                ShelfContent(
                    viewModel: viewModel,
                    onBookTap: { book in
                        viewModel.onBookClicked(book)
                    },
                    onSearchBooks: { isSearchActive = true }
                )
            }
        }
        // BooksTopBar already provides this screen's own header (mirrors Android's
        // HomeView comment: every tab owns its top bar, the system one is unused). Left
        // showing, its empty large-title bar still reserves space and appears to be what
        // was fighting our custom bar's own height animation when search opened the
        // keyboard — the visible symptom being the whole bar jumping up toward the status
        // bar.
        .toolbar(.hidden, for: .navigationBar)
        .onAppear { viewModel.loadShelf() }
        .onDisappear { viewModel.onScreenHidden() }
        .onChange(of: viewModel.query) { _, query in
            searchTask?.cancel()
            // Results already on screen aren't searched again
            guard isSearchActive, query != viewModel.searchedQuery else { return }
            searchTask = Task {
                try? await Task.sleep(nanoseconds: searchDebounceNanoseconds)
                guard !Task.isCancelled else { return }
                viewModel.search(query)
            }
        }
        .screenEffects(viewModel.screenEffectSource)
    }
}

// MARK: - Shelf

private struct ShelfContent: View {
    @ObservedObject var viewModel: BooksViewModelWrapper
    let onBookTap: (Shared.Book) -> Void
    var onSearchBooks: () -> Void = {}

    var body: some View {
        switch viewModel.shelfScreenState {
        case .loading:
            BooksShelfSkeleton()
        case .error(let error):
            ErrorView(error: error, onRetry: { viewModel.loadShelf() })
        case .empty:
            EmptyState(
                heading: String(localized: "shelf_empty_heading"),
                body: String(localized: "shelf_empty_body"),
                illustration: .emptyShelf
            ) {
                SecondaryButton(text: String(localized: "shelf_empty_action"), action: onSearchBooks)
            }
        case .content:
            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    ForEach(shelfSections, id: \.ordinal) { section in
                        let entries = viewModel.shelfEntries.filter { $0.shelf == section }
                        if !entries.isEmpty {
                            ShelfSectionView(section: section, entries: entries, onBookTap: onBookTap)
                        }
                    }
                }
                .padding(.bottom, 16)
            }
            .kluvsPullToRefresh(isRefreshing: viewModel.isRefreshingShelf) {
                viewModel.loadShelf(forceRefresh: true)
            }
        }
    }
}

private struct ShelfSectionView: View {
    let section: Shared.ShelfStatus
    let entries: [Shared.ShelfEntry]
    let onBookTap: (Shared.Book) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(alignment: .center, spacing: 8) {
                // Eyebrow — design-system component.eyebrow: IBM Plex Sans 11px/500, uppercase, 0.14em tracking
                Text(section.label.uppercased())
                    .kluvsStyle(KluvsTheme.typography.eyebrow)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                Text(verbatim: "\(entries.count)")
                    .kluvsStyle(KluvsTheme.typography.finePrint)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 4)

            ScrollView(.horizontal, showsIndicators: false) {
                // .top, not the default .center — otherwise a 2-line title pushes that card
                // taller, and HStack's default center alignment drops its cover out of line with
                // the shorter, 1-line-title cards next to it.
                HStack(alignment: .top, spacing: 12) {
                    ForEach(entries, id: \.book.id) { entry in
                        BookCard(
                            title: entry.book.title,
                            author: entry.book.author,
                            year: entry.book.year,
                            imageUrl: entry.book.imageUrl,
                            shelfSource: entry.source,
                            onTap: { onBookTap(entry.book) }
                        )
                    }
                }
                .padding(.horizontal, 16)
            }
        }
    }
}

// MARK: - Search

private struct SearchContent: View {
    @ObservedObject var viewModel: BooksViewModelWrapper

    private let gridColumns = [GridItem(.adaptive(minimum: 120), spacing: 12)]

    var body: some View {
        Group {
            if viewModel.query.trimmingCharacters(in: .whitespaces).isEmpty {
                SearchEmptyState(
                    heading: String(localized: "start_typing"),
                    bodyText: String(localized: "start_typing_hint"),
                    illustration: .bookSearch
                )
            } else if viewModel.isSearchPending && viewModel.searchResults.isEmpty {
                LoadingView()
            } else if let error = viewModel.searchError {
                ErrorView(error: error, onRetry: { viewModel.search(viewModel.query) })
            } else if viewModel.searchResults.isEmpty {
                // Text only, by design (design-system/docs/states.md)
                SearchEmptyState(
                    heading: String(localized: "no_matches"),
                    bodyText: .localized("no_books_found_for_x", viewModel.query)
                )
            } else {
                ScrollView {
                    LazyVGrid(columns: gridColumns, spacing: 12) {
                        ForEach(viewModel.searchResults, id: \.key) { result in
                            BookCard(
                                title: result.title,
                                author: result.author,
                                year: result.releaseYear,
                                imageUrl: result.coverUrl,
                                isImporting: viewModel.importingBookKey == result.key,
                                onTap: { viewModel.onSearchResultClicked(result) }
                            )
                            .onAppear {
                                if result.key == viewModel.searchResults.last?.key {
                                    viewModel.loadMoreSearchResults()
                                }
                            }
                        }
                    }
                    .padding(16)

                    if viewModel.isLoadingMore {
                        LoadingSpinner(size: 24)
                            .padding(.vertical, 16)
                    }
                }
                // The only other way to dismiss the keyboard is the search bar's back arrow,
                // which also exits search — this lets scrolling the results dismiss it instead.
                .scrollDismissesKeyboard(.immediately)
                // A new search starts from the top
                .id(viewModel.searchedQuery)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

// Neither the "haven't searched yet" nor the "no matches" variant has a real destination to
// send the user to, so this carries no action.
private struct SearchEmptyState: View {
    let heading: String
    let bodyText: String
    var illustration: IllustrationType? = nil

    var body: some View {
        EmptyState(heading: heading, body: bodyText, illustration: illustration)
    }
}

#Preview {
    BooksView()
        .environmentObject(RootSnackbars())
}
