package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.res.pluralStringResource
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsModal
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsDialog
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsSheet
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsState
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsViewModel
import com.ivangarzab.kluvs.clubs.presentation.ClubsSheet
import com.ivangarzab.kluvs.clubs.presentation.ClubsViewModel
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.state.ScreenState
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.ErrorScreen
import com.ivangarzab.kluvs.designsystem.components.loading.PullToRefreshContainer
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenu
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenuItem
import com.ivangarzab.kluvs.ui.components.RoleEyebrow
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import com.ivangarzab.kluvs.ui.components.resolve
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * The Clubs tab's first screen: the member's clubs (mirrors web's `/clubs`). Opening a club goes
 * through [ClubsViewModel], which navigates to [ClubDetailsScreen].
 */
@Composable
fun ClubsScreen(
    modifier: Modifier = Modifier,
    userId: String,
    viewModel: ClubsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val activeModal by viewModel.activeModal.collectAsState()

    val screenState = when {
        state.clubs.isNotEmpty() -> ScreenState.Content
        state.isLoading -> ScreenState.Loading
        state.error != null -> ScreenState.Error(state.error!!)
        else -> ScreenState.Empty
    }

    ScreenEffectHost(viewModel.screenEffects)

    // Runs each time the list comes back on screen, so a club renamed, deleted or left on its
    // detail screen is up to date here
    LaunchedEffect(userId) { viewModel.loadUserClubs(userId) }

    Box(modifier = modifier) {
        ClubsListScreen(
            modifier = Modifier.fillMaxSize(),
            state = state,
            screenState = screenState,
            onRetry = { viewModel.loadUserClubs(userId) },
            onRefresh = { viewModel.loadUserClubs(userId, forceRefresh = true) },
            onClubSelected = viewModel::onClubClicked,
            onAddClub = { viewModel.onOpenModal(ClubsSheet.CreateClub) },
            onJoinWithCode = viewModel::onJoinWithCodeClicked
        )
        ClubsListModalHost(
            modal = activeModal,
            userId = userId,
            viewModel = viewModel,
        )
    }
}

/** One club's detail screen, loaded from [clubId] alone. */
@Composable
fun ClubDetailsScreen(
    clubId: String,
    modifier: Modifier = Modifier,
    viewModel: ClubDetailsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val activeModal by viewModel.activeModal.collectAsState()

    // Runs each time the screen comes back too, so a change made above it (a discussion
    // deleted) shows up
    LaunchedEffect(clubId) { viewModel.load(clubId) }

    ScreenEffectHost(viewModel.screenEffects)

    Box(modifier = modifier) {
        ClubsScreenContent(
            modifier = Modifier.fillMaxSize(),
            state = state,
            onNavigateBack = viewModel::onBackClicked,
            onRetry = viewModel::refresh,
            onRefresh = { viewModel.refresh(forceRefresh = true) },
            onToggleParticipation = viewModel::onToggleParticipation,
            onOpenDiscussion = viewModel::onDiscussionClicked,
            onOpenModal = viewModel::onOpenModal
        )
    }
    ClubDetailsModalHost(
        modal = activeModal,
        state = state,
        viewModel = viewModel
    )
}

@Composable
fun ClubsScreenContent(
    modifier: Modifier = Modifier,
    state: ClubDetailsState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit = onRetry,
    onNavigateBack: () -> Unit = {},
    onToggleParticipation: (memberId: String, isReading: Boolean) -> Unit = { _, _ -> },
    onOpenDiscussion: (discussionId: String) -> Unit = {},
    onOpenModal: (ClubDetailsModal) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        pageCount = { 3 },
        initialPage = 0
    )
    val tabs = listOf(
        stringResource(R.string.general),
        stringResource(R.string.active_session),
        stringResource(R.string.members)
    )

    Column(
        modifier = modifier.background(color = KluvsTheme.colors.background)
    ) {
        // Operation in-progress indicator
        if (state.isOperationInProgress) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        TopAppBar(
            header = stringResource(R.string.club_eyebrow),
            title = state.currentClubDetails?.clubName,
            onNavigateBack = onNavigateBack,
            action = {
                if (state.userRole != null) {
                    val canManageClub = state.userRole == Role.OWNER
                    val isAdminOrAbove = state.userRole == Role.OWNER || state.userRole == Role.ADMIN
                    ActionMenu(
                        items = buildList {
                            if (isAdminOrAbove) {
                                add(
                                    ActionMenuItem(
                                        label = stringResource(R.string.button_share),
                                        onClick = { onOpenModal(ClubDetailsSheet.ShareClub) }
                                    )
                                )
                            }
                            if (canManageClub) {
                                add(ActionMenuItem(label = stringResource(R.string.button_edit), onClick = { onOpenModal(ClubDetailsSheet.EditClub) }))
                                add(
                                    ActionMenuItem(
                                        label = stringResource(R.string.button_delete),
                                        onClick = { onOpenModal(ClubDetailsDialog.DeleteClub) },
                                        isDestructive = true
                                    )
                                )
                            } else {
                                add(
                                    ActionMenuItem(
                                        label = stringResource(R.string.club_leave),
                                        onClick = { onOpenModal(ClubDetailsDialog.LeaveClub) },
                                        isDestructive = true
                                    )
                                )
                            }
                        },
                        contentDescription = stringResource(R.string.club_options)
                    )
                }
            },
        )

        // A failed load takes over the club's content area instead of empty-looking tabs.
        val clubError = state.error
        if (state.isLoading && state.currentClubDetails == null) {
            ClubDetailsSkeleton(modifier = Modifier.fillMaxSize())
        } else if (state.currentClubDetails == null && clubError != null) {
            ErrorScreen(
                message = clubError.message.resolve(),
                isNoConnection = clubError.isNoConnection,
                onRetry = onRetry
            )
        } else {
            state.currentClubDetails?.let { clubDetails ->
                ClubMetaRow(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    userRole = state.userRole,
                    foundedYear = clubDetails.foundedYear,
                    memberCount = clubDetails.memberCount
                )
                Spacer(Modifier.height(16.dp))
            }

            TabRow(
                selectedTabIndex = pagerState.currentPage,
                modifier = Modifier.fillMaxWidth(),
                containerColor = KluvsTheme.colors.background,
                contentColor = KluvsTheme.colors.contentMuted,
                indicator = { tabPositions ->
                    if (pagerState.currentPage < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                            height = 2.dp, // component.tab-strip.indicator-height
                            color = KluvsTheme.colors.accent
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    val selected = pagerState.currentPage == index
                    Tab(
                        selected = selected,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        text = {
                            Text(
                                text = title,
                                style = KluvsTheme.typography.label,
                                color = if (selected) {
                                    KluvsTheme.colors.accent
                                } else {
                                    KluvsTheme.colors.contentMuted
                                }
                            )
                        }
                    )
                }
            }

            val tabModifier = Modifier
                .background(color = KluvsTheme.colors.background)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 16.dp)

            // ActiveSessionTab's discussion list handles its own bottom inset via
            // LazyColumn contentPadding, so its bottom edge scrolls with content
            // instead of pinning a fixed gap above the nav bar regardless of scroll position.
            val discussionsTabModifier = Modifier
                .background(color = KluvsTheme.colors.background)
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)

            PullToRefreshContainer(
                isLoading = state.isLoading,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                // Swipeable tab content
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (page) {
                        0 -> OverviewTab(
                            modifier = tabModifier,
                            clubDetails = state.currentClubDetails,
                            sessionDetails = state.activeSession,
                            ownProgress = state.ownProgress,
                            userRole = state.userRole,
                            members = state.members,
                            currentMemberId = state.currentMemberId,
                            onEditSession = { onOpenModal(ClubDetailsSheet.EditSession) },
                            onEndSession = { onOpenModal(ClubDetailsDialog.EndSession) },
                            onUpdateProgress = { onOpenModal(ClubDetailsSheet.UpdateProgress) },
                            onCreateSession = { onOpenModal(ClubDetailsSheet.CreateSession) },
                            onToggleParticipation = { isReading ->
                                val currentMemberId = state.currentMemberId ?: return@OverviewTab
                                onToggleParticipation(currentMemberId, isReading)
                            },
                            onOpenDiscussion = onOpenDiscussion
                        )
                        1 -> ActiveSessionTab(
                            modifier = discussionsTabModifier,
                            sessionDetails = state.activeSession,
                            userRole = state.userRole,
                            onCreateSession = { onOpenModal(ClubDetailsSheet.CreateSession) },
                            onCreateDiscussion = { onOpenModal(ClubDetailsSheet.CreateDiscussion) },
                            onEditDiscussion = { id -> onOpenModal(ClubDetailsSheet.EditDiscussion(id)) },
                            onDeleteDiscussion = { id -> onOpenModal(ClubDetailsDialog.DeleteDiscussion(id)) },
                            onOpenDiscussion = onOpenDiscussion
                        )
                        2 -> MembersTab(
                            modifier = tabModifier,
                            members = state.members,
                            participants = state.activeSession?.participants ?: emptyList(),
                            currentMemberId = state.currentMemberId,
                            userRole = state.userRole,
                            onChangeRole = { memberId -> onOpenModal(ClubDetailsSheet.ChangeRole(memberId)) },
                            onRemoveMember = { memberId -> onOpenModal(ClubDetailsDialog.RemoveMember(memberId)) },
                            onTransferOwnership = { memberId -> onOpenModal(ClubDetailsDialog.TransferOwnership(memberId)) },
                            onInviteMember = { onOpenModal(ClubDetailsSheet.ShareClub) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubMetaRow(
    userRole: Role?,
    foundedYear: Int?,
    memberCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        userRole?.let { role ->
            RoleEyebrow(role = role)
            MetaDot()
        }
        if (foundedYear != null) {
            Text(
                text = stringResource(R.string.founded_x, foundedYear.toString()).uppercase(),
                style = KluvsTheme.typography.eyebrow,
                color = KluvsTheme.colors.contentMuted
            )
            MetaDot()
        }
        Text(
            text = pluralStringResource(R.plurals.members_x, memberCount, memberCount).uppercase(),
            style = KluvsTheme.typography.eyebrow,
            color = KluvsTheme.colors.contentMuted
        )
    }
}

@Composable
private fun MetaDot() {
    Box(
        modifier = Modifier
            .size(3.dp)
            .background(color = KluvsTheme.colors.contentMuted, shape = CircleShape)
    )
}

@PreviewLightDark
@Composable
fun Preview_ClubsScreen() = KluvsTheme {
    ClubsScreenContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = ClubDetailsState(
            isLoading = false
        ),
        onRetry = { }
    )
}
