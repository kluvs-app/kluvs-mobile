package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.model.DiscussionNote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** `component.input-field.autosave-delay`: the pause in typing before My Notes saves itself. */
internal const val AUTOSAVE_DELAY_MS = 1_000L

/** How long a failed My Notes save waits before it tries again. */
internal const val AUTOSAVE_RETRY_DELAY_MS = 5_000L

/** Where the My Notes autosave stands. Nothing shows before the first edit ([Idle]). */
sealed class NoteSaveStatus {
    data object Idle : NoteSaveStatus()
    data object Saving : NoteSaveStatus()
    /** Saved at [atEpochMillis]; the UI ages it. */
    data class Saved(val atEpochMillis: Long) : NoteSaveStatus()
    /** The last save failed; it retries on its own and the text stays in the field. */
    data object Failed : NoteSaveStatus()
}

/**
 * Saves the member's private note on one discussion as they type (design-system/docs/inputs.md
 * § Autosave status): after a pause in typing, right away on [saveNow], and once more on [flush]
 * when the screen closes.
 *
 * Saves run one at a time: the first creates the note and later ones update it. Text that's empty
 * after trimming deletes an existing note (the API rejects empty content) and never creates one.
 * A failed save retries on its own while the screen is open; the close-time save doesn't retry.
 *
 * @param appScope outlives the screen, so the save [flush] starts still finishes after it's gone.
 *        The typing and retry timers run in it too; [flush] and [stop] cancel them.
 */
@OptIn(ExperimentalTime::class)
class DiscussionNoteAutosaver(
    private val createDiscussionNoteUseCase: CreateDiscussionNoteUseCase,
    private val updateDiscussionNoteUseCase: UpdateDiscussionNoteUseCase,
    private val deleteDiscussionNoteUseCase: DeleteDiscussionNoteUseCase,
    private val appScope: CoroutineScope,
) {
    private val _status = MutableStateFlow<NoteSaveStatus>(NoteSaveStatus.Idle)
    val status: StateFlow<NoteSaveStatus> = _status.asStateFlow()

    // [saved] is the server's copy, guarded by [mutex] so saves run one at a time.
    private val mutex = Mutex()
    private var discussionId: String? = null
    private var saved: DiscussionNote? = null
    private var text = ""
    private var isStopped = false
    private var isClosed = false
    private var debounceJob: Job? = null
    private var retryJob: Job? = null

    /** Ties the saver to the discussion whose note it saves. */
    fun start(discussionId: String) {
        this.discussionId = discussionId
    }

    /**
     * Takes the server's copy of the note after a (re)load. Returns true when the member has typed
     * something not saved yet: that text is kept, and the caller keeps showing it.
     */
    suspend fun sync(note: DiscussionNote?): Boolean = mutex.withLock {
        val keepsTypedText = isUnsaved(text, saved)
        saved = note
        if (!keepsTypedText) text = note?.content.orEmpty()
        keepsTypedText
    }

    /** The member typed: it saves after a pause in typing. */
    fun onTextChange(newText: String) {
        text = newText
        retryJob?.cancel()
        debounceJob?.cancel()
        debounceJob = appScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            save()
        }
    }

    /** Save now instead of waiting for the pause, e.g. when the field loses focus. */
    fun saveNow() {
        debounceJob?.cancel()
        launchSave()
    }

    /** The screen is closing: stop the timers and save whatever is unsaved. */
    fun flush() {
        isClosed = true
        debounceJob?.cancel()
        retryJob?.cancel()
        launchSave()
    }

    /** The discussion is gone (deleted or not found): never save again. */
    fun stop() {
        isStopped = true
        debounceJob?.cancel()
        retryJob?.cancel()
    }

    private fun launchSave() {
        if (discussionId == null || isStopped) return
        appScope.launch { save() }
    }

    private suspend fun save() = mutex.withLock {
        val id = discussionId ?: return@withLock
        if (isStopped) return@withLock
        // Read inside the lock: a save that waited its turn sends the latest text.
        val text = text
        val existing = saved
        if (!isUnsaved(text, existing)) {
            if (_status.value == NoteSaveStatus.Failed) _status.value = NoteSaveStatus.Idle
            return@withLock
        }

        _status.value = NoteSaveStatus.Saving
        val result: Result<DiscussionNote?> = when {
            text.isBlank() && existing != null ->
                deleteDiscussionNoteUseCase(DeleteDiscussionNoteUseCase.Params(existing.id)).map { null }
            existing == null ->
                createDiscussionNoteUseCase(CreateDiscussionNoteUseCase.Params(id, text))
            else ->
                updateDiscussionNoteUseCase(UpdateDiscussionNoteUseCase.Params(existing.id, text))
        }
        result
            .onSuccess { note ->
                saved = note
                _status.value = NoteSaveStatus.Saved(Clock.System.now().toEpochMilliseconds())
            }
            .onFailure { error ->
                Bark.e("Failed to save discussion note (Discussion ID: $id). Retrying.", error)
                _status.value = NoteSaveStatus.Failed
                scheduleRetry()
            }
    }

    private fun scheduleRetry() {
        if (isClosed || isStopped) return
        retryJob?.cancel()
        retryJob = appScope.launch {
            delay(AUTOSAVE_RETRY_DELAY_MS)
            save()
        }
    }

    /** Whether [text] differs from what's saved. Blank text with no note saved is nothing to save. */
    private fun isUnsaved(text: String, saved: DiscussionNote?): Boolean =
        if (text.isBlank()) saved != null else text != saved?.content
}
