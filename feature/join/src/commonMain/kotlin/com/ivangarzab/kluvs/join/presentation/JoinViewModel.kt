package com.ivangarzab.kluvs.join.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.domain.JoinClubUseCase
import com.ivangarzab.kluvs.data.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.join.domain.JoinAfterSignInUseCase
import com.ivangarzab.kluvs.join.domain.ObserveIsAuthenticatedUseCase
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.presentation.join.JoinFormState
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlinx.coroutines.launch

/**
 * The purpose of this ViewModel is to serve the join-by-invite-token screen:
 * previewing the club behind a token and joining it. The form itself ([JoinFormState]) is shared
 * with the Join sheet on the Clubs list.
 *
 * The Join screen is the first screen of the Join flow, presented over the app. When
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

    fun onTokenChanged(token: String) = updateForm { it.withTokenInput(token) }

    fun previewInvite() {
        val form = currentState.form
        if (!form.canPreview) return

        viewModelScope.launch {
            updateForm { it.previewStarted() }
            val result = previewInvite(form.tokenInput)
            updateForm { it.previewFinished(result) }
        }
    }

    fun onJoinClicked() {
        val form = currentState.form
        if (!form.canJoin) return

        if (!currentState.isAuthenticated) {
            Bark.d("Join requested while signed out — deferring to sign-in flow")
            joinAfterSignIn(form.tokenInput)
            navigate(Destination.Login)
            return
        }

        viewModelScope.launch {
            updateForm { it.joinStarted() }
            joinClub(form.tokenInput)
                .onSuccess { clubId ->
                    updateForm { it.joinFinished() }
                    // Close the Join flow and open the club in the Clubs tab
                    open(Destination.ClubDetails(clubId))
                }
                .onFailure { error -> updateForm { it.joinFailed(error) } }
        }
    }

    private fun updateForm(transform: (JoinFormState) -> JoinFormState) {
        updateState { it.copy(form = transform(it.form)) }
    }
}
