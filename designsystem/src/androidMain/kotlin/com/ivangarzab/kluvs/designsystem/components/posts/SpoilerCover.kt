package com.ivangarzab.kluvs.designsystem.components.posts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.R
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

// design-system tokens.json § component.spoiler-cover
private val COVER_RADIUS = 8.dp
private val COVER_ICON_SIZE = 20.dp
private val REVEALED_RULE_WIDTH = 2.dp
private val REVEALED_INDENT = 12.dp

/**
 * The hidden state of a post flagged as containing spoilers (design-system/docs/posts.md § 2): a
 * solid block in place of the body, with a dashed outline, an eye-off icon, "Contains spoilers"
 * and "Tap to reveal". The whole block is the tap target, and it doesn't change size with the
 * post's length. No blur, no image, no gradient.
 */
@Composable
fun SpoilerCover(
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val divider = KluvsTheme.colors.divider
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(COVER_RADIUS))
            .background(KluvsTheme.colors.card)
            .drawBehind {
                val inset = 0.5.dp.toPx()
                drawRoundRect(
                    color = divider,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - 2 * inset, size.height - 2 * inset),
                    cornerRadius = CornerRadius(COVER_RADIUS.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                    ),
                )
            }
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.ds_spoiler_reveal), onClick = onReveal)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            type = IconType.VisibilityOff,
            contentDescription = null,
            tint = KluvsTheme.colors.contentMuted,
            modifier = Modifier.size(COVER_ICON_SIZE),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.ds_spoiler_contains),
                style = KluvsTheme.typography.label,
                color = KluvsTheme.colors.labelVariant,
            )
            Text(
                text = stringResource(R.string.ds_spoiler_tap_to_reveal),
                style = KluvsTheme.typography.caption,
                color = KluvsTheme.colors.contentMuted,
            )
        }
    }
}

/**
 * The revealed state of a spoiler post (design-system/docs/posts.md § 2): the [content] behind a
 * 2px rule on its left, indented, with an eye icon and "Spoilers" above it and a trailing "Hide".
 */
@Composable
fun RevealedSpoiler(
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .width(REVEALED_RULE_WIDTH)
                .fillMaxHeight()
                .background(KluvsTheme.colors.divider),
        )
        Column(
            modifier = Modifier.padding(start = REVEALED_INDENT),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    type = IconType.Visibility,
                    contentDescription = null,
                    tint = KluvsTheme.colors.contentMuted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.ds_spoiler_label).uppercase(),
                    style = KluvsTheme.typography.eyebrow,
                    color = KluvsTheme.colors.contentMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.ds_spoiler_hide),
                    style = KluvsTheme.typography.label,
                    color = KluvsTheme.colors.labelVariant,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onHide),
                )
            }
            content()
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_SpoilerCover() = KluvsTheme {
    var revealed by remember { mutableStateOf(false) }
    Column(modifier = Modifier.background(KluvsTheme.colors.background).padding(20.dp)) {
        if (revealed) {
            RevealedSpoiler(onHide = { revealed = false }) {
                Text(
                    text = "Paul drinks the Water of Life.",
                    style = KluvsTheme.typography.body.medium,
                    color = KluvsTheme.colors.content,
                )
            }
        } else {
            SpoilerCover(onReveal = { revealed = true })
        }
    }
}
