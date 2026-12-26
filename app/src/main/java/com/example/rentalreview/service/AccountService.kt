package com.example.rentalreview.service

import com.example.rentalreview.model.Review
import com.example.rentalreview.model.User
import kotlinx.coroutines.flow.Flow

interface AccountService {

    val currentUserId: String
    /** Empty when nobody is logged in or the account has no name. */
    val currentUserName: String
    val currentUser: Flow<User>

    suspend fun register(email: String, password: String, name: String)
    suspend fun authenticate(email: String, password: String)
    suspend fun logOut()
    suspend fun passwordResetEmail(email: String)
    /** Fails when [password] is wrong. Firebase asks for it before deleting an account. */
    suspend fun confirmPassword(password: String)
    /** Deletes the login and the profile. Reviews and interactions: [StorageService.deleteUserData]. */
    suspend fun deleteAccount()
}