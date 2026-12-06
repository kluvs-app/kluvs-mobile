package com.ivangarzab.kluvs.join.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.join.domain.JoinAfterSignInUseCase
import com.ivangarzab.kluvs.join.domain.JoinClubUseCase
import com.ivangarzab.kluvs.join.domain.ObserveIsAuthenticatedUseCase
import com.ivangarzab.kluvs.join.domain.ParseInviteCodeUseCase
import com.ivangarzab.kluvs.join.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.InvitePreview
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * The purpose of this ViewModel is to serve the Join screen: reading an invite code or link,
 * previewing the club behind it, and joining it. See [JoinState] for what the screen renders.
 *
 * The Join screen is the first screen of the Join flow, presented over the app from an invite
 * link (call [onStart] with its token: phase 1 is skipped) or from "Join with a code" on the
 * Clubs list (call [onStart] with null). There's no Preview button: once the field holds a valid
 * code or link, the preview loads by itself after a short pause in typing.
 *
 * When [onJoinClicked] is called while signed out, this ViewModel does NOT attempt to join: it
 * keeps the invite for after sign-in and pushes Login on the Join flow's stack, so back returns
 * to the preview. Signing in switches the app to the signed-in flow, which closes this one; the
 * join then finishes in the app-level `PendingJoinCoordinator` (in `:shared`).
 */
class JoinViewModel(
    private val previewInvite: PreviewInviteUseCase,
    private val parseInviteCode: ParseInviteCodeUseCase,
    private val joinClub: JoinClubUseCase,
    private val joinAfterSignIn: JoinAfterSignInUseCase,
    private val observeIsAuthenticated: ObserveIsAuthenticatedUseCase,
    private val formatDateTime: FormatDateTimeUseCase
) : BaseViewModel<JoinState, Nothing>(JoinState()) {

    /** The running code check or preview request; replaced (cancelled) by a newer one. */
    private var previewJob: Job? = null

    private var started = false

    init {
        val isAuthenticatedFlow = observeIsAuthenticated()
        updateState { it.copy(isAuthenticated = isAuthenticatedFlow.value) }
        viewModelScope.launch {
            isAuthenticatedFlow.collect { isAuthenticated ->
                updateState { it.copy(isAuthenticated = isAuthenticated) }
            }
        }
    }

    /**
     * The screen opened, with the invite link's token or null for code entry. Only the first
     * call counts, so calling it again after a configuration change does nothing.
     */
    fun onStart(initialToken: String?) {
        if (started) return
        started = true
        val token = initialToken?.trim()?.takeIf { it.isNotEmpty() } ?: return
        updateState {
            it.copy(phase = JoinPhase.INVITATION, openedFromLink = true, token = token)
        }
        loadPreview(token)
    }

    /**
     * The code field changed. After a short pause, a valid code or link loads its preview; any
     * other non-blank text shows the inline error, without a request.
     */
    fun onCodeChanged(text: String) {
        previewJob?.cancel()
        updateState {
            it.copy(codeInput = text, codeError = null, token = null, invitation = InvitationStatus.Idle)
        }
        if (text.isBlank()) return

        previewJob = viewModelScope.launch {
            delay(CODE_DEBOUNCE_MILLIS)
            val token = parseInviteCode(text)
            if (token == null) {
                updateState { it.copy(codeError = NOT_A_CODE) }
                return@launch
            }
            updateState { it.copy(token = token) }
            fetchPreview(token)
        }
    }

    /** Retry after the preview couldn't load: the same token again. */
    fun onRetry() {
        if (currentState.invitation != InvitationStatus.CouldNotLoad) return
        val token = currentState.token ?: return
        loadPreview(token)
    }

    /** "Change" on the code line: back to phase 1 with the code in the field. */
    fun onChangeCode() {
        if (currentState.isJoining) return
        previewJob?.cancel()
        updateState {
            it.copy(
                phase = JoinPhase.CODE_ENTRY,
                codeInput = it.token ?: it.codeInput,
                codeError = null,
                token = null,
                invitation = InvitationStatus.Idle
            )
        }
    }

    /** "Try another code" on the invalid-invite state: back to phase 1 with the field cleared. */
    fun onTryAnotherCode() {
        previewJob?.cancel()
        updateState { JoinState(isAuthenticated = it.isAuthenticated) }
    }

    fun onJoinClicked() {
        if (!currentState.canJoin) return
        val token = currentState.token ?: return
        val preview = (currentState.invitation as? InvitationStatus.Loaded)?.preview ?: return

        if (!currentState.isAuthenticated) {
            Bark.d("Join requested while signed out. Deferring to the sign-in flow.")
            joinAfterSignIn(token)
            navigate(Destination.Login)
            return
        }

        viewModelScope.launch {
            updateState { it.copy(isJoining = true) }
            joinClub(token)
                .onSuccess { clubId ->
                    Bark.i("Joined club (ID: $clubId)")
                    updateState { it.copy(isJoining = false) }
                    send(ScreenEffect.ShowSnackbar.success("Welcome to ${preview.name}"))
                    // Close the Join flow and open the club in the Clubs tab
                    open(Destination.ClubDetails(clubId))
                }
                .onFailure { error ->
                    Bark.e("Failed to join club (ID: ${preview.id})", error)
                    updateState { it.copy(isJoining = false) }
                    val message = if (error.toAppError() is AppError.Conflict) {
                        "You're already in ${preview.name}."
                    } else {
                        error.toDisplayMessage()
                    }
                    send(ScreenEffect.ShowSnackbar.error(message))
                }
        }
    }

    private fun loadPreview(token: String) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch { fetchPreview(token) }
    }

    private suspend fun fetchPreview(token: String) {
        updateState { it.copy(invitation = InvitationStatus.Loading) }
        val result = previewInvite(token)
        // A newer code or a Change made this request stale
        currentCoroutineContext().ensureActive()
        result
            .onSuccess { preview ->
                Bark.i("Loaded invite preview (club ID: ${preview.id})")
                updateState {
                    it.copy(phase = JoinPhase.INVITATION, invitation = preview.toLoaded())
                }
            }
            .onFailure { error ->
                if (error.toAppError() is AppError.NotFound) {
                    Bark.w("Invite doesn't work: invalid, expired or used up", error)
                    updateState { it.copy(invitation = InvitationStatus.Invalid) }
                } else {
                    Bark.e("Failed to load invite preview", error)
                    updateState {
                        it.copy(phase = JoinPhase.INVITATION, invitation = InvitationStatus.CouldNotLoad)
                    }
                }
            }
    }

    private fun InvitePreview.toLoaded() = InvitationStatus.Loaded(
        preview = this,
        // The discussion line sits in the Now reading card, so it needs a current book
        nextDiscussion = nextDiscussionAt?.takeIf { currentBook != null }?.let { nextDiscussionText(it) }
    )

    /**
     * The card's next-discussion line for a discussion at [at] (wall-clock, as discussion dates
     * are everywhere in the app). Days are counted by calendar date from today.
     */
    @OptIn(ExperimentalTime::class)
    private fun nextDiscussionText(at: LocalDateTime): NextDiscussionText {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val days = today.daysUntil(at.date)
        val time = formatDateTime(at, DateTimeFormat.TIME_ONLY)
        return when {
            days <= 0 -> NextDiscussionText("Today at $time", NEXT_DISCUSSION)
            days == 1 -> NextDiscussionText("Tomorrow at $time", NEXT_DISCUSSION)
            else -> NextDiscussionText(formatDateTime(at, DateTimeFormat.FULL), "$NEXT_DISCUSSION · in $days days")
        }
    }

    companion object {
        /** The pause in typing before the field's text is checked and previewed. */
        const val CODE_DEBOUNCE_MILLIS = 300L

        /** The code field's inline error. */
        const val NOT_A_CODE = "That doesn't look like an invite code."

        private const val NEXT_DISCUSSION = "Next discussion"
    }
}
