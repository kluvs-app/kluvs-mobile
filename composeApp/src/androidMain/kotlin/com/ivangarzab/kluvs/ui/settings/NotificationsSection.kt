package com.ivangarzab.kluvs.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.controls.SwitchRow
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.model.NotificationPreferences
import com.ivangarzab.kluvs.settings.presentation.NotificationToggle
import com.ivangarzab.kluvs.settings.presentation.isEnabled
import com.ivangarzab.kluvs.settings.presentation.withToggle

/**
 * The Notifications section of Settings: one switch per [NotificationToggle], in its order, and,
 * when the system permission is denied, a line saying so with a link to the system settings.
 */
@Composable
fun NotificationsSection(
    preferences: NotificationPreferences?,
    error: String?,
    isPermissionDenied: Boolean,
    onToggleChanged: (NotificationToggle, Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            text = stringResource(R.string.notifications_title).uppercase(),
            style = KluvsTheme.typography.eyebrow,
            color = KluvsTheme.colors.contentMuted
        )

        Spacer(modifier = Modifier.padding(vertical = 8.dp))

        if (isPermissionDenied) {
            Text(
                text = stringResource(R.string.notifications_turned_off),
                style = KluvsTheme.typography.body.medium,
                color = KluvsTheme.colors.contentMuted,
            )
            Text(
                text = stringResource(R.string.notifications_open_system_settings),
                style = KluvsTheme.typography.body.large,
                color = KluvsTheme.colors.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSystemSettings)
                    .padding(vertical = 12.dp),
            )
            HorizontalDivider(color = KluvsTheme.colors.divider)
        }

        when {
            preferences != null -> NotificationToggle.entries.forEach { toggle ->
                SwitchRow(
                    label = stringResource(toggle.labelRes()),
                    checked = preferences.isEnabled(toggle),
                    onCheckedChange = { enabled -> onToggleChanged(toggle, enabled) },
                )
                HorizontalDivider(color = KluvsTheme.colors.divider)
            }
            error != null -> Text(
                text = error,
                style = KluvsTheme.typography.body.medium,
                color = KluvsTheme.colors.danger,
            )
        }
    }
}

private fun NotificationToggle.labelRes(): Int = when (this) {
    NotificationToggle.DISCUSSION_REMINDERS -> R.string.notifications_discussion_reminders
    NotificationToggle.NEW_DISCUSSIONS -> R.string.notifications_new_discussions
    NotificationToggle.SESSION_STARTED -> R.string.notifications_session_started
    NotificationToggle.NEW_MEMBERS -> R.string.notifications_new_members
}

@PreviewLightDark
@Composable
fun Preview_NotificationsSection() = KluvsTheme {
    var preferences by remember {
        mutableStateOf(
            NotificationPreferences(
                discussionReminders = true,
                newDiscussion = true,
                sessionStarted = false,
                memberJoined = false
            )
        )
    }
    var isPermissionDenied by remember { mutableStateOf(true) }
    NotificationsSection(
        preferences = preferences,
        error = null,
        isPermissionDenied = isPermissionDenied,
        onToggleChanged = { toggle, enabled -> preferences = preferences.withToggle(toggle, enabled) },
        onOpenSystemSettings = { isPermissionDenied = false },
    )
}
