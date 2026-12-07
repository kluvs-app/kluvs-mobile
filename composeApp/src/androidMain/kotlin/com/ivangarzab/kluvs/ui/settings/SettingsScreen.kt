package com.ivangarzab.kluvs.ui.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.settings.presentation.EditableProfile
import com.ivangarzab.kluvs.settings.presentation.NotificationToggle
import com.ivangarzab.kluvs.settings.presentation.SettingsDialog
import com.ivangarzab.kluvs.settings.presentation.SettingsModal
import com.ivangarzab.kluvs.settings.presentation.SettingsSheet
import com.ivangarzab.kluvs.settings.presentation.SettingsState
import com.ivangarzab.kluvs.settings.presentation.SettingsViewModel
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import com.ivangarzab.kluvs.ui.utils.readAndCompressAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    userId: String,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val activeModal by viewModel.activeModal.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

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

    LaunchedEffect(userId) {
        viewModel.loadProfile(userId)
        viewModel.loadNotificationPreferences()
    }

    // Coming back from the system notification settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshNotificationPermission()
    }

    ScreenEffectHost(viewModel.screenEffects)

    SettingsScreenContent(
        state = state,
        onNavigateBack = viewModel::onBackClicked,
        onNameChanged = viewModel::onNameChanged,
        onHandleChanged = viewModel::onHandleChanged,
        onSaveProfile = viewModel::onSaveProfile,
        onAvatarClick = {
            imagePickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onOpenModal = viewModel::onOpenModal,
        onNotificationToggleChanged = viewModel::onNotificationToggleChanged,
        onOpenNotificationSettings = viewModel::onOpenNotificationSettings,
    )

    SettingsModalHost(modal = activeModal, state = state, viewModel = viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    state: SettingsState,
    onNavigateBack: () -> Unit = {},
    onNameChanged: (String) -> Unit = {},
    onHandleChanged: (String) -> Unit = {},
    onSaveProfile: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
    onOpenModal: (SettingsModal) -> Unit = {},
    onNotificationToggleChanged: (NotificationToggle, Boolean) -> Unit = { _, _ -> },
    onOpenNotificationSettings: () -> Unit = {},
) {
    val context = LocalContext.current

    // Deletion is irreversible once sent — swallow back presses so the user can't leave
    // Settings mid-request and end up back in the app with a deleted account.
    if (state.isDeletingAccount) {
        BackHandler {}
        LoadingScreen()
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                header = stringResource(R.string.settings_title),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            EditProfileSection(
                avatarUrl = state.profile?.avatarUrl,
                name = state.editedName,
                isUploadingAvatar = state.isUploadingAvatar,
                onAvatarClick = onAvatarClick,
                editedName = state.editedName,
                editedHandle = state.editedHandle,
                handleError = state.handleError,
                hasChanges = state.hasChanges,
                isSaving = state.isSaving,
                saveError = state.saveError,
                onNameChanged = onNameChanged,
                onHandleChanged = onHandleChanged,
                onSaveProfile = onSaveProfile,
            )

            NotificationsSection(
                preferences = state.notificationPreferences,
                error = state.notificationPreferencesError,
                isPermissionDenied = state.isNotificationPermissionDenied,
                onToggleChanged = onNotificationToggleChanged,
                onOpenSystemSettings = onOpenNotificationSettings,
            )

            AccountSection(
                onChangePasswordClick = { onOpenModal(SettingsSheet.ChangePassword) },
                onDeleteAccountClick = { onOpenModal(SettingsDialog.DeleteAccount) },
            )

            LegalSection(context = context)

            AboutSection(context = context, onCreditsClick = { onOpenModal(SettingsSheet.Credits) })
        }
    }
}

@PreviewLightDark
@Composable
fun Preview_SettingsScreen() = KluvsTheme {
    SettingsScreenContent(
        state = SettingsState(
            isLoading = false,
            profile = EditableProfile(memberId = "1", name = "Alice", handle = "alice-reads"),
            editedName = "Alice",
            editedHandle = "alice-reads",
            hasChanges = false,
        )
    )
}

@PreviewLightDark
@Composable
fun Preview_SettingsScreen_WithChanges() = KluvsTheme {
    SettingsScreenContent(
        state = SettingsState(
            isLoading = false,
            profile = EditableProfile(memberId = "1", name = "Alice", handle = "alice-reads"),
            editedName = "Alice Updated",
            editedHandle = "alice-reads",
            hasChanges = true,
        )
    )
}
