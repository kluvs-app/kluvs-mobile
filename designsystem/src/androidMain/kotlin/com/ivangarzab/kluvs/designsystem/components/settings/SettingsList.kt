package com.ivangarzab.kluvs.designsystem.components.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.components.buttons.OutlinedButton
import com.ivangarzab.kluvs.designsystem.components.buttons.PrimaryButton
import com.ivangarzab.kluvs.designsystem.components.buttons.TextButton
import com.ivangarzab.kluvs.designsystem.components.controls.Switch
import com.ivangarzab.kluvs.designsystem.components.controls.ToggleControl
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.components.icons.toDrawableRes
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.providerDiscordBg

// Tokens: component.settings-list (design-system/tokens.json, docs/settings-list.md)
private val HeadingGap = 8.dp
private val NoteGap = 8.dp
private val TextInset = 4.dp
private val RowMinHeight = 52.dp
private val RowPaddingH = 16.dp
private val RowPaddingV = 10.dp
private val RowGap = 12.dp
private val LeadingSize = 20.dp
private val DividerInset = 16.dp
private val ChevronSize = 18.dp
private val ExternalSize = 16.dp
private val NoticePadding = 16.dp
private val NoticeIconSize = 20.dp
private val CardShape = RoundedCornerShape(12.dp)

/**
 * A Settings List group: an optional Eyebrow [heading], a card holding the rows of [content],
 * and an optional Caption [note] under it. The card draws the hairline between rows.
 * Space groups 24 apart (`group-gap`).
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    heading: String? = null,
    note: String? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (heading != null) {
            Text(
                text = heading.uppercase(),
                style = KluvsTheme.typography.eyebrow,
                color = KluvsTheme.colors.contentMuted,
                modifier = Modifier
                    .padding(start = TextInset, bottom = HeadingGap)
                    .semantics { heading() },
            )
        }
        SettingsCard(content = content)
        if (note != null) {
            Text(
                text = note,
                style = KluvsTheme.typography.caption,
                color = KluvsTheme.colors.contentMuted,
                modifier = Modifier.padding(start = TextInset, end = TextInset, top = NoteGap),
            )
        }
    }
}

/**
 * A Standard card (`docs/cards.md`; border and shadow on light only) that stacks the rows and
 * draws an inset divider above every row but the first.
 */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val dividerColor = KluvsTheme.colors.divider
    val borderColor = KluvsTheme.colors.cardBorder
    var rowTops by remember { mutableStateOf(emptyList<Int>()) }
    Layout(
        content = content,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (borderColor == Color.Transparent) Modifier else Modifier.shadow(1.dp, CardShape))
            .clip(CardShape)
            .background(KluvsTheme.colors.card)
            .border(1.dp, borderColor, CardShape)
            .drawWithContent {
                drawContent()
                val inset = DividerInset.toPx()
                rowTops.drop(1).forEach { top ->
                    val y = top.toFloat()
                    drawLine(dividerColor, Offset(inset, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
            },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val height = placeables.sumOf { it.height }
        layout(constraints.maxWidth, height) {
            var y = 0
            val tops = ArrayList<Int>(placeables.size)
            placeables.forEach {
                tops += y
                it.placeRelative(0, y)
                y += it.height
            }
            rowTops = tops
        }
    }
}

/** What a [SettingsRow] ends in; the mark says where the row goes. */
sealed interface SettingsTrailing {
    /** Opens a sheet or dialog over the page. */
    data object None : SettingsTrailing
    /** Opens a page in the app. */
    data object Chevron : SettingsTrailing
    /** Opens in the browser. */
    data object ExternalLink : SettingsTrailing
    /** Summarizes the page behind it, before a chevron. */
    data class Value(val text: String) : SettingsTrailing
}

/** A row whose whole surface is the tap target. */
@Composable
fun SettingsRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: SettingsTrailing = SettingsTrailing.None,
    enabled: Boolean = true,
) {
    RowFrame(
        label = label,
        caption = caption,
        leading = leading,
        enabled = enabled,
        modifier = modifier.clickable(
            enabled = enabled,
            role = if (trailing == SettingsTrailing.ExternalLink) null else Role.Button,
            onClickLabel = if (trailing == SettingsTrailing.ExternalLink) stringResource(R.string.ds_settings_opens_in_browser) else null,
            onClick = onClick,
        ),
    ) {
        when (trailing) {
            SettingsTrailing.None -> Unit
            SettingsTrailing.Chevron -> Chevron()
            SettingsTrailing.ExternalLink -> Icon(
                type = IconType.ExternalLink,
                contentDescription = null,
                tint = KluvsTheme.colors.contentMuted,
                modifier = Modifier.size(ExternalSize),
            )
            is SettingsTrailing.Value -> {
                Text(
                    text = trailing.text,
                    style = KluvsTheme.typography.caption,
                    color = KluvsTheme.colors.contentMuted,
                )
                Chevron()
            }
        }
    }
}

/** A row ending in a Switch; the whole row toggles it. */
@Composable
fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    enabled: Boolean = true,
) {
    RowFrame(
        label = label,
        caption = caption,
        leading = null,
        enabled = enabled,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    ) {
        Switch(checked = checked, enabled = enabled)
    }
}

/**
 * A row ending in a control (Segmented Control, Outlined pill, Text button). Only the
 * [control] reacts to taps, so a tap near "Unlink" can't unlink by accident.
 */
@Composable
fun SettingsControlRow(
    label: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    control: @Composable () -> Unit,
) {
    RowFrame(
        label = label,
        caption = caption,
        leading = leading,
        enabled = enabled,
        modifier = modifier,
    ) {
        control()
    }
}

/** A 20 box for a row's leading icon or brand mark. A null [tint] draws a multicolour mark as is. */
@Composable
fun SettingsLeadingIcon(type: IconType, tint: Color? = KluvsTheme.colors.contentMuted) {
    Box(modifier = Modifier.size(LeadingSize), contentAlignment = Alignment.Center) {
        if (tint != null) {
            Icon(type = type, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        } else {
            Image(
                painter = painterResource(type.toDrawableRes()),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * The card at the top of a settings page for a condition outside the app that stops its
 * settings from working. The page's one accent.
 */
@Composable
fun SettingsNotice(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(KluvsTheme.colors.cardHighlight)
            .border(1.5.dp, KluvsTheme.colors.accent, CardShape)
            .padding(NoticePadding),
        horizontalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        Icon(
            type = IconType.Info,
            contentDescription = null,
            tint = KluvsTheme.colors.accent,
            modifier = Modifier.size(NoticeIconSize),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = KluvsTheme.typography.label, color = KluvsTheme.colors.content)
            Spacer(Modifier.heightIn(min = 4.dp))
            Text(text = body, style = KluvsTheme.typography.caption, color = KluvsTheme.colors.contentMuted)
            Spacer(Modifier.heightIn(min = 12.dp))
            PrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
private fun RowFrame(
    label: String,
    caption: String?,
    leading: (@Composable () -> Unit)?,
    enabled: Boolean,
    modifier: Modifier,
    trailing: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .padding(horizontal = RowPaddingH, vertical = RowPaddingV),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = KluvsTheme.typography.label,
                color = if (enabled) KluvsTheme.colors.content else KluvsTheme.colors.disabled,
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = KluvsTheme.typography.caption,
                    color = if (enabled) KluvsTheme.colors.contentMuted else KluvsTheme.colors.disabled,
                )
            }
        }
        trailing()
    }
}

@Composable
private fun Chevron() {
    Icon(
        type = IconType.ChevronRight,
        contentDescription = null,
        tint = KluvsTheme.colors.contentMuted,
        modifier = Modifier.size(ChevronSize),
    )
}

@PreviewLightDark
@Composable
private fun Preview_SettingsList() = KluvsTheme {
    var theme by remember { mutableStateOf("System") }
    var reminders by remember { mutableStateOf(true) }
    var linked by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .background(KluvsTheme.colors.background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        SettingsNotice(
            title = "Notifications are off for Kluvs",
            body = "Turn them on in your phone's settings to get any of these.",
            actionLabel = "Open Phone Settings",
            onAction = {},
        )
        SettingsGroup(heading = "Notifications") {
            SettingsRow(label = "Push notifications", onClick = {}, trailing = SettingsTrailing.Value("All on"))
        }
        SettingsGroup(heading = "Appearance") {
            SettingsControlRow(label = "Theme") {
                ToggleControl(
                    options = listOf("System", "Dark", "Light"),
                    selected = theme,
                    onSelect = { theme = it },
                    label = { it },
                )
            }
        }
        SettingsGroup(heading = "Discussions", note = "These apply to every club you're in.") {
            SettingsSwitchRow(
                label = "Reminders",
                caption = "A day and an hour before discussions you're going to",
                checked = reminders,
                onCheckedChange = { reminders = it },
            )
            SettingsSwitchRow(label = "New discussions", checked = false, onCheckedChange = {}, enabled = false)
        }
        SettingsGroup(heading = "Sign-in methods") {
            SettingsControlRow(
                label = "Discord",
                caption = if (linked) "reader#1234" else "Also connects you to the Kluvs bot",
                leading = { SettingsLeadingIcon(IconType.BrandDiscord, tint = providerDiscordBg) },
            ) {
                if (linked) {
                    TextButton(text = "Unlink", onClick = { linked = false })
                } else {
                    OutlinedButton(text = "Link", onClick = { linked = true })
                }
            }
        }
        SettingsGroup(heading = "Legal") {
            SettingsRow(label = "Privacy Policy", onClick = {}, trailing = SettingsTrailing.ExternalLink)
            SettingsRow(
                label = "Data Deletion",
                caption = "How we delete your data, and how to ask",
                onClick = {},
                trailing = SettingsTrailing.ExternalLink,
            )
        }
        Spacer(Modifier.width(0.dp))
    }
}
