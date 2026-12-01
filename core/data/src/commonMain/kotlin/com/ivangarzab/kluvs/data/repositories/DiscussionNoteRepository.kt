package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DiscussionNoteCreateRequestDto
import com.ivangarzab.kluvs.api.models.DiscussionNoteUpdateRequestDto
import com.ivangarzab.kluvs.data.local.source.DiscussionNoteLocalDataSource
import com.ivangarzab.kluvs.data.remote.source.DiscussionNoteRemoteDataSource
import com.ivangarzab.kluvs.model.DiscussionNote

/**
 * Repository for the authenticated member's discussion notes.
 *
 * Each member has at most one note per discussion. All operations are
 * member-scoped, so a signed-in user session is required.
 */
interface DiscussionNoteRepository {

    /**
     * The member's note on a discussion as last saved or loaded, read from the cache. Loading the
     * discussion ([DiscussionRepository.getDiscussionDetail]) and every write below keep it current.
     *
     * @return the note, or null when the member has none (or it couldn't be read)
     */
    suspend fun getSavedNote(discussionId: String): DiscussionNote?

    /**
     * Creates the member's note on a discussion.
     *
     * @param discussionId The ID of the discussion to note
     * @param content The note's content
     * @return Result containing the created [DiscussionNote] if successful
     */
    suspend fun createNote(discussionId: String, content: String): Result<DiscussionNote>

    /**
     * Updates an existing note's content.
     *
     * @param noteId The ID of the note to update
     * @param content The new content
     * @return Result containing the updated [DiscussionNote] if successful
     */
    suspend fun updateNote(noteId: String, content: String): Result<DiscussionNote>

    /**
     * Deletes a note.
     *
     * @param noteId The ID of the note to delete
     * @return Result indicating success or failure
     */
    suspend fun deleteNote(noteId: String): Result<Unit>
}

/**
 * Implementation of [DiscussionNoteRepository]. The member's note is read with its discussion
 * ([DiscussionRepository.getDiscussionDetail]); mutations here write through to the local cache
 * on success.
 */
internal class DiscussionNoteRepositoryImpl(
    private val discussionNoteRemoteDataSource: DiscussionNoteRemoteDataSource,
    private val discussionNoteLocalDataSource: DiscussionNoteLocalDataSource
) : DiscussionNoteRepository {

    override suspend fun getSavedNote(discussionId: String): DiscussionNote? =
        try {
            discussionNoteLocalDataSource.getNote(discussionId)
        } catch (e: Exception) {
            Bark.e("Failed to read the cached note for discussion (ID: $discussionId). Treating it as none.", e)
            null
        }

    override suspend fun createNote(discussionId: String, content: String): Result<DiscussionNote> {
        Bark.d("Creating note for discussion (ID: $discussionId)")
        val result = discussionNoteRemoteDataSource.createNote(
            DiscussionNoteCreateRequestDto(
                discussionId = discussionId,
                content = content
            )
        )

        result.onSuccess { note ->
            Bark.v("Persisting new discussion note to cache (ID: ${note.id})")
            try {
                discussionNoteLocalDataSource.insertNote(note)
                Bark.i("Discussion note created and cached (ID: ${note.id})")
            } catch (e: Exception) {
                Bark.e("Discussion note cache failed. Will fetch from remote if needed.", e)
            }
        }.onFailure { error ->
            Bark.e("Discussion note creation failed. Check input and retry.", error)
        }

        return result
    }

    override suspend fun updateNote(noteId: String, content: String): Result<DiscussionNote> {
        Bark.d("Updating note (ID: $noteId)")
        val result = discussionNoteRemoteDataSource.updateNote(
            DiscussionNoteUpdateRequestDto(
                id = noteId,
                content = content
            )
        )

        result.onSuccess { note ->
            Bark.v("Persisting updated discussion note to cache (ID: ${note.id})")
            try {
                discussionNoteLocalDataSource.insertNote(note)
                Bark.i("Discussion note updated and cached (ID: ${note.id})")
            } catch (e: Exception) {
                Bark.e("Discussion note cache failed. Will fetch updated data from remote.", e)
            }
        }.onFailure { error ->
            Bark.e("Discussion note update failed. Verify input and retry.", error)
        }

        return result
    }

    override suspend fun deleteNote(noteId: String): Result<Unit> {
        Bark.d("Deleting note (ID: $noteId)")
        val result = discussionNoteRemoteDataSource.deleteNote(noteId)

        result.onSuccess {
            Bark.v("Removing discussion note from cache (ID: $noteId)")
            try {
                discussionNoteLocalDataSource.deleteNote(noteId)
            } catch (e: Exception) {
                Bark.e("Discussion note cache removal failed. Will fetch from remote if needed.", e)
            }
        }.onFailure { error ->
            Bark.e("Discussion note deletion failed. Verify note exists and retry.", error)
        }

        return result
    }
}
