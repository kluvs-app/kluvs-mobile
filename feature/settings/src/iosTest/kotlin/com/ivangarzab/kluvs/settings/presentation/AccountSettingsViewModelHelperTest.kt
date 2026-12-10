package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.settings.domain.ChangePasswordUseCase
import com.ivangarzab.kluvs.settings.domain.CompleteIdentityLinkUseCase
import com.ivangarzab.kluvs.settings.domain.DeleteAccountUseCase
import com.ivangarzab.kluvs.settings.domain.GetAccountEmailUseCase
import com.ivangarzab.kluvs.settings.domain.GetIdentityLinkUrlUseCase
import com.ivangarzab.kluvs.settings.domain.GetSignInMethodsUseCase
import com.ivangarzab.kluvs.settings.domain.LinkAppleIdentityUseCase
import com.ivangarzab.kluvs.settings.domain.UnlinkIdentityUseCase
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSettingsViewModelHelperTest {

    private lateinit var testScope: CoroutineScope
    private lateinit var helper: AccountSettingsViewModelHelper
    private val testDispatcher = UnconfinedTestDispatcher()
    private val userId = "user-1"
    private val identities = listOf(
        LinkedIdentity("id-email", AuthProvider.EMAIL, "alice@example.com"),
        LinkedIdentity("id-discord", AuthProvider.DISCORD, "alice")
    )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val authRepository = mock<AuthRepository>()
        val memberRepository = mock<MemberRepository>()
        every { authRepository.currentUser } returns
            MutableStateFlow(User(userId, "alice@example.com", "Alice", null, AuthProvider.EMAIL))
        everySuspend { authRepository.getLinkedIdentities(any()) } returns Result.success(identities)
        testScope = CoroutineScope(testDispatcher + Job())
        val viewModel = AccountSettingsViewModel(
            GetAccountEmailUseCase(authRepository),
            GetSignInMethodsUseCase(authRepository),
            GetIdentityLinkUrlUseCase(authRepository),
            CompleteIdentityLinkUseCase(authRepository),
            LinkAppleIdentityUseCase(authRepository),
            UnlinkIdentityUseCase(authRepository),
            ChangePasswordUseCase(authRepository),
            DeleteAccountUseCase(memberRepository, authRepository),
            SignOutUseCase(authRepository, mock<KluvsDatabase>())
        )
        startKoin {
            modules(
                module {
                    single<AccountSettingsViewModel> { viewModel }
                    single<CoroutineScope> { testScope }
                }
            )
        }
        helper = AccountSettingsViewModelHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun loadFillsTheSignInMethods() {
        val states = mutableListOf<AccountSettingsState>()
        val closeable = helper.observeState { states.add(it) }

        helper.load(userId)

        assertEquals(identities, states.last().identities)
        assertEquals("alice@example.com", states.last().email)
        closeable.close()
    }

    @Test
    fun aMismatchedPasswordSetsTheConfirmError() {
        val states = mutableListOf<AccountSettingsState>()
        val closeable = helper.observeState { states.add(it) }
        helper.onNewPasswordChanged("password1")
        helper.onConfirmPasswordChanged("password2")

        helper.onSubmitPassword()

        assertNotNull(states.last().password.confirmPasswordError)
        closeable.close()
    }

    @Test
    fun theUnlinkDialogOpensAndCloses() {
        var modal: AccountSettingsModal? = null
        val closeable = helper.observeModal { modal = it }

        helper.onOpenModal(AccountSettingsDialog.Unlink(AuthProvider.DISCORD))
        assertEquals(AccountSettingsDialog.Unlink(AuthProvider.DISCORD), modal)

        helper.onDismissModal()
        assertNull(modal)
        closeable.close()
    }
}
