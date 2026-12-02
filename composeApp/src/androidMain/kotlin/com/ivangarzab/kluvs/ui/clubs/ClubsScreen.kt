package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsModal
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbar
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsDialog
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsSheet
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsState
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsViewModel
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.state.ScreenState
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.ErrorScreen
import com.ivangarzab.kluvs.designsystem.components.loading.PullToRefreshContainer
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenu
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenuItem
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.RoleEyebrow
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * Entry point for the Clubs tab: owns the list → detail navigation (mirrors web's
 * `/clubs` → `/clubs/:id`) and the single [ClubDetailsViewModel] shared across both.
 */
@Composable
fun ClubsScreen(
    modifier: Modifier = Modifier,
    userId: String,
    initialClubId: String? = null,
    onNavigateToDiscussion: (discussionId: String) -> Unit = {},
    /** A discussion was just deleted on the Discussion screen and it popped back here. */
    discussionDeleted: Boolean = false,
    onDiscussionDeletedHandled: () -> Unit = {},
    viewModel: ClubDetailsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val activeModal by viewModel.activeModal.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    val screenState = when {
        state.availableClubs.isNotEmpty() -> ScreenState.Content
        state.isLoading -> ScreenState.Loading
        state.error != null -> ScreenState.Error(state.error!!)
        else -> ScreenState.Empty
    }

    LaunchedEffect(userId) {
        viewModel.loadUserClubs(userId)
    }

    ScreenEffectHost(viewModel.screenEffects, snackbarHostState)

    // After the screen-effect listener, so the confirmation snackbar has someone to show it
    LaunchedEffect(discussionDeleted) {
        if (discussionDeleted) {
            onDiscussionDeletedHandled()
            viewModel.onDiscussionDeleted()
        }
    }

    // Navigate into a just-created club, then consume the signal
    LaunchedEffect(state.createdClubId) {
        state.createdClubId?.let { clubId ->
            viewModel.selectClub(clubId)
            navController.navigate("detail/$clubId")
            viewModel.onConsumeCreatedClubId()
        }
    }

    // Navigate back out of a just-deleted club's detail screen, then consume the signal
    LaunchedEffect(state.deletedClubId) {
        state.deletedClubId?.let {
            navController.popBackStack()
            viewModel.onConsumeDeletedClubId()
        }
    }

    // Navigate back out of a club the signed-in member just left, then consume the signal
    LaunchedEffect(state.leftClubId) {
        state.leftClubId?.let {
            navController.popBackStack()
            viewModel.onConsumeLeftClubId()
        }
    }

    // Navigate into a club opened from outside this tab (e.g. auto-join after sign-in)
    LaunchedEffect(initialClubId) {
        initialClubId?.let { clubId ->
            viewModel.selectClub(clubId)
            navController.navigate("detail/$clubId")
        }
    }

    Box(modifier = modifier) {
        NavHost(
            navController = navController,
            startDestination = "list"
        ) {
            composable("list") {
                ClubsListScreen(
                    modifier = Modifier.fillMaxSize(),
                    state = state,
                    screenState = screenState,
                    onRetry = viewModel::refresh,
                    onRefresh = { viewModel.loadUserClubs(userId, forceRefresh = true) },
                    onClubSelected = { clubId ->
                        viewModel.selectClub(clubId)
                        navController.navigate("detail/$clubId")
                    },
                    onAddClub = { viewModel.onOpenModal(ClubDetailsSheet.CreateClub) },
                    onJoinWithCode = { viewModel.onOpenModal(ClubDetailsSheet.JoinClub) }
                )
            }
            composable("detail/{clubId}") {
                ClubsScreenContent(
                    modifier = Modifier.fillMaxSize(),
                    state = state,
                    screenState = screenState,
                    userId = userId,
                    onNavigateBack = { navController.popBackStack() },
                    onRetry = viewModel::refresh,
                    onRefresh = { viewModel.refresh(forceRefresh = true) },
                    onToggleParticipation = viewModel::onToggleParticipation,
                    onOpenDiscussion = onNavigateToDiscussion,
                    onOpenModal = viewModel::onOpenModal
                )
            }
        }
        ClubsModalHost(
            modal = activeModal,
            state = state,
            userId = userId,
            viewModel = viewModel,
            onJoined = { clubId ->
                viewModel.selectClub(clubId)
                navController.navigate("detail/$clubId")
            }
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
            snackbar = { KluvsSnackbar(it) }
        )
    }
}

@Composable
fun ClubsScreenContent(
    modifier: Modifier = Modifier,
    state: ClubDetailsState,
    screenState: ScreenState,
    userId: String = "",
    onRetry: () -> Unit,
    onRefresh: () -> Unit = onRetry,
    onNavigateBack: () -> Unit = {},
    onToggleParticipation: (memberId: String, isReading: Boolean) -> Unit = { _, _ -> },
    onOpenDiscussion: (discussionId: String) -> Unit = {},
    onOpenModal: (ClubDetailsModal) -> Unit = {},
) {
    val currentUserId = userId

    AnimatedContent(
        targetState = screenState,
        transitionSpec = {
            fadeIn() togetherWith fadeOut()
        },
        label = "ClubsScreenTransition"
    ) { targetState ->
        when (targetState) {
            is ScreenState.Loading -> LoadingScreen()
            is ScreenState.Error -> ErrorScreen(
                message = targetState.error.message,
                isNoConnection = targetState.error.isNoConnection,
                onRetry = onRetry
            )
            is ScreenState.Empty -> {
                Box(
                    modifier = modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No clubs yet",
                            style = KluvsTheme.typography.headline.small,
                            color = KluvsTheme.colors.content
                        )
                        Text(
                            text = "Join a club to get started",
                            style = KluvsTheme.typography.body.medium,
                            color = KluvsTheme.colors.contentMuted
                        )
                    }
                }
            }
            is ScreenState.Content -> {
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
                                ActionMenu(
                                    items = buildList {
                                        add(
                                            ActionMenuItem(
                                                label = "Share",
                                                onClick = { onOpenModal(ClubDetailsSheet.ShareClub) }
                                            )
                                        )
                                        if (canManageClub) {
                                            add(ActionMenuItem(label = "Edit", onClick = { onOpenModal(ClubDetailsSheet.EditClub) }))
                                            add(
                                                ActionMenuItem(
                                                    label = "Delete",
                                                    onClick = { onOpenModal(ClubDetailsDialog.DeleteClub) },
                                                    isDestructive = true
                                                )
                                            )
                                        } else {
                                            add(
                                                ActionMenuItem(
                                                    label = "Leave Club",
                                                    onClick = { onOpenModal(ClubDetailsDialog.LeaveClub) },
                                                    isDestructive = true
                                                )
                                            )
                                        }
                                    },
                                    contentDescription = "Club options"
                                )
                            }
                        },
                    )

                    // A club's own data can fail to load while the club list loaded fine; that
                    // failure takes over the club's content area instead of empty-looking tabs.
                    val clubError = state.error
                    if (state.isLoading && state.currentClubDetails == null) {
                        ClubDetailsSkeleton(modifier = Modifier.fillMaxSize())
                    } else if (state.currentClubDetails == null && clubError != null) {
                        ErrorScreen(
                            message = clubError.message,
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
                                        currentUserId = currentUserId,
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
        }
    }
}

@Composable
private fun ClubMetaRow(
    userRole: Role?,
    foundedYear: String?,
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
                text = stringResource(R.string.founded_x, foundedYear).uppercase(),
                style = KluvsTheme.typography.eyebrow,
                color = KluvsTheme.colors.contentMuted
            )
            MetaDot()
        }
        Text(
            text = stringResource(R.string.x_members, memberCount).uppercase(),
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
        screenState = ScreenState.Content,
        onRetry = { }
    )
}
