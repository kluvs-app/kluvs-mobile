package com.ivangarzab.kluvs.designsystem.components.buttons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * Supporting/secondary action, "muted" emphasis (design-system "Secondary / Outlined",
 * grey variant — see design-system/docs/buttons.md). Named to shadow
 * `androidx.compose.material3.OutlinedButton` deliberately (matches [com.ivangarzab.kluvs.designsystem.components.Icon]'s
 * convention). Use [SecondaryButton] for the copper/active variant of this same role.
 */
@Composable
fun OutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: IconType? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, KluvsTheme.colors.divider),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = KluvsTheme.colors.contentMuted,
            disabledContentColor = KluvsTheme.colors.disabled,
        ),
    ) {
        if (icon != null) {
            Icon(type = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = KluvsTheme.typography.label)
    }
}

@PreviewLightDark
@Composable
private fun Preview_OutlinedButton() = KluvsTheme {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(text = "Join this Read", onClick = {})
        OutlinedButton(text = "Join this Read", onClick = {}, enabled = false)
    }
}
