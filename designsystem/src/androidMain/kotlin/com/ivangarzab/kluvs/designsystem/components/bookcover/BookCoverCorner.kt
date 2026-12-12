package com.ivangarzab.kluvs.designsystem.components.bookcover

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.designsystem.theme.brandPrimary

/** `component.book-cover.corner.size`: the Corner's share of the cover's width. */
private const val CORNER_WIDTH_FRACTION = 0.4f

/**
 * Copper triangle carrying the mark: the book was read, or is being read, with Kluvs.
 * Drawn from design-system/assets/book-cover-corner.svg. See design-system/docs/book-cover.md.
 *
 * Place it inside the cover's clipped [Box]; it sizes and pins itself to the top right
 * (in both layout directions, matching the mark stamped on the no-cover artwork).
 */
@Composable
fun BoxScope.BookCoverCorner(
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val triangleColor = brandPrimary
    val markColor = KluvsTheme.colors.background
    Canvas(
        modifier = modifier
            .align(AbsoluteAlignment.TopRight)
            .fillMaxWidth(CORNER_WIDTH_FRACTION)
            .aspectRatio(1f)
            .semantics { this.contentDescription = contentDescription }
    ) {
        // The SVG's viewBox is 100 x 100
        withTransform({ scale(size.width / 100f, size.height / 100f, pivot = Offset.Zero) }) {
            drawPath(triangle, color = triangleColor)
            withTransform({
                translate(68.853f, 31.147f)
                rotate(-135f, pivot = Offset.Zero)
                scale(0.112f, 0.112f, pivot = Offset.Zero)
                translate(-197.206f, -176.010f)
            }) {
                val stroke = Stroke(width = 14f, join = StrokeJoin.Round)
                drawPath(markOutline, color = markColor, style = stroke)
                markHexagons.forEach { drawPath(it, color = markColor) }
            }
        }
    }
}

private val triangle = polygon(0f, 0f, 100f, 0f, 100f, 100f)

private val markOutline = polygon(11f, 68.51f, 110.6f, 11f, 197.21f, 61f, 283.81f, 11f, 383.41f, 68.51f, 383.41f, 183.52f, 296.81f, 233.52f, 296.81f, 333.52f, 197.21f, 391.02f, 97.6f, 333.52f, 97.6f, 233.52f, 11f, 183.52f)

private val markHexagons = listOf(
    polygon(191.58f, 79.26f, 191.58f, 172.76f, 110.6f, 219.51f, 29.63f, 172.76f, 29.63f, 79.26f, 110.6f, 32.51f),
    polygon(364.78f, 79.26f, 364.78f, 172.76f, 283.81f, 219.51f, 202.83f, 172.76f, 202.83f, 79.26f, 283.81f, 32.51f),
    polygon(278.18f, 229.26f, 278.18f, 322.76f, 197.21f, 369.51f, 116.23f, 322.76f, 116.23f, 229.26f, 197.21f, 182.51f),
)

/** A closed path through [points], given as x, y pairs. */
private fun polygon(vararg points: Float) = Path().apply {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}

@PreviewLightDark
@Composable
private fun Preview_BookCoverCorner() = KluvsTheme {
    Box(
        modifier = Modifier
            .width(120.dp)
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(4.dp))
    ) {
        BookCoverPlaceholder()
        BookCoverCorner(contentDescription = "Read with Kluvs")
    }
}
