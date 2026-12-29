package com.ivangarzab.kluvs.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidateCredentialsUseCaseTest {

    private val validate = ValidateCredentialsUseCase()

    @Test
    fun `valid sign up input has no errors`() {
        val errors = validate("reader@kluvs.com", "secret12", "secret12")
        assertEquals(CredentialErrors(), errors)
        assertFalse(errors.hasErrors)
    }

    @Test
    fun `blank email is required`() {
        assertEquals(CredentialError.EMAIL_REQUIRED, validate(" ").email)
    }

    @Test
    fun `malformed email is rejected`() {
        assertEquals(CredentialError.EMAIL_INVALID, validate("reader@kluvs").email)
        assertEquals(CredentialError.EMAIL_INVALID, validate("reader kluvs.com").email)
    }

    @Test
    fun `email-only validation skips password checks`() {
        val errors = validate("reader@kluvs.com")
        assertNull(errors.password)
        assertNull(errors.confirmPassword)
        assertFalse(errors.hasErrors)
    }

    @Test
    fun `blank password is required`() {
        assertEquals(CredentialError.PASSWORD_REQUIRED, validate("reader@kluvs.com", "").password)
    }

    @Test
    fun `short password is rejected`() {
        assertEquals(CredentialError.PASSWORD_TOO_SHORT, validate("reader@kluvs.com", "1234567", "1234567").password)
        assertNull(validate("reader@kluvs.com", "12345678", "12345678").password)
    }

    @Test
    fun `sign in accepts a password shorter than the minimum`() {
        assertNull(validate("reader@kluvs.com", "123456").password)
    }

    @Test
    fun `mismatched confirmation is rejected`() {
        val errors = validate("reader@kluvs.com", "secret1", "secret2")
        assertEquals(CredentialError.PASSWORDS_DO_NOT_MATCH, errors.confirmPassword)
        assertTrue(errors.hasErrors)
    }

    @Test
    fun `reports every failing field at once`() {
        val errors = validate("", "", "x")
        assertEquals(CredentialError.EMAIL_REQUIRED, errors.email)
        assertEquals(CredentialError.PASSWORD_REQUIRED, errors.password)
        assertEquals(CredentialError.PASSWORDS_DO_NOT_MATCH, errors.confirmPassword)
    }
}
