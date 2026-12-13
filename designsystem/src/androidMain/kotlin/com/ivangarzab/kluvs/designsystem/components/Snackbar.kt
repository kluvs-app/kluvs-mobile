package com.ivangarzab.kluvs.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.components.icons.Icon
import com.ivangarzab.kluvs.designsystem.components.icons.IconType
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * The types that belong to the [Snackbar] composable, declared under the same name the way
 * [KluvsTheme] pairs an object with its function.
 */
object Snackbar {
    /**
     * Which of the design-system-approved looks a snackbar renders in — see
     * design-system/docs/states.md § Snackbar. Each variant owns its own styling below
     * ([spineColor], [icon]) so adding a new case later means adding one branch to each of
     * those two, not threading a new boolean through every property in the composable.
     */
    enum class Variant { SUCCESS, DANGER }

    /**
     * [SnackbarVisuals] carrying [variant] alongside the standard message/duration fields, so a
     * single [androidx.compose.material3.SnackbarHostState] can show both success and failure
     * feedback. Pass this to `SnackbarHostState.showSnackbar(visuals = ...)` instead of the
     * string-only overload whenever the danger look is needed. No action slot — nothing in this app
     * currently needs one; [SnackbarVisuals.actionLabel] is fixed to null rather than exposed as a
     * constructor param.
     */
    data class Visuals(
        override val message: String,
        val variant: Variant = Variant.SUCCESS,
        override val withDismissAction: Boolean = false,
        override val duration: SnackbarDuration = SnackbarDuration.Short,
    ) : SnackbarVisuals {
        override val actionLabel: String? = null
    }
}

/**
 * The design-system-branded snackbar content — pass as `SnackbarHost(hostState, snackbar = { Snackbar(it) })`
 * so existing [androidx.compose.material3.SnackbarHostState] plumbing (show/dismiss/queueing)
 * is untouched; only the rendered content changes. See design-system/docs/states.md § Snackbar.
 *
 * Built like a book: a solid spine holds the icon, and the tinted cover beside it holds the
 * message. The cover is mixed into one opaque color, not drawn see-through, because a snackbar
 * floats over arbitrary content and has to read clearly whatever is behind it.
 */
@Composable
fun Snackbar(data: SnackbarData) {
    val variant = (data.visuals as? Snackbar.Visuals)?.variant ?: Snackbar.Variant.SUCCESS
    val spineColor = variant.spineColor
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            // Lets the spine fill the height the message ends up with
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(spineColor.copy(alpha = 0.22f).compositeOver(KluvsTheme.colors.background))
            .border(1.dp, spineColor, shape)
            .padding(1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .fillMaxHeight()
                .background(spineColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                type = variant.icon,
                contentDescription = null,
                tint = KluvsTheme.colors.onAccent,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = data.visuals.message,
            color = KluvsTheme.colors.content,
            style = KluvsTheme.typography.caption,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun Preview_Snackbar_Success() = KluvsTheme {
    Snackbar(PreviewSnackbarData(
        Snackbar.Visuals(
            message = "Club created",
            variant = Snackbar.Variant.SUCCESS
        )
    ))
}

@PreviewLightDark
@Composable
private fun Preview_Snackbar_Danger() = KluvsTheme {
    Snackbar(
        PreviewSnackbarData(
            Snackbar.Visuals(
                message = "Couldn't save changes. Please try again.",
                variant = Snackbar.Variant.DANGER,
            )
        )
    )
}

@PreviewLightDark
@Composable
private fun Preview_Snackbar_TwoLines() = KluvsTheme {
    Snackbar(
        PreviewSnackbarData(
            Snackbar.Visuals(
                message = "Couldn't save changes. Check your connection and try again in a moment; " +
                    "anything past the second line is cut off.",
                variant = Snackbar.Variant.DANGER,
            )
        )
    )
}

private class PreviewSnackbarData(override val visuals: SnackbarVisuals) : SnackbarData {
    override fun performAction() {}
    override fun dismiss() {}
}

/** The spine and border color for this variant; the cover is mixed from it. */
private val Snackbar.Variant.spineColor: Color
    @Composable get() = when (this) {
        Snackbar.Variant.SUCCESS -> KluvsTheme.colors.success
        Snackbar.Variant.DANGER -> KluvsTheme.colors.danger
    }

/** The leading icon for this variant. */
private val Snackbar.Variant.icon: IconType
    get() = when (this) {
        Snackbar.Variant.SUCCESS -> IconType.Check
        Snackbar.Variant.DANGER -> IconType.Error
    }
