package com.ivangarzab.kluvs.ui.join

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.EmptyState
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.avatars.FillAvatarStack
import com.ivangarzab.kluvs.designsystem.components.bookcover.BookCoverPlaceholder
import com.ivangarzab.kluvs.designsystem.components.buttons.PrimaryButton
import com.ivangarzab.kluvs.designsystem.components.buttons.SecondaryButton
import com.ivangarzab.kluvs.designsystem.components.buttons.TextButton
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.components.illustrations.IllustrationType
import com.ivangarzab.kluvs.designsystem.components.loading.LoadingSpinner
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.feature
import com.ivangarzab.kluvs.join.presentation.InvitationStatus
import com.ivangarzab.kluvs.join.presentation.JoinPhase
import com.ivangarzab.kluvs.join.presentation.JoinState
import com.ivangarzab.kluvs.join.presentation.JoinViewModel
import com.ivangarzab.kluvs.join.presentation.NextDiscussionInfo
import com.ivangarzab.kluvs.model.InviteBook
import com.ivangarzab.kluvs.model.InvitePreview
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import com.ivangarzab.kluvs.ui.components.resolve
import kotlinx.datetime.LocalDateTime
import org.koin.compose.viewmodel.koinViewModel

// design-system tokens.json § spacing (no spacing tokens in KluvsTheme yet)
private val Gutter = 20.dp // spacing.5
private val NameToRow = 24.dp // spacing.6
private val RowToCount = 12.dp // spacing.3
private val CountToCard = 32.dp // spacing.8

// design-system tokens.json § screen.join.code-icon
private val CodeIconSize = 16.dp

// design-system/docs/book-cover.md § Cover Slot, md
private val CoverWidthMd = 80.dp

/**
 * Join screen (design-system/docs/screens/join.md), the first screen of the Join flow. It's
 * presented from an invite App Link with [initialToken] (the code phase is skipped and the club
 * previews right away), and from "Join with a code" on the Clubs list with an empty code field.
 * Joining closes the flow and opens the club in the Clubs tab; its outcome shows as a snackbar.
 */
@Composable
fun JoinScreen(
    modifier: Modifier = Modifier,
    initialToken: String? = null,
    viewModel: JoinViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()

    // Only the first call counts in the ViewModel, so recomposition and rotation are safe
    LaunchedEffect(viewModel) { viewModel.onStart(initialToken) }

    ScreenEffectHost(viewModel.screenEffects)

    JoinScreenContent(
        modifier = modifier,
        state = state,
        onNavigateBack = viewModel::onBackClicked,
        onCodeChanged = viewModel::onCodeChanged,
        onChangeCode = viewModel::onChangeCode,
        onRetry = viewModel::onRetry,
        onTryAnotherCode = viewModel::onTryAnotherCode,
        onJoinClicked = viewModel::onJoinClicked,
    )
}

@Composable
private fun JoinScreenContent(
    state: JoinState,
    onNavigateBack: () -> Unit,
    onCodeChanged: (String) -> Unit,
    onChangeCode: () -> Unit,
    onRetry: () -> Unit,
    onTryAnotherCode: () -> Unit,
    onJoinClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
            header = stringResource(R.string.join_title),
            onNavigateBack = onNavigateBack,
        )

        if (state.invitation is InvitationStatus.Invalid) {
            EmptyState(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                heading = stringResource(R.string.join_invalid_heading),
                body = stringResource(R.string.join_invalid_body),
                illustration = IllustrationType.INVITE_INVALID,
                action = { SecondaryButton(text = stringResource(R.string.join_try_another_code), onClick = onTryAnotherCode) },
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Gutter)
        ) {
            when {
                state.showsCodeField -> InputField(
                    modifier = Modifier.padding(top = 8.dp),
                    label = stringResource(R.string.join_code_label),
                    value = state.codeInput,
                    onValueChange = onCodeChanged,
                    placeholder = stringResource(R.string.join_code_placeholder),
                    helperText = stringResource(R.string.join_code_hint),
                    error = state.codeError?.resolve(),
                    enabled = state.isCodeFieldEnabled,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                )

                state.showsCodeLine -> CodeLine(code = state.shortCode.orEmpty(), onChange = onChangeCode)

                // Joining hides "Change": keep the line's space so the invitation doesn't jump
                state.phase == JoinPhase.INVITATION && !state.openedFromLink && state.isJoining ->
                    Spacer(modifier = Modifier.height(CodeLineHeight))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                when (val invitation = state.invitation) {
                    InvitationStatus.Idle, InvitationStatus.Invalid -> Unit
                    InvitationStatus.Loading -> LoadingSpinner()
                    is InvitationStatus.Loaded -> Invitation(invitation)
                    InvitationStatus.CouldNotLoad -> EmptyState(
                        modifier = Modifier.fillMaxWidth(),
                        isInline = true,
                        heading = stringResource(R.string.join_unreachable_heading),
                        body = stringResource(R.string.join_unreachable_body),
                        illustration = IllustrationType.CONNECTION_ERROR,
                        action = { SecondaryButton(text = stringResource(R.string.button_retry), onClick = onRetry) },
                    )
                }
            }
        }

        if (state.showsJoin) {
            PrimaryButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Gutter, end = Gutter, top = 12.dp, bottom = 16.dp),
                text = stringResource(if (state.isJoining) R.string.join_in_progress else R.string.join_action),
                onClick = onJoinClicked,
                enabled = state.canJoin,
            )
        }
    }
}

private val CodeLineHeight = 40.dp

/** Phase 2's collapsed code: `ic_link`, the code shortened in the middle, and "Change". */
@Composable
private fun CodeLine(code: String, onChange: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(CodeLineHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            type = IconType.Link,
            contentDescription = null,
            tint = KluvsTheme.colors.contentMuted,
            modifier = Modifier.size(CodeIconSize),
        )
        Text(
            modifier = Modifier.weight(1f),
            text = code,
            style = KluvsTheme.typography.mono,
            color = KluvsTheme.colors.contentMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(text = stringResource(R.string.button_change), onClick = onChange)
    }
}

/** "You're invited to", the club's name, the member row, the count line and the current read. */
@Composable
private fun Invitation(invitation: InvitationStatus.Loaded) {
    val preview = invitation.preview
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.join_invited_to).uppercase(),
            style = KluvsTheme.typography.eyebrow,
            color = KluvsTheme.colors.contentMuted,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = preview.name,
            style = KluvsTheme.typography.headline.medium,
            color = KluvsTheme.colors.content,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(NameToRow))
        FillAvatarStack(initials = preview.memberInitials, total = preview.memberCount)
        Spacer(modifier = Modifier.height(RowToCount))
        Text(
            text = preview.countLine(),
            style = KluvsTheme.typography.caption,
            color = KluvsTheme.colors.contentMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(CountToCard))
        val book = preview.currentBook
        if (book != null) {
            NowReadingCard(book = book, nextDiscussion = invitation.nextDiscussion)
        } else {
            BetweenBooksCard()
        }
    }
}

/** Standard Card (design-system/docs/cards.md). */
@Composable
private fun StandardCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KluvsTheme.colors.card)
    ) {
        content()
    }
}

@Composable
private fun NowReadingCard(book: InviteBook, nextDiscussion: NextDiscussionInfo?) {
    StandardCard {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Book Cover md, no Corner: the viewer hasn't read it with Kluvs yet
            SubcomposeAsyncImage(
                model = book.imageUrl,
                contentDescription = book.title,
                modifier = Modifier
                    .width(CoverWidthMd)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(4.dp)), // radius.sm
                contentScale = ContentScale.Crop,
                loading = { BookCoverPlaceholder(modifier = Modifier.fillMaxWidth()) },
                error = { BookCoverPlaceholder(modifier = Modifier.fillMaxWidth()) }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.join_now_reading).uppercase(),
                    style = KluvsTheme.typography.eyebrow,
                    color = KluvsTheme.colors.contentMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = book.title,
                    style = KluvsTheme.typography.title.medium.feature(),
                    color = KluvsTheme.colors.content,
                )
                book.author?.let { author ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = author,
                        style = KluvsTheme.typography.caption,
                        color = KluvsTheme.colors.contentMuted,
                    )
                }
                if (nextDiscussion != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = KluvsTheme.colors.divider)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            type = IconType.Schedule,
                            contentDescription = null,
                            tint = KluvsTheme.colors.contentMuted,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp),
                        )
                        Column {
                            Text(
                                text = nextDiscussion.whenText(),
                                style = KluvsTheme.typography.label,
                                color = KluvsTheme.colors.content,
                            )
                            Text(
                                text = nextDiscussion.hintText(),
                                style = KluvsTheme.typography.caption,
                                color = KluvsTheme.colors.contentMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BetweenBooksCard() {
    StandardCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.join_between_books_heading),
                style = KluvsTheme.typography.title.medium.feature(),
                color = KluvsTheme.colors.content,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.join_between_books_body),
                style = KluvsTheme.typography.caption,
                color = KluvsTheme.colors.contentMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// --- Previews ---

private val previewDiscussionAt = LocalDateTime(2026, 12, 10, 19, 0)

private val previewClub = InvitePreview(
    id = "club-1",
    name = "Book Lovers",
    memberCount = 6,
    memberInitials = listOf("MR", "DO", "AS", "BC", "JL", "PK"),
    currentBook = InviteBook(title = "The Remains of the Day", author = "Kazuo Ishiguro", imageUrl = null),
    nextDiscussionAt = previewDiscussionAt,
    foundedYear = 2024,
)

private fun loaded(preview: InvitePreview) = InvitationStatus.Loaded(
    preview = preview,
    nextDiscussion = NextDiscussionInfo(daysAway = 5, date = LocalDateTime(2026, 12, 10, 19, 0))
        .takeIf { preview.currentBook != null && preview.nextDiscussionAt != null },
)

/** [JoinScreenContent] over interactive local state, standing in for the ViewModel. */
@Composable
private fun JoinScreenPreview(initial: JoinState) = KluvsTheme {
    var state by remember { mutableStateOf(initial) }
    JoinScreenContent(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        state = state,
        onNavigateBack = { state = initial },
        onCodeChanged = { state = state.copy(codeInput = it, codeError = null) },
        onChangeCode = {
            state = state.copy(phase = JoinPhase.CODE_ENTRY, codeInput = state.token.orEmpty(), token = null,
                invitation = InvitationStatus.Idle)
        },
        onRetry = { state = state.copy(invitation = loaded(previewClub)) },
        onTryAnotherCode = { state = JoinState() },
        onJoinClicked = { state = state.copy(isJoining = !state.isJoining) },
    )
}

private const val PREVIEW_TOKEN = "152b059d-822b-4450-b402-9b798f6c7652"

@PreviewLightDark
@Composable
private fun Preview_JoinScreen_CodeEntry() = JoinScreenPreview(JoinState())

@PreviewLightDark
@Composable
private fun Preview_JoinScreen_CodeError() = JoinScreenPreview(
    JoinState(codeInput = "not a code!", codeError = UiText.Res(TextKey.InvalidInviteCode))
)

@PreviewLightDark
@Composable
private fun Preview_JoinScreen_Loaded() = JoinScreenPreview(
    JoinState(phase = JoinPhase.INVITATION, token = PREVIEW_TOKEN, invitation = loaded(previewClub))
)

@PreviewLightDark
@Composable
private fun Preview_JoinScreen_BetweenBooks() = JoinScreenPreview(
    JoinState(
        phase = JoinPhase.INVITATION,
        token = PREVIEW_TOKEN,
        invitation = loaded(
            previewClub.copy(
                name = "The Long Weekend Readers",
                memberCount = 42,
                memberInitials = listOf("MR", "DO", "AS", "BC", "JL", "PK", "TW", "EV", "GH", "NO", "QS", "UV"),
                currentBook = null,
                nextDiscussionAt = null,
                foundedYear = null,
            )
        ),
    )
)

@PreviewLightDark
@Composable
private fun Preview_JoinScreen_Invalid() = JoinScreenPreview(
    JoinState(phase = JoinPhase.INVITATION, token = PREVIEW_TOKEN, invitation = InvitationStatus.Invalid)
)

@PreviewLightDark
@Composable
private fun Preview_JoinScreen_CouldNotLoad() = JoinScreenPreview(
    JoinState(phase = JoinPhase.INVITATION, token = PREVIEW_TOKEN, invitation = InvitationStatus.CouldNotLoad)
)
