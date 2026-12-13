package com.ivangarzab.kluvs.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ivangarzab.kluvs.BuildConfig
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.avatars.Avatar
import com.ivangarzab.kluvs.designsystem.components.buttons.OutlinedButton
import com.ivangarzab.kluvs.designsystem.components.controls.ToggleControl
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsControlRow
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsGroup
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsRow
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsTrailing
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.settings.presentation.EditableProfile
import com.ivangarzab.kluvs.settings.presentation.NotificationSummary
import com.ivangarzab.kluvs.settings.presentation.SettingsDialog
import com.ivangarzab.kluvs.settings.presentation.SettingsModal
import com.ivangarzab.kluvs.settings.presentation.SettingsSheet
import com.ivangarzab.kluvs.settings.presentation.SettingsState
import com.ivangarzab.kluvs.settings.presentation.SettingsViewModel
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import com.ivangarzab.kluvs.ui.utils.readAndCompressAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** System sits in the middle, between the two fixed choices. */
private val THEME_OPTIONS = listOf(ThemePreference.DARK, ThemePreference.SYSTEM, ThemePreference.LIGHT)

@Composable
fun SettingsScreen(
    userId: String,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val activeModal by viewModel.activeModal.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val openLink = rememberCustomTabLauncher()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch(Dispatchers.IO) {
            readAndCompressAvatar(context.contentResolver, uri)
                .onSuccess(viewModel::uploadAvatar)
                .onFailure { viewModel.onAvatarPickFailed(it.message) }
        }
    }

    LaunchedEffect(userId) { viewModel.loadProfile(userId) }

    // Back from the Notifications or Account page, or from the system settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshSummaries() }

    ScreenEffectHost(viewModel.screenEffects)

    SettingsScreenContent(
        state = state,
        onNavigateBack = viewModel::onBackClicked,
        onOpenModal = viewModel::onOpenModal,
        onNotificationsClick = viewModel::onNotificationsClicked,
        onThemeSelected = viewModel::onThemeSelected,
        onAccountClick = viewModel::onAccountClicked,
        onOpenLink = openLink,
    )

    SettingsModalHost(
        modal = activeModal,
        state = state,
        viewModel = viewModel,
        onChangePhoto = {
            imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
    )
}

@Composable
fun SettingsScreenContent(
    state: SettingsState,
    onNavigateBack: () -> Unit,
    onOpenModal: (SettingsModal) -> Unit,
    onNotificationsClick: () -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    onAccountClick: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(header = stringResource(R.string.settings_title), onNavigateBack = onNavigateBack)
        },
    ) { paddingValues ->
        val profile = state.profile
        if (profile == null && state.isLoading) {
            LoadingScreen()
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            if (profile != null) {
                SettingsGroup {
                    ProfileRow(
                        profile = profile,
                        isUploadingAvatar = state.isUploadingAvatar,
                        onClick = { onOpenModal(SettingsSheet.EditProfile) },
                    )
                }
            }

            SettingsGroup(heading = stringResource(R.string.notifications_title)) {
                SettingsRow(
                    label = stringResource(R.string.settings_push_notifications),
                    onClick = onNotificationsClick,
                    trailing = state.notificationSummary
                        ?.let { SettingsTrailing.Value(it.label()) }
                        ?: SettingsTrailing.Chevron,
                )
            }

            SettingsGroup(heading = stringResource(R.string.settings_appearance)) {
                val themeLabels = THEME_OPTIONS.associateWith { stringResource(it.labelRes()) }
                SettingsControlRow(label = stringResource(R.string.settings_theme)) {
                    ToggleControl(
                        options = THEME_OPTIONS,
                        modifier = Modifier.width(IntrinsicSize.Max),
                        selected = state.theme,
                        onSelect = onThemeSelected,
                        label = { themeLabels.getValue(it) },
                    )
                }
            }

            SettingsGroup(heading = stringResource(R.string.account_title)) {
                SettingsRow(
                    label = state.accountEmail.orEmpty(),
                    caption = state.signInMethods.joinedLabels().takeIf { it.isNotEmpty() },
                    onClick = onAccountClick,
                    trailing = SettingsTrailing.Chevron,
                )
            }

            SettingsGroup(heading = stringResource(R.string.about_title)) {
                SettingsRow(
                    label = stringResource(R.string.help_faq),
                    onClick = { onOpenLink(FAQ_URL) },
                    trailing = SettingsTrailing.ExternalLink,
                )
                SettingsRow(
                    label = stringResource(R.string.credits_title),
                    onClick = { onOpenModal(SettingsSheet.Credits) },
                )
            }

            SettingsGroup(heading = stringResource(R.string.legal_title)) {
                SettingsRow(
                    label = stringResource(R.string.privacy_policy),
                    onClick = { onOpenLink(PRIVACY_POLICY_URL) },
                    trailing = SettingsTrailing.ExternalLink,
                )
                SettingsRow(
                    label = stringResource(R.string.terms_of_use),
                    onClick = { onOpenLink(TERMS_OF_USE_URL) },
                    trailing = SettingsTrailing.ExternalLink,
                )
                SettingsRow(
                    label = stringResource(R.string.data_deletion),
                    caption = stringResource(R.string.settings_data_deletion_caption),
                    onClick = { onOpenLink(DATA_DELETION_URL) },
                    trailing = SettingsTrailing.ExternalLink,
                )
            }

            Column {
                Spacer(Modifier.height(8.dp)) // spacing.8 above Sign Out, with the 24 group gap
                OutlinedButton(
                    text = stringResource(R.string.sign_out),
                    icon = IconType.SignOut,
                    onClick = { onOpenModal(SettingsDialog.SignOut) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.version_x, BuildConfig.VERSION_NAME),
                    style = KluvsTheme.typography.mono,
                    color = KluvsTheme.colors.contentMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ProfileRow(profile: EditableProfile, isUploadingAvatar: Boolean, onClick: () -> Unit) {
    SettingsRow(
        label = profile.name,
        caption = "@${profile.handle}",
        onClick = onClick,
        leading = {
            Avatar(
                name = profile.name,
                avatarUrl = profile.avatarUrl,
                size = 40.dp,
                memberId = profile.memberId,
                isOwn = true,
                isLoading = isUploadingAvatar,
            )
        },
        trailing = SettingsTrailing.Value(stringResource(R.string.settings_edit)),
    )
}

@PreviewLightDark
@Composable
private fun Preview_SettingsScreen() = KluvsTheme {
    var state by remember {
        mutableStateOf(
            SettingsState(
                isLoading = false,
                profile = EditableProfile(memberId = "1", name = "Alice", handle = "alice-reads"),
                notificationSummary = NotificationSummary.SomeOn(3),
                accountEmail = "alice@example.com",
                signInMethods = listOf(AuthProvider.EMAIL, AuthProvider.GOOGLE, AuthProvider.DISCORD),
            )
        )
    }
    SettingsScreenContent(
        state = state,
        onNavigateBack = {},
        onOpenModal = {},
        onNotificationsClick = {},
        onThemeSelected = { state = state.copy(theme = it) },
        onAccountClick = {},
        onOpenLink = {},
    )
}
