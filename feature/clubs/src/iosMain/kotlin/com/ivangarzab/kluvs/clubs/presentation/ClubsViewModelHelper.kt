package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModelHelper

/**
 * The purpose of this class is to wrap the [ClubsViewModel] for easier
 * use and access on the iOS side.
 */
@Suppress("unused")
class ClubsViewModelHelper : BaseViewModelHelper<ClubsState, ClubsModal>() {

    override val viewModel: ClubsViewModel by viewModel()

    fun loadUserClubs(userId: String, forceRefresh: Boolean = false) = viewModel.loadUserClubs(userId, forceRefresh)
    fun refresh(forceRefresh: Boolean = false) = viewModel.refresh(forceRefresh)
    fun onCreateClub(userId: String, name: String) = viewModel.onCreateClub(userId, name)
    fun onClubClicked(clubId: String) = viewModel.onClubClicked(clubId)

    // Join sheet
    fun onJoinTokenChanged(token: String) = viewModel.onJoinTokenChanged(token)
    fun onPreviewInvite() = viewModel.onPreviewInvite()
    fun onJoinClicked() = viewModel.onJoinClicked()
}
