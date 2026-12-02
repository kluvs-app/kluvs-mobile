package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.clubs.presentation.AttendeeInfo
import com.ivangarzab.kluvs.clubs.presentation.BoardAuthorInfo
import com.ivangarzab.kluvs.clubs.presentation.BoardPostInfo
import com.ivangarzab.kluvs.clubs.presentation.DiscussionAttendanceInfo
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsDialog
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsSheet
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsState
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsViewModel
import com.ivangarzab.kluvs.clubs.presentation.DiscussionHeaderInfo
import com.ivangarzab.kluvs.clubs.presentation.NoteSaveStatus
import com.ivangarzab.kluvs.clubs.presentation.postTimeLabel
import com.ivangarzab.kluvs.clubs.presentation.savedAgeLabel
import com.ivangarzab.kluvs.designsystem.components.EmptyState
import com.ivangarzab.kluvs.designsystem.components.ErrorScreen
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbar
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.attendance.AttendanceCard
import com.ivangarzab.kluvs.designsystem.components.attendance.AttendanceRosterSheet
import com.ivangarzab.kluvs.designsystem.components.fields.AutosaveStatus
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.components.illustrations.IllustrationType
import com.ivangarzab.kluvs.designsystem.components.loading.LoadingSpinner
import com.ivangarzab.kluvs.designsystem.components.loading.PullToRefreshContainer
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenu
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenuItem
import com.ivangarzab.kluvs.designsystem.components.modals.ConfirmationDialog
import com.ivangarzab.kluvs.designsystem.components.pills.TogglePill
import com.ivangarzab.kluvs.designsystem.components.posts.ComposerTrigger
import com.ivangarzab.kluvs.designsystem.components.posts.Post
import com.ivangarzab.kluvs.designsystem.components.posts.ReadyEntry
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.feature
import com.ivangarzab.kluvs.designsystem.theme.motionDurationScreenMs
import com.ivangarzab.kluvs.designsystem.theme.motionEasingDefault
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.BoardPostKind
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import org.koin.compose.viewmodel.koinViewModel

/** How often the "Saved · 5m" and post ages refresh while the screen is open. */
private const val SAVED_AGE_TICK_MS = 30_000L

/** How many entries before the end of the Board the next page starts loading. */
private const val BOARD_PREFETCH_DISTANCE = 5

/**
 * Board entries the reader adds or removes fade in or out while their neighbours slide
 * (design-system/docs/posts.md § Motion). Compose scales these by the system's animator duration
 * scale, so with animations removed they appear and disappear at once.
 */
private val BoardEntryFadeSpec: FiniteAnimationSpec<Float> = tween(motionDurationScreenMs, easing = motionEasingDefault)
private val BoardEntrySlideSpec: FiniteAnimationSpec<IntOffset> = tween(motionDurationScreenMs, easing = motionEasingDefault)

private const val BOARD_TAB = 0
private const val NOTES_TAB = 1

/**
 * One discussion's own screen (design-system/docs/screens/discussion.md § Phase 2): the header,
 * the Attendance card, then the Board / My Notes tabs, with the Board open. Opened by discussion
 * ID from any list of discussions; [onNavigateBack] returns to wherever the user came from.
 */
@Composable
fun DiscussionScreen(
    discussionId: String,
    onNavigateBack: () -> Unit,
    /** The discussion was deleted here; the caller tells the screen it returns to, then pops. */
    onDiscussionDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiscussionDetailsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(discussionId) {
        viewModel.load(discussionId)
    }

    // Deleted here: consume the signal and report it, so the screen we return to confirms it
    LaunchedEffect(state.deletedDiscussionId) {
        state.deletedDiscussionId?.let {
            viewModel.onConsumeDeletedDiscussionId()
            onDiscussionDeleted()
        }
    }

    // Gone on the server: just pop back out
    LaunchedEffect(state.isNotFound) {
        if (state.isNotFound) onNavigateBack()
    }

    ScreenEffectHost(viewModel.screenEffects, snackbarHostState)

    // A top-level destination outside MainScreen's Scaffold, so it pads for the system bars and
    // the keyboard itself (the notes field sits at the bottom).
    Box(
        modifier = modifier
            .background(color = KluvsTheme.colors.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .imePadding()
    ) {
        DiscussionScreenContent(
            modifier = Modifier.fillMaxSize(),
            state = state,
            onNavigateBack = onNavigateBack,
            onRefresh = viewModel::onRefresh,
            onSetAttendance = viewModel::onSetAttendance,
            onRetryBoard = viewModel::onRetryBoard,
            onLoadMoreBoard = viewModel::onLoadMoreBoard,
            onToggleReady = viewModel::onToggleReady,
            onRevealSpoiler = viewModel::onRevealSpoiler,
            onHideSpoiler = viewModel::onHideSpoiler,
            onExpandPost = viewModel::onExpandPost,
            onSubmitPost = viewModel::onSubmitPost,
            onCloseComposer = viewModel::onCloseComposer,
            onDeletePost = viewModel::onDeletePost,
            onNoteChange = viewModel::onNoteChange,
            onNoteFocusLost = viewModel::onNoteFocusLost,
            onUpdateDiscussion = viewModel::onUpdateDiscussion,
            onDeleteDiscussion = viewModel::onDeleteDiscussion,
            onOpenSheet = viewModel::onOpenSheet,
            onDismissSheet = viewModel::onDismissSheet,
            onOpenDialog = viewModel::onOpenDialog,
            onDismissDialog = viewModel::onDismissDialog,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
            snackbar = { KluvsSnackbar(it) }
        )
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun DiscussionScreenContent(
    state: DiscussionDetailsState,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onSetAttendance: (AttendanceStatus) -> Unit = {},
    onRetryBoard: () -> Unit = {},
    onLoadMoreBoard: () -> Unit = {},
    onToggleReady: () -> Unit = {},
    onRevealSpoiler: (String) -> Unit = {},
    onHideSpoiler: (String) -> Unit = {},
    onExpandPost: (String) -> Unit = {},
    onSubmitPost: (content: String, hasSpoilers: Boolean) -> Unit = { _, _ -> },
    onCloseComposer: (content: String, hasSpoilers: Boolean) -> Unit = { _, _ -> },
    onDeletePost: () -> Unit = {},
    onNoteChange: (String) -> Unit = {},
    onNoteFocusLost: () -> Unit = {},
    onUpdateDiscussion: (title: String, location: String, date: LocalDateTime) -> Unit = { _, _, _ -> },
    onDeleteDiscussion: () -> Unit = {},
    onOpenSheet: (DiscussionDetailsSheet) -> Unit = {},
    onDismissSheet: () -> Unit = {},
    onOpenDialog: (DiscussionDetailsDialog) -> Unit = {},
    onDismissDialog: () -> Unit = {},
) {
    val header = state.header
    val animatesBoardChange = rememberAnimatesBoardChange(state)

    Column(modifier = modifier.background(color = KluvsTheme.colors.background)) {
        if (state.isOperationInProgress) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Detail-screen top bar (design-system/docs/navigation.md § Detail screens)
        TopAppBar(
            header = if (header?.isPast == true) "Past Discussion" else "Discussion",
            onNavigateBack = onNavigateBack,
            action = {
                if (state.canManage) {
                    ActionMenu(
                        items = listOf(
                            ActionMenuItem(label = "Edit", onClick = { onOpenSheet(DiscussionDetailsSheet.EditDiscussion) }),
                            ActionMenuItem(
                                label = "Delete",
                                onClick = { onOpenDialog(DiscussionDetailsDialog.DeleteDiscussion) },
                                isDestructive = true
                            )
                        ),
                        contentDescription = "Discussion options"
                    )
                }
            }
        )

        val error = state.error
        when {
            error != null -> ErrorScreen(
                message = error.message,
                isNoConnection = error.isNoConnection,
                onRetry = onRefresh
            )
            // Not known yet, from the cache or the server: the whole screen waits
            header == null -> LoadingScreen()
            else -> PullToRefreshContainer(
                isLoading = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                // Which tab is open is view state: the Board opens by default
                var selectedTab by rememberSaveable { mutableIntStateOf(BOARD_TAB) }
                val listState = rememberLazyListState()
                val isNearEnd by remember {
                    derivedStateOf {
                        val info = listState.layoutInfo
                        val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                        lastVisible >= info.totalItemsCount - BOARD_PREFETCH_DISTANCE
                    }
                }
                LaunchedEffect(isNearEnd, selectedTab, state.nextCursor, state.isLoadingBoard) {
                    if (isNearEnd && selectedTab == BOARD_TAB && state.nextCursor != null) onLoadMoreBoard()
                }
                val now by produceState(Clock.System.now().toEpochMilliseconds()) {
                    while (true) {
                        delay(SAVED_AGE_TICK_MS.milliseconds)
                        value = Clock.System.now().toEpochMilliseconds()
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                ) {
                    item(key = "header") { DiscussionHeader(header = header) }

                    state.attendance?.let { attendance ->
                        item(key = "attendance") {
                            AttendanceCard(
                                modifier = Modifier.padding(top = 20.dp),
                                selected = attendance.myStatus?.toOption(),
                                attendees = attendance.attendees.map { it.toAttendee() },
                                isPast = header.isPast,
                                onSelect = { onSetAttendance(it.toDomain()) },
                                onOpenRoster = { onOpenSheet(DiscussionDetailsSheet.Roster) },
                            )
                        }
                        item(key = "tabs") {
                            DiscussionTabStrip(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                                modifier = Modifier.padding(top = 20.dp, bottom = 16.dp),
                            )
                        }
                        if (selectedTab == BOARD_TAB) {
                            boardItems(
                                state = state,
                                isPast = header.isPast,
                                nowEpochMillis = now,
                                animatesBoardChange = animatesBoardChange,
                                onRetryBoard = onRetryBoard,
                                onToggleReady = onToggleReady,
                                onRevealSpoiler = onRevealSpoiler,
                                onHideSpoiler = onHideSpoiler,
                                onExpandPost = onExpandPost,
                                onOpenSheet = onOpenSheet,
                                onOpenDialog = onOpenDialog,
                            )
                        } else {
                            item(key = "notes") {
                                MyNotesContent(
                                    note = state.note,
                                    status = state.noteStatus,
                                    onNoteChange = onNoteChange,
                                    onNoteFocusLost = onNoteFocusLost,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (val sheet = state.activeSheet) {
        DiscussionDetailsSheet.EditDiscussion -> header?.let {
            DiscussionBottomSheet(
                isEditing = true,
                initialTitle = it.title,
                initialLocation = it.location.orEmpty(),
                initialDate = it.rawDate,
                bookTitle = it.bookTitle,
                onSave = onUpdateDiscussion,
                onDismiss = onDismissSheet
            )
        }
        DiscussionDetailsSheet.Roster -> AttendanceRosterSheet(
            attendees = state.attendance?.attendees.orEmpty().map { it.toAttendee() },
            onDismiss = onDismissSheet
        )
        DiscussionDetailsSheet.ComposePost -> PostComposerSheet(
            isEditing = false,
            initialContent = state.postDraft,
            initialHasSpoilers = state.postDraftHasSpoilers,
            isSubmitting = state.isOperationInProgress,
            onSubmit = onSubmitPost,
            onClose = onCloseComposer,
        )
        is DiscussionDetailsSheet.EditPost -> state.posts.find { it.id == sheet.postId }?.let { post ->
            PostComposerSheet(
                isEditing = true,
                initialContent = post.content.orEmpty(),
                initialHasSpoilers = post.hasSpoilers,
                isSubmitting = state.isOperationInProgress,
                onSubmit = onSubmitPost,
                onClose = onCloseComposer,
            )
        }
        null -> Unit
    }

    // Drawn after the sheets so a dialog lands on top
    when (state.activeDialog) {
        DiscussionDetailsDialog.DeleteDiscussion -> ConfirmationDialog(
            title = "Delete Discussion",
            message = "Are you sure you want to delete this discussion?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = onDeleteDiscussion,
            onDismiss = onDismissDialog
        )
        is DiscussionDetailsDialog.DeletePost -> ConfirmationDialog(
            title = "Delete Post",
            message = "Are you sure you want to delete this post?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = onDeletePost,
            onDismiss = onDismissDialog
        )
        null -> Unit
    }
}

/** The Board's entries as last drawn, to tell a reader's own add or remove from any other change. */
private class DrawnBoard(var posts: List<BoardPostInfo>)

/**
 * Whether this composition's change to the Board is the reader's own add or remove, so the
 * neighbouring entries slide into place. False on every later composition, so an edit, a "Read
 * more" or a refresh moves them at once.
 */
@Composable
private fun rememberAnimatesBoardChange(state: DiscussionDetailsState): Boolean {
    val drawn = remember { DrawnBoard(state.posts) }
    val animates = state.animatesBoardChange(from = drawn.posts)
    SideEffect { drawn.posts = state.posts }
    return animates
}

/** Title, then one row each for the date, the location (left out when there is none) and the book. */
@Composable
private fun DiscussionHeader(header: DiscussionHeaderInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = header.title,
            style = KluvsTheme.typography.headline.small,
            color = KluvsTheme.colors.content
        )
        if (header.isPast) {
            HeaderRow(icon = IconType.Check, text = "Held on ${header.formattedDate}")
        } else {
            HeaderRow(icon = IconType.Schedule, text = header.formattedDate)
        }
        header.location?.let { HeaderRow(icon = IconType.Location, text = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderIcon(IconType.Book)
            Text(
                text = header.bookTitle,
                style = KluvsTheme.typography.title.small.feature(),
                color = KluvsTheme.colors.content
            )
        }
    }
}

@Composable
private fun HeaderRow(icon: IconType, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        HeaderIcon(icon)
        Text(text = text, style = KluvsTheme.typography.body.medium, color = KluvsTheme.colors.content)
    }
}

@Composable
private fun HeaderIcon(icon: IconType) {
    Icon(
        type = icon,
        contentDescription = null,
        tint = KluvsTheme.colors.contentMuted,
        modifier = Modifier.size(18.dp) // screen.discussion.meta-icon
    )
}

/** The Board / My Notes Tab Strip (design-system/docs/navigation.md § 4), with its hairline. */
@Composable
private fun DiscussionTabStrip(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    TabRow(
        selectedTabIndex = selectedTab,
        modifier = modifier.fillMaxWidth(),
        containerColor = KluvsTheme.colors.background,
        contentColor = KluvsTheme.colors.contentMuted,
        indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                height = 2.dp, // component.tab-strip.indicator-height
                color = KluvsTheme.colors.accent
            )
        },
        divider = { HorizontalDivider(color = KluvsTheme.colors.divider) },
    ) {
        listOf(BOARD_TAB to "Board", NOTES_TAB to "My Notes").forEach { (index, title) ->
            val selected = selectedTab == index
            Tab(
                selected = selected,
                onClick = { onSelectTab(index) },
                modifier = Modifier.height(48.dp), // component.tab-strip.height
                text = {
                    Text(
                        text = title,
                        style = KluvsTheme.typography.label,
                        color = if (selected) KluvsTheme.colors.accent else KluvsTheme.colors.contentMuted
                    )
                }
            )
        }
    }
}

/**
 * The Board tab (design-system/docs/screens/discussion.md § Phase 2): the composer trigger, the
 * Ready row (gone once the discussion is past), then the feed, newest first. Only this tab waits
 * for the Board, with the spinner in its place; a failure shows a section-level error with the
 * composer and Ready row hidden.
 *
 * Entries the reader adds or removes animate (design-system/docs/posts.md § Motion);
 * [animatesBoardChange] says this composition holds such a change.
 */
private fun LazyListScope.boardItems(
    state: DiscussionDetailsState,
    isPast: Boolean,
    nowEpochMillis: Long,
    animatesBoardChange: Boolean,
    onRetryBoard: () -> Unit,
    onToggleReady: () -> Unit,
    onRevealSpoiler: (String) -> Unit,
    onHideSpoiler: (String) -> Unit,
    onExpandPost: (String) -> Unit,
    onOpenSheet: (DiscussionDetailsSheet) -> Unit,
    onOpenDialog: (DiscussionDetailsDialog) -> Unit,
) {
    val boardError = state.boardError
    when {
        state.isLoadingBoard -> item(key = "board-loading") { BoardSpinner() }
        boardError != null -> item(key = "board-error") {
            ErrorScreen(
                message = boardError.message,
                isNoConnection = boardError.isNoConnection,
                isInline = true,
                onRetry = onRetryBoard,
            )
        }
        else -> {
            item(key = "composer") {
                ComposerTrigger(
                    author = state.me?.toPostAuthor(isOwn = true),
                    onClick = { onOpenSheet(DiscussionDetailsSheet.ComposePost) },
                    draft = state.postDraft,
                )
            }
            if (!isPast) {
                item(key = "ready") { ReadyRow(isReady = state.myReady, onToggle = onToggleReady) }
            }
            if (state.posts.isEmpty()) {
                item(key = "board-empty") {
                    EmptyState(
                        heading = "Start the conversation.",
                        body = "Nobody has posted yet.",
                        illustration = IllustrationType.EMPTY_BOARD,
                        isInline = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                item(key = "feed-gap") { Spacer(modifier = Modifier.height(8.dp)) }
                itemsIndexed(state.posts, key = { _, post -> post.id }) { index, post ->
                    Column(
                        modifier = Modifier.animateItem(
                            fadeInSpec = BoardEntryFadeSpec.takeIf { post.id in state.enteringPostIds },
                            placementSpec = BoardEntrySlideSpec.takeIf { animatesBoardChange },
                            // Set before the removal lands: a leaving entry is marked while its call runs
                            fadeOutSpec = BoardEntryFadeSpec.takeIf { post.id in state.leavingPostIds },
                        )
                    ) {
                        // A divider between entries, not above the first one
                        if (index > 0) HorizontalDivider(color = KluvsTheme.colors.divider)
                        BoardEntry(
                            post = post,
                            isPast = isPast,
                            nowEpochMillis = nowEpochMillis,
                            isSpoilerRevealed = post.id in state.revealedSpoilerIds,
                            isExpanded = post.id in state.expandedPostIds,
                            onRevealSpoiler = { onRevealSpoiler(post.id) },
                            onHideSpoiler = { onHideSpoiler(post.id) },
                            onExpand = { onExpandPost(post.id) },
                            onEdit = { onOpenSheet(DiscussionDetailsSheet.EditPost(post.id)) },
                            onDelete = { onOpenDialog(DiscussionDetailsDialog.DeletePost(post.id)) },
                        )
                    }
                }
                if (state.isLoadingMore) {
                    item(key = "board-loading-more") { BoardSpinner() }
                }
            }
        }
    }
}

@Composable
private fun BoardSpinner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        LoadingSpinner()
    }
}

/** The hint and the "I'm ready" / "Ready" Toggle pill. */
@Composable
private fun ReadyRow(isReady: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Done the reading? Let the club know.",
            style = KluvsTheme.typography.caption.feature(),
            color = KluvsTheme.colors.contentMuted,
            modifier = Modifier.weight(1f)
        )
        TogglePill(checked = isReady, onToggle = onToggle, label = "I'm ready", checkedLabel = "Ready")
    }
}

/** One feed entry: a [Post] with the overflow the member is allowed, or a [ReadyEntry]. */
@Composable
private fun BoardEntry(
    post: BoardPostInfo,
    isPast: Boolean,
    nowEpochMillis: Long,
    isSpoilerRevealed: Boolean,
    isExpanded: Boolean,
    onRevealSpoiler: () -> Unit,
    onHideSpoiler: () -> Unit,
    onExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val timeLabel = post.createdAtEpochMillis?.let { postTimeLabel(it, nowEpochMillis) }
    when (post.kind) {
        BoardPostKind.READY -> ReadyEntry(author = post.toPostAuthor(), timeLabel = timeLabel, isPast = isPast)
        BoardPostKind.POST -> Post(
            author = post.toPostAuthor(),
            body = post.content.orEmpty(),
            timeLabel = timeLabel,
            isEdited = post.isEdited,
            hasSpoilers = post.hasSpoilers,
            isSpoilerRevealed = isSpoilerRevealed,
            onRevealSpoiler = onRevealSpoiler,
            onHideSpoiler = onHideSpoiler,
            isExpanded = isExpanded,
            onExpand = onExpand,
            menuItems = listOfNotNull(
                ActionMenuItem(label = "Edit", onClick = onEdit).takeIf { post.canEdit },
                ActionMenuItem(label = "Delete", onClick = onDelete, isDestructive = true).takeIf { post.canDelete },
            ),
        )
    }
}

/** The My Notes tab: the privacy line, then the autosaving notes field. */
@Composable
private fun MyNotesContent(
    note: String,
    status: NoteSaveStatus,
    onNoteChange: (String) -> Unit,
    onNoteFocusLost: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                type = IconType.Lock,
                contentDescription = null,
                tint = KluvsTheme.colors.contentMuted,
                modifier = Modifier.size(14.dp) // screen.discussion.lock-icon
            )
            Text(
                text = "Only you can see your notes.",
                style = KluvsTheme.typography.caption,
                color = KluvsTheme.colors.contentMuted
            )
        }

        var hadFocus by remember { mutableStateOf(false) }
        InputField(
            label = null,
            value = note,
            onValueChange = onNoteChange,
            singleLine = false,
            minLines = 5,
            textStyle = KluvsTheme.typography.body.large,
            autosaveStatus = status.toAutosaveStatus(),
            modifier = Modifier.onFocusChanged { focus ->
                if (hadFocus && !focus.hasFocus) onNoteFocusLost()
                hadFocus = focus.hasFocus
            },
        )
    }
}

/** Ages "Saved · just now" while the screen stays open. */
@OptIn(ExperimentalTime::class)
@Composable
private fun NoteSaveStatus.toAutosaveStatus(): AutosaveStatus = when (this) {
    NoteSaveStatus.Idle -> AutosaveStatus.Idle
    NoteSaveStatus.Saving -> AutosaveStatus.Saving
    NoteSaveStatus.Failed -> AutosaveStatus.Failed
    is NoteSaveStatus.Saved -> {
        val now by produceState(Clock.System.now().toEpochMilliseconds(), atEpochMillis) {
            while (true) {
                value = Clock.System.now().toEpochMilliseconds()
                delay(SAVED_AGE_TICK_MS.milliseconds)
            }
        }
        AutosaveStatus.Saved(savedAgeLabel(atEpochMillis, now))
    }
}

@PreviewLightDark
@Composable
fun Preview_DiscussionScreen() = KluvsTheme {
    var state by remember {
        mutableStateOf(
            DiscussionDetailsState(
                isLoading = false,
                header = DiscussionHeaderInfo(
                    discussionId = "d1",
                    title = "Part One: Arrakis",
                    formattedDate = "March 1, 2099 at 7:00 PM",
                    rawDate = LocalDateTime(2099, 3, 1, 19, 0),
                    location = "Library",
                    bookTitle = "Dune",
                    isPast = false
                ),
                attendance = DiscussionAttendanceInfo(
                    myStatus = null,
                    attendees = listOf(
                        AttendeeInfo("m2", "Ana Ruiz", "ana", null, AttendanceStatus.YES, isMe = false),
                        AttendeeInfo("m3", "Ben Ko", "ben", null, AttendanceStatus.MAYBE, isMe = false),
                    )
                ),
                canManage = true,
                posts = listOf(
                    previewPost("p1", "Me", BoardPostKind.READY, null, isMine = true),
                    previewPost("p2", "Ana Ruiz", BoardPostKind.POST, "The desert chapters are the best part.", isMine = false),
                    previewPost("p3", "Ben Ko", BoardPostKind.POST, "Paul drinks the Water of Life.", isMine = false, hasSpoilers = true),
                ),
                isLoadingBoard = false,
                myReady = true,
                me = BoardAuthorInfo("m1", "Me", "me", null),
                note = "Paul's visions.",
                noteStatus = NoteSaveStatus.Idle
            )
        )
    }
    DiscussionScreenContent(
        state = state,
        onSetAttendance = { status ->
            state = state.copy(attendance = state.attendance?.copy(myStatus = status.takeIf { it != state.attendance?.myStatus }))
        },
        onNoteChange = { state = state.copy(note = it) },
        onToggleReady = { state = state.copy(myReady = !state.myReady) },
        onRevealSpoiler = { state = state.copy(revealedSpoilerIds = state.revealedSpoilerIds + it) },
        onHideSpoiler = { state = state.copy(revealedSpoilerIds = state.revealedSpoilerIds - it) },
        onExpandPost = { state = state.copy(expandedPostIds = state.expandedPostIds + it) },
    )
}

private fun previewPost(
    id: String,
    name: String,
    kind: BoardPostKind,
    content: String?,
    isMine: Boolean,
    hasSpoilers: Boolean = false,
) = BoardPostInfo(
    id = id,
    kind = kind,
    author = BoardAuthorInfo(memberId = id, name = name, handle = name.lowercase().substringBefore(' '), avatarUrl = null),
    content = content,
    hasSpoilers = hasSpoilers,
    createdAtEpochMillis = null,
    isEdited = false,
    isMine = isMine,
    canEdit = isMine && kind == BoardPostKind.POST,
    canDelete = kind == BoardPostKind.POST,
)
