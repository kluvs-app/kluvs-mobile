package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.SessionRepository
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.model.Session
import kotlinx.datetime.LocalDateTime

/**
 * UseCase for changing the book a club is reading: replaces its active session with a new one.
 * The old session and its discussions are deleted, and its readers carry over.
 *
 * Retrying with the same [Params.newSessionId] never creates a second session.
 *
 * Requires [Role.ADMIN] or [Role.OWNER] authorization.
 */
class ReplaceSessionUseCase(
    private val sessionRepository: SessionRepository
) : BaseAdminUseCase<ReplaceSessionUseCase.Params, Session>() {

    override val requiredRoles = ADMIN_AND_ABOVE

    data class Params(
        val sessionId: String,
        val newSessionId: String,
        val clubId: String,
        val book: Book,
        val dueDate: LocalDateTime?
    )

    override suspend fun execute(params: Params): Result<Session> {
        Bark.d("Replacing session (Session ID: ${params.sessionId}, Book: ${params.book.title})")
        return sessionRepository.replaceSession(
            sessionId = params.sessionId,
            newSessionId = params.newSessionId,
            clubId = params.clubId,
            book = params.book,
            dueDate = params.dueDate
        )
            .onSuccess { Bark.i("Session replaced (Session ID: ${params.sessionId}, New ID: ${it.id})") }
            .onFailure { Bark.e("Failed to replace session (Session ID: ${params.sessionId}). Retry.", it) }
    }
}
