package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.presentation.join.JoinFormState

/**
 * UI state for the join-by-invite-token screen: the invite-code form, plus whether the user is
 * signed in, which decides what Join does.
 */
data class JoinState(
    val isAuthenticated: Boolean = false,
    val form: JoinFormState = JoinFormState()
)
