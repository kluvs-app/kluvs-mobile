package com.ivangarzab.kluvs.books.presentation

import com.ivangarzab.kluvs.model.AuthorTopBook
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModelHelper

/**
 * The purpose of this class is to wrap the [BookDetailsViewModel] for easier
 * use and access on the iOS side.
 */
@Suppress("unused")
class BookDetailsViewModelHelper : BaseViewModelHelper<BookDetailsState, Nothing>() {

    override val viewModel: BookDetailsViewModel by viewModel()

    fun load(bookId: String) = viewModel.load(bookId)
    fun onRetry() = viewModel.onRetry()
    fun onBookClicked(book: AuthorTopBook) = viewModel.onBookClicked(book)
    fun onScreenHidden() = viewModel.onScreenHidden()
    fun onAssignShelf(shelf: ShelfStatus) = viewModel.onAssignShelf(shelf)
    fun onRemoveFromShelf() = viewModel.onRemoveFromShelf()
    fun onToggleLike() = viewModel.onToggleLike()
}
