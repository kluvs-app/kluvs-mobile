package com.ivangarzab.kluvs.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.domain.ParseInviteLinkUseCase
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.text.UiText
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Carries invites across app-level changes, which the Join screen itself doesn't survive:
 * - **Invite links** ([onInviteLinkOpened]): the platform hands over a raw URL, and the Join flow
 *   is presented once the app shows [Destination.Login] or [Destination.Home]. A link can arrive
 *   during the splash or the update screen, so the token is held until then.
 * - **Join after sign-in**: a signed-out user taps Join (the Join screen keeps the invite in
 *   [JoinRepository.setPendingInvite]), signs in on the Join flow's Login, and the switch to
 *   [Destination.Home] closes the flow. The club is then joined here and opened in the Clubs tab.
 *
 * A singleton, same lifecycle tier as [AppCoordinator], since it must outlive the Join screen's
 * own ViewModel.
 */
class PendingJoinCoordinator(
    private val appCoordinator: AppCoordinator,
    private val joinRepository: JoinRepository,
    private val parseInviteLink: ParseInviteLinkUseCase,
    private val navigator: Navigator
) : ViewModel() {

    private val inviteToken = MutableStateFlow<String?>(null)

    private val _autoJoinFailures = MutableSharedFlow<UiText?>(extraBufferCapacity = 1)

    /** The message of an auto-join after sign-in that failed, for the platform to show. */
    val autoJoinFailures: SharedFlow<UiText?> = _autoJoinFailures

    init {
        viewModelScope.launch {
            combine(appCoordinator.currentRoot, inviteToken, ::Pair).collect { (root, token) ->
                if (token != null && (root == Destination.Login || root == Destination.Home)) {
                    inviteToken.value = null
                    Bark.d("Presenting the Join flow for an invite link")
                    navigator.present(Destination.Join(token))
                }
            }
        }
        viewModelScope.launch {
            appCoordinator.currentRoot.collect { root ->
                if (root != Destination.Home) return@collect
                val token = joinRepository.takePendingInvite() ?: return@collect
                Bark.d("Auto-joining club after sign-in")
                joinRepository.joinClub(token)
                    .onSuccess { clubId ->
                        Bark.i("Auto-joined club after sign-in (club ID: $clubId)")
                        navigator.open(Destination.ClubDetails(clubId))
                    }
                    .onFailure { error ->
                        Bark.e("Auto-join after sign-in failed", error)
                        _autoJoinFailures.emit(error.toDisplayMessage())
                    }
            }
        }
    }

    /**
     * Handles an invite deep link opened from outside the app. Returns true when [url] was a
     * recognized invite link, so the caller can fall through to other handlers when it wasn't.
     */
    fun onInviteLinkOpened(url: String): Boolean {
        val token = parseInviteLink(url) ?: return false
        Bark.d("Received invite deep link")
        inviteToken.value = token
        return true
    }
}
