package com.ivangarzab.kluvs.member.presentation

import com.ivangarzab.kluvs.model.ReadingLog
import com.ivangarzab.kluvs.presentation.error.DisplayError

data class MeState(
    /** First load only: nothing to show yet. A reload with content on screen never sets it. */
    val isLoading: Boolean = true,
    /** A pull-to-refresh is running over the content already on screen. */
    val isRefreshing: Boolean = false,
    val error: DisplayError? = null,
    val profile: UserProfile? = null,
    val statistics: UserStatistics? = null,
    val shelf: List<ShelfItem> = emptyList(),
    val upNext: UpNextItem? = null,
    val readingLog: ReadingLog? = null,
    val isReadingLogLoading: Boolean = false,
)

/** The Me screen's modals: a bottom sheet or a confirmation dialog. At most one is open at a time. */
sealed class MeModal

/** Bottom sheets on the Me screen. */
sealed class MeSheet : MeModal() {
    data class UpdateProgress(val sessionId: String) : MeSheet()
    data object ReadingLog : MeSheet()
}

/** Confirmation dialogs on the Me screen. */
sealed class MeDialog : MeModal() {
    data object SignOut : MeDialog()
}
