package com.ivangarzab.kluvs.books.di

import com.ivangarzab.kluvs.books.domain.AssignShelfUseCase
import com.ivangarzab.kluvs.books.domain.GetBookEnrichmentUseCase
import com.ivangarzab.kluvs.books.domain.GetLikeStatusUseCase
import com.ivangarzab.kluvs.books.domain.GetShelfUseCase
import com.ivangarzab.kluvs.books.domain.RemoveFromShelfUseCase
import com.ivangarzab.kluvs.books.domain.ToggleLikeUseCase
import com.ivangarzab.kluvs.books.presentation.BookDetailsViewModel
import com.ivangarzab.kluvs.books.presentation.BooksViewModel
import com.ivangarzab.kluvs.books.presentation.OpenedBooks
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val booksFeatureModule = module {
    // Use Cases
    factoryOf(::GetShelfUseCase)
    factoryOf(::AssignShelfUseCase)
    factoryOf(::RemoveFromShelfUseCase)
    factoryOf(::ToggleLikeUseCase)
    factoryOf(::GetBookEnrichmentUseCase)
    factoryOf(::GetLikeStatusUseCase)

    // Temporary: books opened on the detail screen, until it loads from a book ID alone
    singleOf(::OpenedBooks)

    // ViewModels
    factoryOf(::BooksViewModel)
    factoryOf(::BookDetailsViewModel)
}
