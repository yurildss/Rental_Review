package com.example.rentalreview.screen.settings

import android.app.Activity
import com.example.rentalreview.R
import com.example.rentalreview.common.SnackbarManager
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.AdsService
import com.example.rentalreview.service.ModerationService
import com.example.rentalreview.service.StorageService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val accountService: AccountService,
    private val storageService: StorageService,
    private val adsService: AdsService,
    private val moderationService: ModerationService
) : RentalReviewAppViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    val blocked = moderationService.blocked

    val showAdPrivacy: Boolean
        get() = adsService.privacyOptionsRequired

    fun openAdPrivacy(activity: Activity) = adsService.showPrivacyOptions(activity)

    fun changePassword() {
        launchCatching {
            withContext(Dispatchers.IO) {
                accountService.passwordResetEmail(accountService.currentUser.first().email)
            }
            SnackbarManager.showMessage(R.string.password_reset_sent)
        }
    }

    fun openBlocked() {
        launchCatching {
            withContext(Dispatchers.IO) { moderationService.loadBlocked() }
            _uiState.update { it.copy(showingBlocked = true) }
        }
    }

    fun closeBlocked() = _uiState.update { it.copy(showingBlocked = false) }

    fun unblock(userId: String) {
        launchCatching { withContext(Dispatchers.IO) { moderationService.unblock(userId) } }
    }

    fun openDeleteDialog() = _uiState.update { it.copy(confirmingDelete = true) }

    fun closeDeleteDialog() {
        if (!_uiState.value.isDeleting) _uiState.value = SettingsUiState()
    }

    fun onPasswordChange(password: String) = _uiState.update { it.copy(password = password) }

    /** The login goes last: if anything fails before it, the user can try again. */
    fun deleteAccount(onDeleted: () -> Unit) {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true) }
        launchCatching {
            try {
                withContext(Dispatchers.IO) {
                    accountService.confirmPassword(_uiState.value.password)
                    storageService.deleteUserData(accountService.currentUserId)
                    accountService.deleteAccount()
                }
                _uiState.value = SettingsUiState()
                SnackbarManager.showMessage(R.string.account_deleted)
                onDeleted()
            } finally {
                _uiState.update { it.copy(isDeleting = false) }
            }
        }
    }
}

data class SettingsUiState(
    val confirmingDelete: Boolean = false,
    val password: String = "",
    val isDeleting: Boolean = false,
    val showingBlocked: Boolean = false
)
