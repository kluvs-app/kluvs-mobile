package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.clubs.domain.CreateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.GetMemberClubsUseCase
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The purpose of this ViewModel is to serve the Clubs list screen: the signed-in member's clubs,
 * creating a club, and joining one with a code (the join itself runs in `JoinViewModel`).
 */
class ClubsViewModel(
    private val getMemberClubsUseCase: GetMemberClubsUseCase,
    private val createClubUseCase: CreateClubUseCase
) : BaseViewModel<ClubsState, ClubsModal>(ClubsState()) {

    private var currentUserId: String? = null
    private var loadClubsJob: Job? = null

    /**
     * Loads the member's clubs. Runs every time the list comes back on screen, so a club renamed,
     * deleted or left on its detail screen is up to date here. The loader only shows when there's
     * no list on screen yet or for a pull to refresh; otherwise the reload runs behind what's shown.
     */
    fun loadUserClubs(userId: String, forceRefresh: Boolean = false) {
        currentUserId = userId

        // Cancel the previous load so a slow, stale completion can't overwrite a newer list
        loadClubsJob?.cancel()
        loadClubsJob = viewModelScope.launch {
            val hasList = currentState.clubs.isNotEmpty()
            if (!hasList || forceRefresh) updateState { it.copy(isLoading = true, error = null) }

            getMemberClubsUseCase(userId, forceRefresh)
                .onSuccess { clubs ->
                    Bark.i("Loaded ${clubs.size} club(s) for user (ID: $userId)")
                    updateState { it.copy(isLoading = false, error = null, clubs = clubs) }
                }
                .onFailure { error ->
                    Bark.e("Failed to load member clubs for user (ID: $userId). Please retry.", error)
                    updateState {
                        it.copy(
                            isLoading = false,
                            // Don't replace a list that's already on screen with an error page
                            error = if (hasList) it.error else error.toDisplayError()
                        )
                    }
                    if (hasList && forceRefresh) send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** Reloads the list for the member it was last loaded for. */
    fun refresh(forceRefresh: Boolean = false) {
        currentUserId?.let { loadUserClubs(it, forceRefresh) }
    }

    /**
     * Creates a new club. Sets [ClubsState.createdClubId] so the UI can navigate into it — the
     * caller must consume it via [onConsumeCreatedClubId] once handled.
     */
    fun onCreateClub(userId: String, name: String) {
        // The sheet stays open while saving, so ignore a second tap on Create
        if (currentState.isOperationInProgress) return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            createClubUseCase(CreateClubUseCase.Params(userId, name))
                .onSuccess { newClub ->
                    updateState {
                        it.copy(
                            isOperationInProgress = false,
                            clubs = it.clubs + newClub,
                            createdClubId = newClub.id
                        )
                    }
                    send(ScreenEffect.ShowSnackbar.success("Club created"))
                    closeModal(ifShowing = ClubsSheet.CreateClub)
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Create club. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    fun onConsumeCreatedClubId() {
        updateState { it.copy(createdClubId = null) }
    }

    /** The club detail screen deleted its club and closed, landing back here. */
    fun onClubDeleted() = reloadThenConfirm("Club deleted")

    /** The signed-in member left a club on its detail screen, which closed, landing back here. */
    fun onClubLeft() = reloadThenConfirm("Left club")

    /** Reloads the list, then confirms once it shows the club gone. */
    private fun reloadThenConfirm(message: String) {
        viewModelScope.launch {
            refresh()
            // The list reappearing starts its own reload, which replaces this one: wait for the latest
            while (true) {
                val job = loadClubsJob ?: break
                job.join()
                if (job === loadClubsJob) break
            }
            send(ScreenEffect.ShowSnackbar.success(message))
        }
    }
}
