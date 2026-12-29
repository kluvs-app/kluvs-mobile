package com.ivangarzab.kluvs.ui.me

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.member.presentation.UserStatistics
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * "Your Statistics" section: a 3-column stat strip (Clubs / Books / Since),
 * separated by hairline dividers. Mirrors web's ProfilePage stats row.
 */
@Composable
fun StatisticsSection(
    modifier: Modifier = Modifier,
    data: UserStatistics?,
    joinYear: Int?,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatColumn(
            modifier = Modifier.weight(1f),
            value = data?.clubsCount?.toString() ?: "0",
            label = stringResource(R.string.no_of_clubs)
        )
        StatDivider()
        StatColumn(
            modifier = Modifier.weight(1f),
            value = data?.booksRead?.toString() ?: "0",
            label = stringResource(R.string.books_read)
        )
        StatDivider()
        StatColumn(
            modifier = Modifier.weight(1f),
            value = joinYear?.toString() ?: stringResource(R.string.na),
            label = stringResource(R.string.since)
        )
    }
}

@Composable
private fun StatColumn(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = KluvsTheme.colors.content,
            style = KluvsTheme.typography.headline.small
        )
        Text(
            text = label.uppercase(),
            color = KluvsTheme.colors.contentMuted,
            style = KluvsTheme.typography.eyebrow
        )
    }
}

@Composable
private fun StatDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(1.dp)
            .height(40.dp)
            .background(KluvsTheme.colors.cardAlt)
    )
}

@PreviewLightDark
@Composable
private fun Preview_StatisticsSection() = KluvsTheme {
    StatisticsSection(
        modifier = Modifier.background(color = KluvsTheme.colors.background),
        data = UserStatistics(clubsCount = 3, booksRead = 3),
        joinYear = 2025
    )
}
