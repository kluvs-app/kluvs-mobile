package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModelHelper

/**
 * The purpose of this class is to wrap the [JoinViewModel] for easier
 * use and access on the iOS side.
 */
@Suppress("unused")
class JoinViewModelHelper : BaseViewModelHelper<JoinState, Nothing>() {

    override val viewModel: JoinViewModel by viewModel()

    fun onStart(initialToken: String?) = viewModel.onStart(initialToken)
    fun onCodeChanged(text: String) = viewModel.onCodeChanged(text)
    fun onRetry() = viewModel.onRetry()
    fun onChangeCode() = viewModel.onChangeCode()
    fun onTryAnotherCode() = viewModel.onTryAnotherCode()
    fun onJoinClicked() = viewModel.onJoinClicked()
}
