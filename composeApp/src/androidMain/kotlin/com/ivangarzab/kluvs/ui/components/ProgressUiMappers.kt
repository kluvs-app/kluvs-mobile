package com.ivangarzab.kluvs.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.presentation.progress.ProgressLabel

/** "Finished", "42 of 169 pages" or "45% complete". */
@Composable
internal fun ProgressLabel.text(): String = when (this) {
    ProgressLabel.Finished -> stringResource(R.string.progress_finished)
    is ProgressLabel.Pages -> pluralStringResource(R.plurals.progress_pages_x_of_y, total, current, total)
    is ProgressLabel.Percent -> stringResource(R.string.progress_percent_x, value)
}
