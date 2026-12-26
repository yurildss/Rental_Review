package com.example.rentalreview.screen.myReviews

import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import com.example.rentalreview.common.SnackbarManager
import com.example.rentalreview.common.SnackbarMessage
import com.example.rentalreview.model.Review
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.screen.home.NavItem
import com.example.rentalreview.screen.home.ReviewUiState
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
/**
 * View model for my reviews screen
 * @param storageService
 * @param accountService
 * @property _uiState
 * @property uiState
 * get initial my reviews from storageService and convert to ReviewUiState
 * to show in the screen
 */
class MyReviewsViewModel @Inject constructor(
    private val storageService: StorageService,
    private val accountService: AccountService,
) : RentalReviewAppViewModel() {

    val _uiState = MutableStateFlow(ReviewScreenUiState())
    val uiState = _uiState.asStateFlow()

    /**
     * Get my reviews from storageService
     */
    fun getMyReviews(){

        _uiState.update { it.copy(isLoading = true) }
        launchCatching {
            try {
                val userId = accountService.currentUserId
                val reviews = withContext(Dispatchers.IO) { storageService.findMyReviews(userId) }
                _uiState.update { state ->
                    state.copy(
                        userId = userId,
                        reviews = reviews.map { it?.toReviewUiState() }.toMutableList()
                    )
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }

    }

    /**
     * Delete one of my reviews. It leaves the list only after the service confirms,
     * and taps on a review that is already being deleted are ignored.
     */
    fun deleteReview(reviewId: String){
        val state = _uiState.value
        if (reviewId in state.deletingIds || state.reviews.none { it?.id == reviewId }) return

        _uiState.update { it.copy(deletingIds = it.deletingIds + reviewId) }
        launchCatching {
            try {
                withContext(Dispatchers.IO) { storageService.deleteReview(reviewId) }
                _uiState.update { current ->
                    current.copy(reviews = current.reviews.filterNot { it?.id == reviewId }.toMutableList())
                }
                SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Review deleted"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MyReviewsViewModel", "Failed to delete review: ${e.message}")
                SnackbarManager.showMessage(
                    SnackbarMessage.StringSnackbar("Failed to delete review. Please try again.")
                )
            } finally {
                _uiState.update { it.copy(deletingIds = it.deletingIds - reviewId) }
            }
        }
    }

    /***
     * Convert to data class ReviewUiState
     */
    fun Review.toReviewUiState(): ReviewUiState {
        return ReviewUiState(
            id = id,
            title = title,
            rating = rating,
            review = review,
            type = type,
            platform = platform,
            startDate = startDate,
            endDate = endDate,
            address = address,
            likesIds = likesIds,
            comments = comments,
            timestamp = timestamp,
            favoriteIds = favoriteIdsUsers,
            imageUrl = imageUri,
            authorId = userId
        )
    }

}

/**
 * Data class for my reviews screen
 * @property userId user id
 * @property reviews list of my reviews
 * @property otherReviews list of other users reviews
 * @property showComment show comment section
 * @property showOtherUsersComments show other users comments
 * @property deletingIds reviews waiting for the service to delete them
 */
data class ReviewScreenUiState(
    val userId: String = "",
    val reviews: MutableList<ReviewUiState?> = mutableListOf(),
    val otherReviews: List<Review?> = emptyList(),
    val showComment: Boolean = false,
    val showOtherUsersComments: Boolean = false,
    val deletingIds: Set<String> = emptySet(),
    // The screen loads the list as soon as it opens
    val isLoading: Boolean = true
)