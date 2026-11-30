package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.DiscussionNoteRepository
import com.ivangarzab.kluvs.model.DiscussionNote
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * UseCase for saving what the member typed in My Notes as their private note on a discussion.
 *
 * Each save builds on the note as last saved: the first creates it and later ones update it. Text
 * that's empty after trimming deletes an existing note (the API rejects empty content) and never
 * creates one, and text that matches the saved note saves nothing.
 *
 * Saves run one at a time, so one that waited its turn sees what the one before it saved; that's
 * why this UseCase holds a lock. Self-serve, ownership-scoped write: no role gating is needed.
 *
 * @param discussionNoteRepository Repository for discussion note data
 */
class SaveDiscussionNoteUseCase(
    private val discussionNoteRepository: DiscussionNoteRepository
) {
    data class Params(
        val discussionId: String,
        val content: String
    )

    sealed interface Outcome {
        /** The text matched the saved note: nothing was sent. */
        data object Unchanged : Outcome
        /** The note as saved now, or null once it's deleted. */
        data class Saved(val note: DiscussionNote?) : Outcome
    }

    private val mutex = Mutex()

    suspend operator fun invoke(params: Params): Result<Outcome> = mutex.withLock {
        val content = params.content
        val saved = discussionNoteRepository.getSavedNote(params.discussionId)
        when {
            content.isBlank() && saved == null -> Result.success(Outcome.Unchanged)
            content.isBlank() && saved != null ->
                discussionNoteRepository.deleteNote(saved.id).map { Outcome.Saved(null) }
            saved == null ->
                discussionNoteRepository.createNote(params.discussionId, content).map { Outcome.Saved(it) }
            content == saved.content -> Result.success(Outcome.Unchanged)
            else ->
                discussionNoteRepository.updateNote(saved.id, content).map { Outcome.Saved(it) }
        }.onSuccess { outcome ->
            if (outcome is Outcome.Saved) Bark.i("Discussion note saved (Discussion ID: ${params.discussionId})")
        }.onFailure {
            Bark.e("Failed to save discussion note (Discussion ID: ${params.discussionId}). Retry.", it)
        }
    }
}
