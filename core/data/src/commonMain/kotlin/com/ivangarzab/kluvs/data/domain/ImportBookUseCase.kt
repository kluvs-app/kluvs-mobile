package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.BookDetail

/**
 * UseCase for adding a book from Hardcover or Google Books to the Kluvs library, so it gets the
 * Kluvs ID it needs to be opened, shelved, liked or read in a session. A book that's already in
 * the library is returned as is.
 *
 * @param bookRepository Repository for book data
 */
class ImportBookUseCase(
    private val bookRepository: BookRepository
) {
    /**
     * The backend takes exactly one of the two IDs, so [googleVolumeId] is only used when there's
     * no [hardcoverBookId].
     *
     * @return Result containing the imported book's [BookDetail], already cached, or an error
     */
    suspend operator fun invoke(hardcoverBookId: Int?, googleVolumeId: String?): Result<BookDetail> {
        if (hardcoverBookId == null && googleVolumeId == null) {
            Bark.w("Can't import a book without a Hardcover or Google Books ID")
            return Result.failure(AppError.ValidationError())
        }
        return bookRepository.importBook(
            hardcoverBookId = hardcoverBookId,
            googleVolumeId = googleVolumeId.takeIf { hardcoverBookId == null }
        )
    }
}
