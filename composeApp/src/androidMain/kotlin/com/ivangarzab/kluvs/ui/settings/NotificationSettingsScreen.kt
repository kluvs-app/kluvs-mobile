package com.ivangarzab.kluvs.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsGroup
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsNotice
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsSwitchRow
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.NotificationPreferences
import com.ivangarzab.kluvs.push.rememberNotificationPermissionRequest
import com.ivangarzab.kluvs.settings.presentation.NotificationNotice
import com.ivangarzab.kluvs.settings.presentation.NotificationSettingsState
import com.ivangarzab.kluvs.settings.presentation.NotificationSettingsViewModel
import com.ivangarzab.kluvs.settings.presentation.NotificationToggle
import com.ivangarzab.kluvs.settings.presentation.NotificationToggleGroup
import com.ivangarzab.kluvs.settings.presentation.isEnabled
import com.ivangarzab.kluvs.settings.presentation.visibleNotificationToggles
import com.ivangarzab.kluvs.settings.presentation.withToggle
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NotificationSettingsScreen(
    userId: String,
    viewModel: NotificationSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val requestPermission = rememberNotificationPermissionRequest(viewModel::onNotificationPermissionAnswered)

    LaunchedEffect(userId) { viewModel.load(userId) }

    // The notice goes away by itself once the condition clears, e.g. back from the system settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermission() }

    ScreenEffectHost(viewModel.screenEffects)

    NotificationSettingsScreenContent(
        state = state,
        onNavigateBack = viewModel::onBackClicked,
        onNoticeAction = { notice ->
            when (notice) {
                NotificationNotice.BLOCKED -> viewModel.onOpenNotificationSettings()
                NotificationNotice.NOT_ASKED -> requestPermission()
            }
        },
        onToggleChanged = viewModel::onNotificationToggleChanged,
    )
}

@Composable
fun NotificationSettingsScreenContent(
    state: NotificationSettingsState,
    onNavigateBack: () -> Unit,
    onNoticeAction: (NotificationNotice) -> Unit,
    onToggleChanged: (NotificationToggle, Boolean) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(header = stringResource(R.string.notifications_title), onNavigateBack = onNavigateBack)
        },
    ) { paddingValues ->
        val preferences = state.preferences
        if (preferences == null && state.isLoading) {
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
            state.notice?.let { notice -> Notice(notice) { onNoticeAction(notice) } }

            if (preferences == null) {
                state.error?.let {
                    Text(text = it, style = KluvsTheme.typography.caption, color = KluvsTheme.colors.danger)
                }
                return@Column
            }

            val toggles = visibleNotificationToggles(state.managesAnyClub)
            NotificationToggleGroup.entries.forEach { group ->
                SettingsGroup(
                    heading = stringResource(group.headingRes()),
                    note = if (group == NotificationToggleGroup.CLUBS) stringResource(R.string.notifications_clubs_note) else null,
                ) {
                    toggles.filter { it.group == group }.forEach { toggle ->
                        SettingsSwitchRow(
                            label = stringResource(toggle.labelRes()),
                            caption = stringResource(toggle.captionRes()),
                            checked = preferences.isEnabled(toggle),
                            onCheckedChange = { onToggleChanged(toggle, it) },
                            enabled = state.areTogglesEnabled,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Notice(notice: NotificationNotice, onAction: () -> Unit) {
    when (notice) {
        NotificationNotice.BLOCKED -> SettingsNotice(
            title = stringResource(R.string.notifications_blocked_title),
            body = stringResource(R.string.notifications_blocked_body),
            actionLabel = stringResource(R.string.notifications_blocked_action),
            onAction = onAction,
        )
        NotificationNotice.NOT_ASKED -> SettingsNotice(
            title = stringResource(R.string.notifications_not_asked_title),
            body = stringResource(R.string.notifications_not_asked_body),
            actionLabel = stringResource(R.string.notifications_not_asked_action),
            onAction = onAction,
        )
    }
}

private fun NotificationToggleGroup.headingRes(): Int = when (this) {
    NotificationToggleGroup.DISCUSSIONS -> R.string.notifications_group_discussions
    NotificationToggleGroup.CLUBS -> R.string.notifications_group_clubs
}

@PreviewLightDark
@Composable
private fun Preview_NotificationSettingsScreen() = KluvsTheme {
    var state by remember {
        mutableStateOf(
            NotificationSettingsState(
                isLoading = false,
                preferences = NotificationPreferences(),
                permission = NotificationPermission.DENIED,
                managesAnyClub = true,
            )
        )
    }
    NotificationSettingsScreenContent(
        state = state,
        onNavigateBack = {},
        onNoticeAction = { state = state.copy(permission = NotificationPermission.GRANTED) },
        onToggleChanged = { toggle, enabled ->
            state = state.copy(preferences = state.preferences?.withToggle(toggle, enabled))
        },
    )
}
