package com.ivangarzab.kluvs.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.appbars.TopAppBar
import com.ivangarzab.kluvs.designsystem.components.buttons.OutlinedButton
import com.ivangarzab.kluvs.designsystem.components.buttons.TextButton
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsControlRow
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsGroup
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsLeadingIcon
import com.ivangarzab.kluvs.designsystem.components.settings.SettingsRow
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.providerDiscordBg
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsDialog
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsModal
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsSheet
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsState
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsViewModel
import com.ivangarzab.kluvs.ui.OAuthCallbackHandler
import com.ivangarzab.kluvs.ui.components.LoadingScreen
import com.ivangarzab.kluvs.ui.components.ScreenEffectHost
import org.koin.compose.viewmodel.koinViewModel

/** Android has no Sign in with Apple, so it hides the Apple row. */
private val ANDROID_SIGN_IN_METHODS = listOf(AuthProvider.EMAIL, AuthProvider.GOOGLE, AuthProvider.DISCORD)

@Composable
fun AccountSettingsScreen(
    userId: String,
    viewModel: AccountSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val activeModal by viewModel.activeModal.collectAsState()

    LaunchedEffect(userId) { viewModel.load(userId) }

    // Back from the browser after linking Google or Discord
    LaunchedEffect(Unit) {
        OAuthCallbackHandler.callbacks.collect(viewModel::onOAuthCallback)
    }

    ScreenEffectHost(viewModel.screenEffects)

    AccountSettingsScreenContent(
        state = state,
        onNavigateBack = viewModel::onBackClicked,
        onLinkClick = viewModel::onLinkClicked,
        onOpenModal = viewModel::onOpenModal,
    )

    AccountSettingsModalHost(modal = activeModal, state = state, viewModel = viewModel)
}

@Composable
fun AccountSettingsScreenContent(
    state: AccountSettingsState,
    onNavigateBack: () -> Unit,
    onLinkClick: (AuthProvider) -> Unit,
    onOpenModal: (AccountSettingsModal) -> Unit,
) {
    // Deletion is irreversible once sent: swallow back presses so the user can't leave
    // mid-request and end up back in the app with a deleted account.
    if (state.isDeletingAccount) {
        BackHandler {}
        LoadingScreen()
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(header = stringResource(R.string.account_title), onNavigateBack = onNavigateBack)
        },
    ) { paddingValues ->
        if (state.isLoading) {
            LoadingScreen()
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                SettingsGroup(
                    heading = stringResource(R.string.account_sign_in_methods),
                    note = stringResource(R.string.account_sign_in_methods_note),
                ) {
                    // Email shows only once the account has it: there's no adding a password yet
                    ANDROID_SIGN_IN_METHODS
                        .filter { it != AuthProvider.EMAIL || state.hasPassword }
                        .forEach { provider ->
                            SignInMethodRow(
                                provider = provider,
                                state = state,
                                onLink = { onLinkClick(provider) },
                                onUnlink = { onOpenModal(AccountSettingsDialog.Unlink(provider)) },
                            )
                        }
                }

                if (state.hasPassword) {
                    SettingsGroup {
                        SettingsRow(
                            label = stringResource(R.string.change_password),
                            onClick = { onOpenModal(AccountSettingsSheet.Password) },
                        )
                    }
                }
            }
            // Anchored to the bottom, apart from everything else
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(
                    text = stringResource(R.string.delete_account),
                    onClick = { onOpenModal(AccountSettingsDialog.DeleteAccount) },
                    destructive = true,
                )
            }
        }
    }
}

@Composable
private fun SignInMethodRow(
    provider: AuthProvider,
    state: AccountSettingsState,
    onLink: () -> Unit,
    onUnlink: () -> Unit,
) {
    val identity = state.identity(provider)
    val caption = when {
        identity != null -> identity.detail ?: state.email.takeIf { provider == AuthProvider.EMAIL }
        provider == AuthProvider.DISCORD -> stringResource(R.string.account_discord_not_linked)
        else -> stringResource(R.string.account_not_linked)
    }
    SettingsControlRow(
        label = stringResource(provider.labelRes()),
        caption = caption,
        leading = {
            when (provider) {
                AuthProvider.DISCORD -> SettingsLeadingIcon(provider.icon(), tint = providerDiscordBg)
                AuthProvider.GOOGLE -> SettingsLeadingIcon(provider.icon(), tint = null)
                else -> SettingsLeadingIcon(provider.icon())
            }
        },
    ) {
        when {
            state.busyProvider == provider -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = KluvsTheme.colors.contentMuted,
            )
            identity == null ->
                OutlinedButton(text = stringResource(R.string.account_link), onClick = onLink, enabled = state.busyProvider == null)
            state.canUnlink(identity) ->
                TextButton(text = stringResource(R.string.account_unlink), onClick = onUnlink)
            else -> Unit
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_AccountSettingsScreen() = KluvsTheme {
    var state by remember {
        mutableStateOf(
            AccountSettingsState(
                isLoading = false,
                email = "alice@example.com",
                identities = listOf(LinkedIdentity("1", AuthProvider.GOOGLE, "alice@gmail.com")),
            )
        )
    }
    AccountSettingsScreenContent(
        state = state,
        onNavigateBack = {},
        onLinkClick = { provider ->
            state = state.copy(identities = state.identities + LinkedIdentity(provider.name, provider, "alice"))
        },
        onOpenModal = { modal ->
            if (modal is AccountSettingsDialog.Unlink) {
                state = state.copy(identities = state.identities.filterNot { it.provider == modal.provider })
            }
        },
    )
}
