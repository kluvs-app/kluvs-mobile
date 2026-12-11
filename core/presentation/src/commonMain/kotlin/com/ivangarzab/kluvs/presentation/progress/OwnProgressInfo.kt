package com.ivangarzab.kluvs.presentation.progress

import com.ivangarzab.kluvs.model.ProgressStatus
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.ReadingProgress
import kotlin.math.roundToInt

/**
 * UI model for the signed-in member's own reading progress on a session.
 *
 * [percent] and [label] are pre-computed for direct display, mirroring the
 * web app's ProgressRow ("X of Y pages", "N% complete", "Finished").
 *
 * Shared between the Clubs and Me screens — both track progress against a session.
 */
data class OwnProgressInfo(
    val progressId: String,
    val type: ProgressType,
    val currentPage: Int?,
    val percentComplete: Float?,
    val isCompleted: Boolean,
    val percent: Int,
    val label: String
)

/**
 * Builds the display-ready [OwnProgressInfo] from a [ReadingProgress],
 * mirroring the web app's ProgressRow derivation of percent and label.
 *
 * @param pageCount The session book's page count, used to derive the percent for page-type progress
 */
fun ReadingProgress.toOwnProgressInfo(pageCount: Int?): OwnProgressInfo {
    val percent = when {
        type == ProgressType.PAGE && pageCount != null && pageCount > 0 ->
            minOf(100, ((currentPage ?: 0) * 100f / pageCount).roundToInt())
        type == ProgressType.PERCENT -> minOf(100, (percentComplete ?: 0f).roundToInt())
        else -> 0
    }
    val label = when {
        status == ProgressStatus.COMPLETED -> "Finished"
        type == ProgressType.PAGE && pageCount != null -> "${currentPage ?: 0} of $pageCount pages"
        else -> "${(percentComplete ?: 0f).roundToInt()}% complete"
    }
    return OwnProgressInfo(
        progressId = id,
        type = type,
        currentPage = currentPage,
        percentComplete = percentComplete,
        isCompleted = status == ProgressStatus.COMPLETED,
        percent = percent,
        label = label
    )
}
