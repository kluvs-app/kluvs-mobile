package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.data.repositories.DiscussionNoteRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.DiscussionNote
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveDiscussionNoteUseCaseTest {

    private val discussionNoteRepository = mock<DiscussionNoteRepository>()
    private val useCase = SaveDiscussionNoteUseCase(discussionNoteRepository)

    /** The note as the repository's cache has it; successful writes update it, as the real one does. */
    private var savedNote: DiscussionNote? = null

    private fun note(content: String) = DiscussionNote(id = "n1", discussionId = "d1", memberId = "m1", content = content)

    private fun params(content: String) = SaveDiscussionNoteUseCase.Params(discussionId = "d1", content = content)

    @BeforeTest
    fun setup() {
        savedNote = null
        everySuspend { discussionNoteRepository.getSavedNote("d1") } calls { savedNote }
    }

    @Test
    fun `the first save creates the note`() = runTest {
        everySuspend { discussionNoteRepository.createNote("d1", "Great chapter") } returns Result.success(note("Great chapter"))

        val result = useCase(params("Great chapter"))

        assertEquals(SaveDiscussionNoteUseCase.Outcome.Saved(note("Great chapter")), result.getOrNull())
    }

    @Test
    fun `a save with a note already saved updates it`() = runTest {
        savedNote = note("Old")
        everySuspend { discussionNoteRepository.updateNote("n1", "New") } returns Result.success(note("New"))

        val result = useCase(params("New"))

        assertEquals(SaveDiscussionNoteUseCase.Outcome.Saved(note("New")), result.getOrNull())
        verifySuspend(VerifyMode.not) { discussionNoteRepository.createNote(any(), any()) }
    }

    @Test
    fun `blank text deletes the saved note`() = runTest {
        savedNote = note("Old")
        everySuspend { discussionNoteRepository.deleteNote("n1") } returns Result.success(Unit)

        val result = useCase(params("   "))

        assertEquals(SaveDiscussionNoteUseCase.Outcome.Saved(null), result.getOrNull())
    }

    @Test
    fun `blank text with no note saved sends nothing`() = runTest {
        val result = useCase(params("  "))

        assertEquals(SaveDiscussionNoteUseCase.Outcome.Unchanged, result.getOrNull())
        verifySuspend(VerifyMode.not) { discussionNoteRepository.createNote(any(), any()) }
    }

    @Test
    fun `text that matches the saved note sends nothing`() = runTest {
        savedNote = note("Same")

        val result = useCase(params("Same"))

        assertEquals(SaveDiscussionNoteUseCase.Outcome.Unchanged, result.getOrNull())
        verifySuspend(VerifyMode.not) { discussionNoteRepository.updateNote(any(), any()) }
    }

    @Test
    fun `a failed write returns the failure`() = runTest {
        everySuspend { discussionNoteRepository.createNote("d1", "Draft") } returns Result.failure(AppError.NoConnection)

        val result = useCase(params("Draft"))

        assertTrue(result.isFailure)
    }

    @Test
    fun `saves run one at a time so a waiting save updates the note the first one created`() = runTest {
        val created = CompletableDeferred<Unit>()
        everySuspend { discussionNoteRepository.createNote("d1", "First") } calls {
            created.await()
            savedNote = note("First")
            Result.success(note("First"))
        }
        everySuspend { discussionNoteRepository.updateNote("n1", "First, then more") } returns
            Result.success(note("First, then more"))

        val first = async { useCase(params("First")) }
        val second = async { useCase(params("First, then more")) }
        created.complete(Unit)
        first.await()
        second.await()

        verifySuspend(VerifyMode.exactly(1)) { discussionNoteRepository.createNote(any(), any()) }
        verifySuspend(VerifyMode.exactly(1)) { discussionNoteRepository.updateNote("n1", "First, then more") }
    }
}
