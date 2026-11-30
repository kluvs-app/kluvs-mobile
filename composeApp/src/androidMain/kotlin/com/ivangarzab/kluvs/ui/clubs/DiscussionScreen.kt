package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.clubs.presentation.AttendeeInfo
import com.ivangarzab.kluvs.clubs.presentation.DiscussionAttendanceInfo
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsDialog
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsSheet
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsState
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsViewModel
import com.ivangarzab.kluvs.clubs.presentation.DiscussionHeaderInfo
import com.ivangarzab.kluvs.clubs.presentation.NoteSaveStatus
import com.ivangarzab.kluvs.clubs.presentation.savedAgeLabel
import com.ivangarzab.kluvs.designsystem.components.ErrorScreen
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbar
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.attendance.AttendanceCard
import com.ivangarzab.kluvs.designsystem.components.attendance.AttendanceRosterSheet
import com.ivangarzab.kluvs.designsystem.components.attendance.Attendee
import com.ivangarzab.kluvs.designsystem.components.controls.AttendanceOption
import com.ivangarzab.kluvs.designsystem.components.fields.AutosaveStatus
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.components.loading.LoadingSpinner
import com.ivangarzab.kluvs.designsystem.components.loading.PullToRefreshContainer
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenu
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenuItem
import com.ivangarzab.kluvs.designsystem.components.modals.ConfirmationDialog
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.feature
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime

/** How often the "Saved · 5m" age refreshes while the screen is open. */
private const val SAVED_AGE_TICK_MS = 30_000L

/** Translation at the boundary into the hollow attendance components. */
private fun AttendanceStatus.toOption(): AttendanceOption = when (this) {
    AttendanceStatus.YES -> AttendanceOption.YES
    AttendanceStatus.NO -> AttendanceOption.NO
    AttendanceStatus.MAYBE -> AttendanceOption.MAYBE
}

private fun AttendanceOption.toDomain(): AttendanceStatus = when (this) {
    AttendanceOption.YES -> AttendanceStatus.YES
    AttendanceOption.NO -> AttendanceStatus.NO
    AttendanceOption.MAYBE -> AttendanceStatus.MAYBE
}

private fun AttendeeInfo.toAttendee(): Attendee =
    Attendee(id = memberId, name = name, handle = handle, avatarUrl = avatarUrl, option = status.toOption(), isOwn = isMe)

/**
 * One discussion's own screen (design-system/docs/screens/discussion.md § Phase 1): the header,
 * the Attendance card, and the member's private notes. Opened by discussion ID from any list of
 * discussions; [onNavigateBack] returns to wherever the user came from.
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

@Composable
fun DiscussionScreenContent(
    state: DiscussionDetailsState,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onSetAttendance: (AttendanceStatus) -> Unit = {},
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
            // Opened with nothing cached: the whole screen waits
            header == null -> LoadingScreen()
            else -> PullToRefreshContainer(
                isLoading = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    DiscussionHeader(header = header)

                    val attendance = state.attendance
                    if (attendance == null) {
                        // The header came from the cache; the rest waits for the server
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                            LoadingSpinner()
                        }
                    } else {
                        AttendanceCard(
                            selected = attendance.myStatus?.toOption(),
                            attendees = attendance.attendees.map { it.toAttendee() },
                            isPast = header.isPast,
                            onSelect = { onSetAttendance(it.toDomain()) },
                            onOpenRoster = { onOpenSheet(DiscussionDetailsSheet.Roster) },
                        )
                        MyNotesSection(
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

    when (state.activeSheet) {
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
        null -> Unit
    }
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
        header.bookTitle?.let { bookTitle ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HeaderIcon(IconType.Book)
                Text(
                    text = bookTitle,
                    style = KluvsTheme.typography.title.small.feature(),
                    color = KluvsTheme.colors.content
                )
            }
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

/**
 * Phase 1's "My Notes" row, at the tab strip's height with its hairline, so adding the Board later
 * only swaps this row for the tab strip. Then the privacy line and the autosaving notes field.
 */
@Composable
private fun MyNotesSection(
    note: String,
    status: NoteSaveStatus,
    onNoteChange: (String) -> Unit,
    onNoteFocusLost: () -> Unit,
) {
    Column {
        Column(modifier = Modifier.height(48.dp)) { // component.tab-strip.height
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                Text(
                    text = "My Notes".uppercase(),
                    style = KluvsTheme.typography.eyebrow,
                    color = KluvsTheme.colors.contentMuted
                )
            }
            HorizontalDivider(color = KluvsTheme.colors.divider)
        }

        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
    )
}
