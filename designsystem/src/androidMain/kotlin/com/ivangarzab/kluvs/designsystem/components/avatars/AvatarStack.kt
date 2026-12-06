package com.ivangarzab.kluvs.designsystem.components.avatars

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ivangarzab.kluvs.designsystem.components.buttons.TextButton
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.avatarStackOverflowBg

/** Minimal member shape [AvatarStack] needs — decoupled from any specific UI model. */
data class AvatarStackMember(
    val id: String,
    val name: String,
    val avatarUrl: String?,
)

/**
 * Overlapping row of avatars with a "+N" overflow chip. Mirrors web's `AvatarStack`:
 * first avatar on top, -8px overlap (at 24dp size), up to 3 shown, ring matching the
 * surrounding surface.
 */
@Composable
fun AvatarStack(
    members: List<AvatarStackMember>,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    max: Int = 3,
    ringColor: Color = KluvsTheme.colors.background,
) {
    val shown = members.take(max)
    val extra = members.size - shown.size
    val overlap = size / 3f // ~ -8px at 24dp per design-system spec

    Row(modifier = modifier) {
        shown.forEachIndexed { index, member ->
            Avatar(
                name = member.name,
                memberId = member.id,
                avatarUrl = member.avatarUrl,
                size = size,
                modifier = Modifier
                    .offset(x = -overlap * index)
                    .zIndex((shown.size - index).toFloat())
                    .border(width = 2.dp, color = ringColor, shape = CircleShape)
            )
        }
        if (extra > 0) {
            Box(
                modifier = Modifier
                    .offset(x = -overlap * shown.size)
                    .zIndex(0f)
                    .size(size)
                    .clip(CircleShape)
                    .background(color = avatarStackOverflowBg)
                    .border(width = 2.dp, color = ringColor, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val overflowFontSize = (size.value * 0.4f).sp
                Text(
                    text = "+$extra",
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = overflowFontSize,
                    lineHeight = overflowFontSize,
                    style = LocalTextStyle.current.copy(
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    )
                )
            }
        }
    }
}

// design-system tokens.json § component.avatar-stack.fill.size (lg, fixed)
private val FILL_AVATAR_SIZE = 40.dp

// design-system tokens.json § component.avatar-stack.overlap / .ring
private val STACK_OVERLAP = 8.dp
private val STACK_RING = 1.dp

/**
 * Avatar Stack in fill mode (design-system/docs/avatars.md § Fill mode): one centered row of `lg`
 * initials avatars that shows as many as fit its width, to give a sense of a club's size.
 *
 * The slots come from the width (`component.avatar-stack.fill.slots`). If [total] fits, every
 * avatar shows and there's no chip; otherwise slots − 1 avatars, then `+N` with N = [total] minus
 * the avatars shown. The row never wraps. Avatar `i` uses palette hue `i % 12`.
 *
 * @param initials the members' initials, in order. Can be shorter than [total] (a capped list).
 * @param total how many members there are in all: the `+N` counts from this, not from [initials].
 */
@Composable
fun FillAvatarStack(
    initials: List<String>,
    total: Int,
    modifier: Modifier = Modifier,
) {
    // The width decides what to compose (how many avatars, and N), so measure first, then
    // compose exactly that: one SubcomposeLayout, which is what BoxWithConstraints wraps.
    SubcomposeLayout(modifier = modifier.fillMaxWidth()) { constraints ->
        val step = FILL_AVATAR_SIZE - STACK_OVERLAP
        val avatarPx = FILL_AVATAR_SIZE.roundToPx()
        val stepPx = step.roundToPx()
        val slots = if (constraints.hasBoundedWidth) {
            ((constraints.maxWidth - avatarPx) / stepPx + 1).coerceAtLeast(1)
        } else {
            Int.MAX_VALUE
        }
        val shown = if (total <= slots) initials.take(slots) else initials.take(slots - 1)
        val extra = total - shown.size

        val placeables = subcompose(Unit) {
            shown.forEachIndexed { index, initial ->
                Avatar(
                    name = initial,
                    avatarUrl = null,
                    size = FILL_AVATAR_SIZE,
                    hue = index,
                    modifier = if (index > 0) Modifier.ringCutout(step) else Modifier,
                )
            }
            if (extra > 0) {
                Box(
                    modifier = Modifier
                        .then(if (shown.isNotEmpty()) Modifier.ringCutout(step) else Modifier)
                        .size(FILL_AVATAR_SIZE)
                        .clip(CircleShape)
                        .background(color = KluvsTheme.colors.divider),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+$extra",
                        style = KluvsTheme.typography.label,
                        color = KluvsTheme.colors.labelVariant,
                        maxLines = 1,
                    )
                }
            }
        }.map { it.measure(Constraints()) }

        val rowWidth = if (placeables.isEmpty()) 0 else placeables.last().width + stepPx * (placeables.size - 1)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else rowWidth
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            // The row is centered in the width it's given
            val start = (width - rowWidth) / 2
            placeables.forEachIndexed { index, placeable ->
                // First avatar on top (component.avatar-stack.stack-order)
                placeable.placeRelative(x = start + stepPx * index, y = 0, zIndex = (placeables.size - index).toFloat())
            }
        }
    }
}

/**
 * The 1px transparent ring (component.avatar-stack.ring): masks this circle where the one before
 * it, [step] to the left, overlaps it, plus the ring, so the real background shows through.
 */
private fun Modifier.ringCutout(step: Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawCircle(
            color = Color.Black,
            radius = size.width / 2f + STACK_RING.toPx(),
            center = Offset(x = size.width / 2f - step.toPx(), y = size.height / 2f),
            blendMode = BlendMode.Clear,
        )
    }

@PreviewLightDark
@Composable
private fun Preview_FillAvatarStack() = KluvsTheme {
    var total by remember { mutableIntStateOf(6) }
    val initials = listOf("MR", "DO", "AS", "BC", "JL", "PK", "TW", "EV", "GH", "NO", "QS", "UV", "XY")
    Column(
        modifier = Modifier
            .background(color = KluvsTheme.colors.background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Everyone fits: no chip
        FillAvatarStack(initials = initials.take(total), total = total, modifier = Modifier.width(350.dp))
        // More than fit: slots - 1 avatars, then +N from the total
        FillAvatarStack(initials = initials, total = 42, modifier = Modifier.width(350.dp))
        // One member
        FillAvatarStack(initials = initials.take(1), total = 1, modifier = Modifier.width(350.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(text = "Fewer", onClick = { total = (total - 1).coerceAtLeast(1) })
            TextButton(text = "More", onClick = { total = (total + 1).coerceAtMost(initials.size) })
        }
    }
}

@PreviewLightDark
@Composable
fun Preview_AvatarStack() = KluvsTheme {
    Box(
        modifier = Modifier
            .background(color = KluvsTheme.colors.background)
    ) {
        AvatarStack(
            members = listOf(
                AvatarStackMember("1", "Ana Silva", null),
                AvatarStackMember("2", "Ben Choi", null),
                AvatarStackMember("3", "Cara Doyle", null),
                AvatarStackMember("4", "Dev Patel", null),
                AvatarStackMember("5", "Eve Kim", null),
            )
        )
    }
}
