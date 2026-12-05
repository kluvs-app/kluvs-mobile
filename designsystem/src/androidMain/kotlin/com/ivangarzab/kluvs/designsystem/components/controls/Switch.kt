package com.ivangarzab.kluvs.designsystem.components.controls

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

// design-system tokens.json § component.switch
private val TRACK_WIDTH = 48.dp
private val TRACK_HEIGHT = 28.dp
private val THUMB_SIZE = 22.dp
private val THUMB_INSET = 3.dp
private val TOUCH_TARGET = 48.dp

// design-system tokens.json § motion.duration.base and motion.easing.default
private const val SWITCH_MOTION_MS = 180
private val SwitchEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * On/off switch for a setting (design-system/docs/switch.md), drawn to the spec instead of the
 * Material switch so it matches iOS and web. A pill track with a round thumb that sits left when
 * off and right when on. Never copper: the on state is carried by the thumb's position and the
 * inverse-colored track. A disabled switch still shows its value.
 *
 * Use it inside a [SwitchRow], which makes the whole row the tap target and gives it its label.
 */
@Composable
fun Switch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = KluvsTheme.colors
    val track = when {
        checked && enabled -> colors.labelVariant
        checked -> colors.disabled
        else -> colors.divider
    }
    val thumb = when {
        checked && enabled -> colors.background
        checked -> colors.divider
        enabled -> colors.contentMuted
        else -> colors.disabled
    }
    val trackColor by animateColorAsState(track, tween(SWITCH_MOTION_MS, easing = SwitchEasing), label = "track")
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) TRACK_WIDTH - THUMB_SIZE - THUMB_INSET else THUMB_INSET,
        animationSpec = tween(SWITCH_MOTION_MS, easing = SwitchEasing),
        label = "thumb",
    )

    Box(
        modifier = modifier
            .size(width = TRACK_WIDTH, height = TRACK_HEIGHT)
            .background(trackColor, RoundedCornerShape(50)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(THUMB_SIZE)
                .background(thumb, CircleShape),
        )
    }
}

/**
 * A [Switch] in its row (design-system/docs/switch.md § Row): the [label] on the left with
 * optional [supportingText] under it, the switch trailing. Tapping anywhere on the row toggles it.
 */
@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = KluvsTheme.typography.label,
                color = if (enabled) KluvsTheme.colors.content else KluvsTheme.colors.disabled,
            )
            supportingText?.let {
                Text(
                    text = it,
                    style = KluvsTheme.typography.caption,
                    color = if (enabled) KluvsTheme.colors.contentMuted else KluvsTheme.colors.disabled,
                )
            }
        }
        Box(modifier = Modifier.size(TOUCH_TARGET), contentAlignment = Alignment.Center) {
            Switch(checked = checked, enabled = enabled)
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_Switch() = KluvsTheme {
    var spoilers by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.background(KluvsTheme.colors.bar),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SwitchRow(
            label = "Contains spoilers",
            supportingText = "Hidden until each reader taps to reveal",
            checked = spoilers,
            onCheckedChange = { spoilers = it },
        )
        SwitchRow(label = "Disabled off", checked = false, onCheckedChange = { spoilers = it }, enabled = false)
        SwitchRow(label = "Disabled on", checked = true, onCheckedChange = { spoilers = it }, enabled = false)
    }
}
