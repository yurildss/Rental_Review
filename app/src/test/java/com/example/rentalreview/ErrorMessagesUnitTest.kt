package com.example.rentalreview

import com.example.rentalreview.common.SnackbarMessage
import com.example.rentalreview.common.SnackbarMessage.Companion.toSnackbarMessage
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ErrorMessagesUnitTest {
    private fun Throwable.shown() = (toSnackbarMessage() as SnackbarMessage.ResourceSnackbar).message

    @Test
    fun `known errors are explained`() {
        val wrongPassword = mock<FirebaseAuthInvalidCredentialsException>()
        whenever(wrongPassword.errorCode).thenReturn("ERROR_WRONG_PASSWORD")
        val badEmail = mock<FirebaseAuthInvalidCredentialsException>()
        whenever(badEmail.errorCode).thenReturn("ERROR_INVALID_EMAIL")

        assertEquals(R.string.credentials_error, wrongPassword.shown())
        assertEquals(R.string.email_error, badEmail.shown())
        assertEquals(R.string.password_error, mock<FirebaseAuthWeakPasswordException>().shown())
        assertEquals(R.string.email_in_use_error, mock<FirebaseAuthUserCollisionException>().shown())
        assertEquals(R.string.network_error, mock<FirebaseNetworkException>().shown())
    }

    @Test
    fun `technical messages are not shown`() =
        assertEquals(R.string.generic_error, IllegalStateException("PERMISSION_DENIED").shown())
}
