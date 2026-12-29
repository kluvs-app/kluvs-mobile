package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.clubs.presentation.ActiveSessionDetails
import com.ivangarzab.kluvs.clubs.presentation.BookInfo
import com.ivangarzab.kluvs.clubs.presentation.DiscussionTimelineItemInfo
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.clubs.presentation.SessionParticipantInfo
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.feature
import com.ivangarzab.kluvs.designsystem.components.buttons.SecondaryButton
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.EmptyState
import com.ivangarzab.kluvs.designsystem.components.illustrations.IllustrationType
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenu
import com.ivangarzab.kluvs.designsystem.components.menus.ActionMenuItem
import kotlinx.datetime.LocalDateTime

@Composable
fun ActiveSessionTab(
    modifier: Modifier = Modifier,
    sessionDetails: ActiveSessionDetails?,
    userRole: Role? = null,
    onCreateSession: () -> Unit = {},
    onCreateDiscussion: () -> Unit = {},
    onEditDiscussion: (discussionId: String) -> Unit = {},
    onDeleteDiscussion: (discussionId: String) -> Unit = {},
    onOpenDiscussion: (discussionId: String) -> Unit = {},
) {
    val isOwner = userRole == Role.OWNER
    val isAdminOrAbove = userRole == Role.OWNER || userRole == Role.ADMIN

    if (sessionDetails == null) {
        EmptyState(
            modifier = modifier.fillMaxSize(),
            heading = stringResource(R.string.discussions_no_session_heading),
            illustration = IllustrationType.EMPTY_DISCUSSIONS,
            body = if (isOwner) {
                stringResource(R.string.discussions_no_session_body_owner)
            } else {
                stringResource(R.string.discussions_no_session_body)
            },
        )
        return
    }

    Column(modifier = modifier) {
        if (sessionDetails.discussions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pluralStringResource(R.plurals.discussions_scheduled_x, sessionDetails.discussions.size, sessionDetails.discussions.size),
                    color = KluvsTheme.colors.contentMuted,
                    style = KluvsTheme.typography.title.small.feature()
                )
                if (isAdminOrAbove) {
                    SecondaryButton(
                        text = stringResource(R.string.add_discussion),
                        onClick = onCreateDiscussion,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        sessionDetails.discussions.let { discussions ->
            if (discussions.isEmpty()) {
                EmptyState(
                    modifier = Modifier.fillMaxSize(),
                    heading = stringResource(R.string.discussions_empty_heading),
                    illustration = IllustrationType.EMPTY_DISCUSSIONS,
                    body = stringResource(R.string.discussions_empty_body),
                    action = if (isAdminOrAbove) {
                        { SecondaryButton(text = stringResource(R.string.button_add_discussion), onClick = onCreateDiscussion) }
                    } else null,
                )
            } else {
                // Timeline
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    itemsIndexed(discussions) { index, discussion ->
                        DiscussionTimelineItem(
                            discussion = discussion,
                            isFirst = index == 0,
                            isLast = index == discussions.size - 1,
                            showAdminActions = isAdminOrAbove,
                            onEdit = { onEditDiscussion(discussion.id) },
                            onDelete = { onDeleteDiscussion(discussion.id) },
                            onOpen = { onOpenDiscussion(discussion.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscussionTimelineItem(
    discussion: DiscussionTimelineItemInfo,
    isFirst: Boolean,
    isLast: Boolean,
    showAdminActions: Boolean = false,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onOpen: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // A dot/line is "lit" (copper) once its discussion is past or is the current next one —
    // this is what makes the rail read as a continuous copper thread through completed items.
    val isLit = discussion.isPast || discussion.isNext
    val neutralLineColor = KluvsTheme.colors.cardAlt
    val litLineColor = KluvsTheme.colors.accent.copy(alpha = 0.4f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .alpha(if (discussion.isPast) 0.5f else 1f),
        verticalAlignment = Alignment.Top
    ) {
        // Rail: fills the row's actual height (whatever the content column ends up
        // needing) so the connecting line never falls short.
        Column(
            modifier = Modifier
                .width(32.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Fixed offset down to the dot — lit if this discussion itself is past/next
            // (the line leading in from a completed/current dot above).
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(38.dp)
                        .background(if (isLit) litLineColor else neutralLineColor)
                )
            } else {
                Spacer(Modifier.height(38.dp))
            }

            // Dot indicator
            Box(contentAlignment = Alignment.Center) {
                if (discussion.isNext) {
                    // Soft glow ring behind the "next" dot
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(KluvsTheme.colors.accent.copy(alpha = 0.10f), CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(if (discussion.isNext) 24.dp else 16.dp)
                        .background(
                            color = when {
                                discussion.isPast -> KluvsTheme.colors.disabled
                                discussion.isNext -> KluvsTheme.colors.accent
                                else -> Color.Transparent
                            },
                            shape = CircleShape
                        )
                        .then(
                            if (!discussion.isPast && !discussion.isNext) {
                                Modifier.border(1.dp, KluvsTheme.colors.divider, CircleShape)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (discussion.isPast) {
                        Icon(
                            type = IconType.Check,
                            contentDescription = null,
                            tint = KluvsTheme.colors.background,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }

            // Fills the rest of the row's height, down to the next dot — lit only if
            // this discussion is past; the line out of "next" stays neutral.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .width(2.dp)
                    .background(
                        when {
                            isLast -> Color.Transparent
                            discussion.isPast -> litLineColor
                            else -> neutralLineColor
                        }
                    )
            )
        }

        Spacer(Modifier.width(12.dp))

        val textColor = KluvsTheme.colors.content
        val secondaryTextColor = KluvsTheme.colors.contentMuted

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (discussion.isNext) {
                    Text(
                        text = stringResource(R.string.up_next_eyebrow).uppercase(),
                        color = KluvsTheme.colors.accent,
                        style = KluvsTheme.typography.eyebrow
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = discussion.title,
                    color = textColor,
                    style = if (discussion.isNext) KluvsTheme.typography.title.medium else KluvsTheme.typography.title.small
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        modifier = Modifier.size(16.dp),
                        type = IconType.Location,
                        contentDescription = null,
                        tint = secondaryTextColor
                    )
                    Text(
                        text = discussion.location ?: stringResource(R.string.discussion_location_tbd),
                        color = secondaryTextColor,
                        style = KluvsTheme.typography.body.medium
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = discussion.date,
                    color = secondaryTextColor,
                    style = KluvsTheme.typography.body.medium
                )
            }

            if (showAdminActions) {
                ActionMenu(
                    items = listOf(
                        ActionMenuItem(label = stringResource(R.string.button_edit), onClick = onEdit),
                        ActionMenuItem(label = stringResource(R.string.button_delete), onClick = onDelete, isDestructive = true)
                    ),
                    contentDescription = stringResource(R.string.discussion_options)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
fun Preview_ActiveSessionTab() = KluvsTheme {
    ActiveSessionTab(
        modifier = Modifier
            .background(color = KluvsTheme.colors.background)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        sessionDetails = ActiveSessionDetails(
            sessionId = "0",
            book = BookInfo(title = "1984", author = "George Orwell", year = "1948", pageCount = null),
            bookId = "b0",
            participants = listOf(
                SessionParticipantInfo(memberId = "0", isReading = true),
                SessionParticipantInfo(memberId = "1", isReading = false)
            ),
            dueDate = "January 1st, 2030",
            rawDueDate = null,
            discussions = listOf(
                DiscussionTimelineItemInfo(id = "0", title = "Discussion #1", location = "Coffee Shop", date = "Jan 15, 2025 at 7:00 PM", isPast = true, isNext = false, rawDate = LocalDateTime(2025, 1, 15, 19, 0)),
                DiscussionTimelineItemInfo(id = "1", title = "Discussion #2", location = "Library", date = "Jan 29, 2025 at 7:00 PM", isPast = true, isNext = false, rawDate = LocalDateTime(2025, 1, 29, 19, 0)),
                DiscussionTimelineItemInfo(id = "2", title = "Discussion #3", location = "Book Store", date = "Feb 12, 2025 at 7:00 PM", isPast = false, isNext = true, rawDate = LocalDateTime(2025, 2, 12, 19, 0)),
                DiscussionTimelineItemInfo(id = "3", title = "Discussion #4", location = "Community Center", date = "Feb 26, 2025 at 7:00 PM", isPast = false, isNext = false, rawDate = LocalDateTime(2025, 2, 26, 19, 0)),
            )
        ),
        userRole = Role.OWNER
    )
}

@PreviewLightDark
@Composable
fun Preview_ActiveSessionTab_NoSession_Owner() = KluvsTheme {
    ActiveSessionTab(
        modifier = Modifier.background(color = KluvsTheme.colors.background).fillMaxSize(),
        sessionDetails = null,
        userRole = Role.OWNER,
    )
}

@PreviewLightDark
@Composable
fun Preview_ActiveSessionTab_NoSession_Member() = KluvsTheme {
    ActiveSessionTab(
        modifier = Modifier.background(color = KluvsTheme.colors.background).fillMaxSize(),
        sessionDetails = null,
        userRole = Role.MEMBER,
    )
}

@PreviewLightDark
@Composable
fun Preview_ActiveSessionTab_NoDiscussions_Admin() = KluvsTheme {
    ActiveSessionTab(
        modifier = Modifier
            .background(color = KluvsTheme.colors.background)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        sessionDetails = previewSessionWithoutDiscussions(),
        userRole = Role.ADMIN,
        onCreateDiscussion = {},
    )
}

@PreviewLightDark
@Composable
fun Preview_ActiveSessionTab_NoDiscussions_Member() = KluvsTheme {
    ActiveSessionTab(
        modifier = Modifier
            .background(color = KluvsTheme.colors.background)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        sessionDetails = previewSessionWithoutDiscussions(),
        userRole = Role.MEMBER,
    )
}

private fun previewSessionWithoutDiscussions() = ActiveSessionDetails(
    sessionId = "0",
    book = BookInfo(title = "1984", author = "George Orwell", year = "1948", pageCount = null),
    bookId = "b0",
    participants = emptyList(),
    dueDate = "January 1st, 2030",
    rawDueDate = null,
    discussions = emptyList(),
)
