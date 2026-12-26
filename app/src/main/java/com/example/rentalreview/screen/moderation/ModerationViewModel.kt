package com.example.rentalreview.screen.moderation

import com.example.rentalreview.R
import com.example.rentalreview.common.SnackbarManager
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.service.ModerationService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Reports and blocks, the same in every screen that shows what other people wrote. */
@HiltViewModel
class ModerationViewModel @Inject constructor(
    private val moderationService: ModerationService
) : RentalReviewAppViewModel(), ModerationActions {

    private val _uiState = MutableStateFlow(ModerationUiState())
    val uiState = _uiState.asStateFlow()
    val blocked = moderationService.blocked

    override fun askReport(target: ModerationTarget) {
        _uiState.value = ModerationUiState(reporting = target)
    }

    override fun askBlock(target: ModerationTarget) {
        _uiState.value = ModerationUiState(blocking = target)
    }

    fun onReasonChange(reason: String) = _uiState.update { it.copy(reason = reason) }

    fun dismiss() {
        if (!_uiState.value.isSending) _uiState.value = ModerationUiState()
    }

    fun report() {
        val state = _uiState.value
        val target = state.reporting ?: return
        send(R.string.report_sent) {
            moderationService.report(target.authorId, target.reviewId, target.comment.orEmpty(), state.reason)
        }
    }

    fun block() {
        val target = _uiState.value.blocking ?: return
        send(R.string.user_blocked) { moderationService.block(target.authorId, target.authorName) }
    }

    /** The dialog only closes when it worked, so the user can try again. */
    private fun send(message: Int, action: suspend () -> Unit) {
        if (_uiState.value.isSending) return
        _uiState.update { it.copy(isSending = true) }
        launchCatching {
            try {
                withContext(Dispatchers.IO) { action() }
                _uiState.value = ModerationUiState()
                SnackbarManager.showMessage(message)
            } finally {
                _uiState.update { it.copy(isSending = false) }
            }
        }
    }
}

data class ModerationUiState(
    val reporting: ModerationTarget? = null,
    val blocking: ModerationTarget? = null,
    val reason: String = "",
    val isSending: Boolean = false
)
