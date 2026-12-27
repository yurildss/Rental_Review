package com.example.rentalreview.common

import android.content.res.Resources
import androidx.annotation.StringRes
import com.example.rentalreview.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

sealed class SnackbarMessage {
    class ResourceSnackbar(@StringRes val message: Int): SnackbarMessage()

    companion object {
        fun SnackbarMessage.toMessage(resources: Resources): String {
            return when (this) {
                is ResourceSnackbar -> resources.getString(this.message)
            }
        }

        /** Their own messages are technical and only in English. */
        fun Throwable.toSnackbarMessage(): SnackbarMessage = ResourceSnackbar(
            when (this) {
                is FirebaseNetworkException -> R.string.network_error
                is FirebaseTooManyRequestsException -> R.string.too_many_requests_error
                is FirebaseAuthUserCollisionException -> R.string.email_in_use_error
                // Before the next one, which includes it
                is FirebaseAuthWeakPasswordException -> R.string.password_error
                is FirebaseAuthInvalidCredentialsException ->
                    if (errorCode == "ERROR_INVALID_EMAIL") R.string.email_error else R.string.credentials_error
                is FirebaseAuthInvalidUserException -> R.string.credentials_error
                is FirebaseFirestoreException ->
                    if (code == FirebaseFirestoreException.Code.UNAVAILABLE) R.string.network_error
                    else R.string.generic_error
                else -> R.string.generic_error
            }
        )
    }
}
