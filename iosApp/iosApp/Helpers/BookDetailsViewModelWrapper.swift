//
//  BookDetailsViewModelWrapper.swift
//  iosApp
//
import Swift
import Shared

@MainActor
class BookDetailsViewModelWrapper: ObservableObject {
    @Published var book: Shared.Book? = nil
    @Published var detail: Shared.BookDetail? = nil
    @Published var error: Shared.DisplayError? = nil
    @Published var shelfStatus: Shared.ShelfStatus? = nil
    @Published var shelfSource: Shared.ShelfSource? = nil
    @Published var isLiked: Bool = false
    @Published var isMutationInProgress: Bool = false
    @Published var importingBookKey: String? = nil

    private let helper: BookDetailsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = BookDetailsViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.book = state.book
                self.detail = state.detail
                self.error = state.error
                self.shelfStatus = state.shelfStatus
                self.shelfSource = state.shelfSource
                self.isLiked = state.isLiked
                self.isMutationInProgress = state.isMutationInProgress
                self.importingBookKey = state.importingBookKey
            }
        }
        cancellables.append(stateCancellable)
    }

    func load(bookId: String) { helper.load(bookId: bookId) }
    func onRetry() { helper.onRetry() }
    func onBookClicked(_ book: Shared.AuthorTopBook) { helper.onBookClicked(book: book) }
    func onScreenHidden() { helper.onScreenHidden() }
    func onBackClicked() { helper.onBackClicked() }
    func onAssignShelf(_ shelf: Shared.ShelfStatus) { helper.onAssignShelf(shelf: shelf) }
    func onRemoveFromShelf() { helper.onRemoveFromShelf() }
    func onToggleLike() { helper.onToggleLike() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
