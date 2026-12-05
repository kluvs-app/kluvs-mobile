package com.ivangarzab.kluvs.join.domain

import com.ivangarzab.kluvs.data.repositories.JoinRepository
import dev.mokkery.MockMode
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlin.test.Test

class JoinAfterSignInUseCaseTest {

    private val joinRepository = mock<JoinRepository>(MockMode.autoUnit)
    private val useCase = JoinAfterSignInUseCase(joinRepository)

    @Test
    fun `invoke keeps the invite as pending without joining`() {
        useCase("token-1")

        verify { joinRepository.setPendingInvite("token-1") }
        verifySuspend(mode = VerifyMode.not) { joinRepository.joinClub(any()) }
    }

    @Test
    fun `invoke ignores spaces around the code`() {
        useCase(" token-1 ")

        verify { joinRepository.setPendingInvite("token-1") }
    }
}
