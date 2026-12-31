//
//  BooksViewModelWrapper.swift
//  iosApp
//
import Swift
import Shared

enum ShelfScreenState {
    case loading
    case error(Shared.DisplayError)
    case empty
    case content
}

@MainActor
class BooksViewModelWrapper: ObservableObject {
    @Published var shelfScreenState: ShelfScreenState = .loading
    @Published var isRefreshingShelf: Bool = false
    @Published var shelfEntries: [Shared.ShelfEntry] = []
    @Published var likedBookIds: Set<String> = []
    @Published var query: String = ""
    /// The query the results belong to.
    @Published var searchedQuery: String = ""
    @Published var isSearching: Bool = false
    /// Whether the query has no answer yet: it's being searched for, or about to be.
    @Published var isSearchPending: Bool = false
    @Published var searchError: Shared.DisplayError? = nil
    @Published var searchResults: [Shared.BookSearchResult] = []
    @Published var isLoadingMore: Bool = false
    @Published var hasMoreSearchResults: Bool = false
    @Published var isMutationInProgress: Bool = false
    /// Key of the search result being added to Kluvs, to open it afterwards.
    @Published var importingBookKey: String? = nil

    private let helper: BooksViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = BooksViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.shelfScreenState = {
                    if !state.shelfEntries.isEmpty { return .content }
                    if state.isLoadingShelf { return .loading }
                    if let error = state.shelfError { return .error(error) }
                    return .empty
                }()
                self.isRefreshingShelf = state.isLoadingShelf
                self.shelfEntries = state.shelfEntries
                self.likedBookIds = Set(state.likedBookIds)
                self.query = state.query
                self.searchedQuery = state.searchedQuery
                self.isSearching = state.isSearching
                self.isSearchPending = state.isSearchPending
                self.searchError = state.searchError
                self.searchResults = state.searchResults
                self.isLoadingMore = state.isLoadingMore
                self.hasMoreSearchResults = state.hasMoreSearchResults
                self.isMutationInProgress = state.isMutationInProgress
                self.importingBookKey = state.importingBookKey
            }
        }
        cancellables.append(stateCancellable)
    }

    func loadShelf(forceRefresh: Bool = false) { helper.loadShelf(forceRefresh: forceRefresh) }
    func onBookClicked(_ book: Shared.Book) { helper.onBookClicked(book: book) }
    func onSearchResultClicked(_ result: Shared.BookSearchResult) { helper.onSearchResultClicked(result: result) }
    func onScreenHidden() { helper.onScreenHidden() }
    func onQueryChange(_ newQuery: String) {
        let kept = helper.onQueryChange(query: newQuery)
        guard kept != newQuery else { return }
        // The field only drops the text past the limit if it sees the query change
        query = newQuery
        Task { if query == newQuery { query = kept } }
    }
    func search(_ query: String) { helper.search(query: query) }
    func loadMoreSearchResults() { helper.loadMoreSearchResults() }
    func onAssignShelf(bookId: String, shelf: Shared.ShelfStatus) {
        helper.onAssignShelf(bookId: bookId, shelf: shelf)
    }
    func onRemoveFromShelf(bookId: String) { helper.onRemoveFromShelf(bookId: bookId) }
    func onToggleLike(bookId: String) { helper.onToggleLike(bookId: bookId) }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
