package com.ivangarzab.kluvs.join.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.join.domain.JoinAfterSignInUseCase
import com.ivangarzab.kluvs.join.domain.JoinClubUseCase
import com.ivangarzab.kluvs.join.domain.ObserveIsAuthenticatedUseCase
import com.ivangarzab.kluvs.join.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlinx.coroutines.launch

/**
 * The purpose of this ViewModel is to serve the join-by-invite-token screen:
 * previewing the club behind a token and joining it.
 *
 * The Join screen is the first screen of the Join flow, presented over the app from an invite
 * link (code pre-filled) or from "Join with a code" on the Clubs list (empty). When
 * [onJoinClicked] is called while signed out, this ViewModel does NOT attempt to join: it keeps
 * the invite for after sign-in and pushes Login on the Join flow's stack, so back returns to the
 * preview. Signing in switches the app to the signed-in flow, which closes this one; the join
 * then finishes in the app-level `PendingJoinCoordinator` (in `:shared`).
 */
class JoinViewModel(
    private val previewInvite: PreviewInviteUseCase,
    private val joinClub: JoinClubUseCase,
    private val joinAfterSignIn: JoinAfterSignInUseCase,
    private val observeIsAuthenticated: ObserveIsAuthenticatedUseCase
) : BaseViewModel<JoinState, Nothing>(JoinState()) {

    init {
        val isAuthenticatedFlow = observeIsAuthenticated()
        updateState { it.copy(isAuthenticated = isAuthenticatedFlow.value) }
        viewModelScope.launch {
            isAuthenticatedFlow.collect { isAuthenticated ->
                updateState { it.copy(isAuthenticated = isAuthenticated) }
            }
        }
    }

    fun onTokenChanged(token: String) {
        updateState { it.copy(tokenInput = token, preview = null, previewError = null) }
    }

    fun previewInvite() {
        if (!currentState.canPreview) return
        val token = currentState.tokenInput

        viewModelScope.launch {
            updateState { it.copy(isLoadingPreview = true, previewError = null) }
            previewInvite(token)
                .onSuccess { preview ->
                    Bark.i("Loaded invite preview (club ID: ${preview.id})")
                    updateState { it.copy(isLoadingPreview = false, preview = preview) }
                }
                .onFailure { error ->
                    Bark.e("Failed to load invite preview", error)
                    updateState {
                        it.copy(
                            isLoadingPreview = false,
                            preview = null,
                            previewError = "This invite link is invalid or has expired."
                        )
                    }
                }
        }
    }

    fun onJoinClicked() {
        if (!currentState.canJoin) return
        val token = currentState.tokenInput

        if (!currentState.isAuthenticated) {
            Bark.d("Join requested while signed out — deferring to sign-in flow")
            joinAfterSignIn(token)
            navigate(Destination.Login)
            return
        }

        viewModelScope.launch {
            updateState { it.copy(isJoining = true, joinError = null) }
            joinClub(token)
                .onSuccess { clubId ->
                    Bark.i("Joined club (ID: $clubId)")
                    updateState { it.copy(isJoining = false) }
                    // Close the Join flow and open the club in the Clubs tab
                    open(Destination.ClubDetails(clubId))
                }
                .onFailure { error ->
                    Bark.e("Failed to join club", error)
                    updateState {
                        it.copy(isJoining = false, joinError = error.toDisplayMessage())
                    }
                }
        }
    }

    fun onConsumeJoinError() {
        updateState { it.copy(joinError = null) }
    }
}
