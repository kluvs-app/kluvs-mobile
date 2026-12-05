package com.ivangarzab.kluvs.clubs.di

import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.ClearReadyUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteClubUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.FinishSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetActiveSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.clubs.domain.GetBoardPageUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubDetailsUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCurrentMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetMemberClubsUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.LeaveClubUseCase
import com.ivangarzab.kluvs.clubs.domain.RemoveMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.RotateInviteLinkUseCase
import com.ivangarzab.kluvs.clubs.domain.SaveDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.SetReadyUseCase
import com.ivangarzab.kluvs.clubs.domain.ToggleSessionParticipationUseCase
import com.ivangarzab.kluvs.clubs.domain.TransferOwnershipUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateJoinPolicyUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateMemberRoleUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateSessionUseCase
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsViewModel
import com.ivangarzab.kluvs.clubs.presentation.ClubsViewModel
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val clubsFeatureModule = module {
    // Use Cases — read
    factoryOf(::GetActiveSessionUseCase)
    factoryOf(::GetClubDetailsUseCase)
    factoryOf(::GetClubMembersUseCase)
    factoryOf(::GetCurrentMemberUseCase)
    factoryOf(::GetMemberClubsUseCase)
    factoryOf(::GetDiscussionDetailUseCase)
    factoryOf(::GetCachedDiscussionDetailUseCase)
    factoryOf(::GetSignedInUserIdUseCase)
    factoryOf(::GetBoardPageUseCase)
    factoryOf(::GetAvatarUrlUseCase)

    // Use Cases — write (self-serve)
    factoryOf(::SetAttendanceUseCase)
    factoryOf(::ClearAttendanceUseCase)
    factoryOf(::SaveDiscussionNoteUseCase)
    factoryOf(::SetReadyUseCase)
    factoryOf(::ClearReadyUseCase)
    factoryOf(::CreateBoardPostUseCase)
    factoryOf(::UpdateBoardPostUseCase)
    // Authors and owners/admins (BoardPostRules); the backend enforces it
    factoryOf(::DeleteBoardPostUseCase)
    factoryOf(::LeaveClubUseCase)

    // Use Cases — write (admin operations)
    factoryOf(::CreateClubUseCase)
    factoryOf(::UpdateClubUseCase)
    factoryOf(::UpdateJoinPolicyUseCase)
    factoryOf(::RotateInviteLinkUseCase)
    factoryOf(::DeleteClubUseCase)
    factoryOf(::CreateSessionUseCase)
    factoryOf(::UpdateSessionUseCase)
    factoryOf(::DeleteSessionUseCase)
    factoryOf(::CreateDiscussionUseCase)
    factoryOf(::UpdateDiscussionUseCase)
    factoryOf(::DeleteDiscussionUseCase)
    factoryOf(::UpdateMemberRoleUseCase)
    factoryOf(::RemoveMemberUseCase)
    factoryOf(::TransferOwnershipUseCase)
    factoryOf(::FinishSessionUseCase)
    factoryOf(::ToggleSessionParticipationUseCase)

    // ViewModels
    factoryOf(::ClubsViewModel)
    // ClubDetailsViewModel exceeds factoryOf's 22-type-param ceiling, so it's
    // wired explicitly instead — Koin resolves each `get()` by type as usual.
    factory {
        ClubDetailsViewModel(
            getClubDetails = get(),
            getActiveSession = get(),
            getClubMembers = get(),
            getCurrentMember = get(),
            getSignedInUserId = get(),
            searchBooksUseCase = get(),
            registerBookUseCase = get(),
            updateClubUseCase = get(),
            updateJoinPolicyUseCase = get(),
            rotateInviteLinkUseCase = get(),
            deleteClubUseCase = get(),
            createSessionUseCase = get(),
            updateSessionUseCase = get(),
            deleteSessionUseCase = get(),
            createDiscussionUseCase = get(),
            updateDiscussionUseCase = get(),
            deleteDiscussionUseCase = get(),
            updateMemberRoleUseCase = get(),
            removeMemberUseCase = get(),
            leaveClubUseCase = get(),
            transferOwnershipUseCase = get(),
            getSessionProgressUseCase = get(),
            saveProgressUseCase = get(),
            finishSessionUseCase = get(),
            toggleSessionParticipationUseCase = get()
        )
    }
    // appScope is the app-wide CoroutineScope (shared/di/KoinHelper.kt), so My Notes' close-time
    // save outlives the ViewModel.
    factoryOf(::DiscussionDetailsViewModel)
}
