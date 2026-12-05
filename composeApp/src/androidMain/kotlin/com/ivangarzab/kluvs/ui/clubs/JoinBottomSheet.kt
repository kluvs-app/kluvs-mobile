package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.loading.LoadingSpinner
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheetFooter
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.model.ClubPreview
import com.ivangarzab.kluvs.presentation.join.JoinFormState

/**
 * Bottom sheet for joining a club by invite code — the DS "fielded flow" home for what used
 * to be a full-screen navigation (see [com.ivangarzab.kluvs.ui.join.JoinScreen]'s doc comment
 * for why that screen still exists separately). Stateless: the Clubs list's ViewModel owns the
 * [form] (preview a code, then join), shared with the full Join screen as [JoinFormState]. Only
 * handles the signed-in path, since it's reachable only from the authenticated Clubs tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinBottomSheet(
    form: JoinFormState,
    onTokenChanged: (String) -> Unit,
    onPreviewInvite: () -> Unit,
    onJoinClicked: () -> Unit,
    onDismiss: () -> Unit,
) {
    val hasPreview = form.preview != null

    BottomSheet(
        header = "Join with a Code",
        onDismiss = onDismiss,
        footer = {
            BottomSheetFooter(
                actionLabel = when {
                    !hasPreview -> "Preview"
                    form.isJoining -> "Joining..."
                    else -> "Join"
                },
                onAction = if (hasPreview) onJoinClicked else onPreviewInvite,
                onCancel = onDismiss,
                actionEnabled = if (hasPreview) form.canJoin else form.canPreview,
            )
        },
    ) {
        JoinFormFields(form = form, onTokenChanged = onTokenChanged)
    }
}

@Composable
private fun JoinFormFields(
    form: JoinFormState,
    onTokenChanged: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        InputField(
            value = form.tokenInput,
            onValueChange = onTokenChanged,
            label = "Invite code",
            modifier = Modifier.fillMaxWidth(),
        )

        if (form.isLoadingPreview) {
            LoadingSpinner()
        }

        form.previewError?.let { error ->
            Text(
                text = error,
                style = KluvsTheme.typography.body.medium,
                color = KluvsTheme.colors.danger
            )
        }

        form.preview?.let { preview ->
            Text(
                text = preview.name,
                style = KluvsTheme.typography.headline.small,
                color = KluvsTheme.colors.content
            )
        }

        form.joinError?.let { error ->
            Text(
                text = error,
                style = KluvsTheme.typography.body.medium,
                color = KluvsTheme.colors.danger
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_JoinFormFields_Initial() = KluvsTheme {
    var form by remember { mutableStateOf(JoinFormState()) }
    JoinFormFields(form = form, onTokenChanged = { form = form.withTokenInput(it) })
}

@PreviewLightDark
@Composable
private fun Preview_JoinFormFields_WithPreview() = KluvsTheme {
    var form by remember {
        mutableStateOf(
            JoinFormState(
                tokenInput = "abc123",
                preview = ClubPreview(id = "club-1", name = "Weird Fiction Club")
            )
        )
    }
    JoinFormFields(form = form, onTokenChanged = { form = form.withTokenInput(it) })
}
