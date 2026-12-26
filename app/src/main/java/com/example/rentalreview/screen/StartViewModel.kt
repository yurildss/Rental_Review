package com.example.rentalreview.screen

import com.example.rentalreview.Screens
import com.example.rentalreview.service.AccountService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Chooses the first screen from the session Firebase Auth restores from disk.
 *
 * Read once, when the ViewModel is created: a start destination that followed the session would
 * rebuild the navigation graph on every login and logout.
 */
@HiltViewModel
class StartViewModel @Inject constructor(
    accountService: AccountService
) : RentalReviewAppViewModel() {

    val startDestination: Screens =
        if (accountService.currentUserId.isEmpty()) Screens.OPEN_SCREEN else Screens.FEED_SCREEN
}
