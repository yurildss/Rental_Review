package com.example.rentalreview.screen.favorites

import com.example.rentalreview.model.Comments
import com.example.rentalreview.model.Review
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.screen.home.ReviewUiState
import com.example.rentalreview.screen.home.without
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val storageService: StorageService,
    private val accountService: AccountService
) : RentalReviewAppViewModel() {

    val _uiState = MutableStateFlow(FavoriteScreenUiState())
    val uiState = _uiState.asStateFlow()

    /**
     * Get favorite reviews from storageService
     */
    fun getMyFavsReviews(){
        _uiState.update { it.copy(isLoading = true) }
        launchCatching {
            try {
                val userId = accountService.currentUserId
                val reviews = withContext(Dispatchers.IO) { storageService.getFavoriteReviews(userId) }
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

    fun hideBlocked(blocked: Set<String>) = _uiState.update { it.copy(reviews = it.reviews.without(blocked)) }

    /**
     * Add a new comment to a review
     */
    fun addNewComment(reviewId: String, index: Int){
        launchCatching {
            val currentList = _uiState.value.reviews

            // review with new comment
            val updatedReview = currentList[index]?.copy(
                comments = currentList[index]?.comments?.toMutableList()?.apply {
                    add(Comments(accountService.currentUserId, _uiState.value.comment, userName = accountService.currentUserName))
                } ?: mutableListOf()
            )

            // update review with new comment
            if (updatedReview != null) {
                val updatedList = currentList.toMutableList().apply {
                    this[index] = updatedReview
                }

                // update uiState with a updated review
                _uiState.update { it.copy(reviews = updatedList) }

                //backend
                withContext(Dispatchers.IO) {
                    storageService.comment(
                        reviewId, accountService.currentUserId, accountService.currentUserName, _uiState.value.comment
                    )
                }
                _uiState.update { it.copy(comment = "") }
            }
        }
    }

    /**
     * Show/hide comments on review card at a specific position
     */
    fun onShowCommentClick(index: Int){
        val currentList = _uiState.value.reviews
        val updatedReview = currentList[index]?.copy(
            showComment = !currentList[index]?.showComment!!
        )
        if (updatedReview != null) {
            val updatedList = currentList.toMutableList().apply {
                this[index] = updatedReview
            }
            _uiState.update { it.copy(reviews = updatedList) }
        }
    }

    /**
     * Like a review - add current user id to likesIds list
     */
    fun likeReview(reviewId: String, index: Int) {
        launchCatching {
            val currentUserId = accountService.currentUserId
            val currentList = _uiState.value.reviews

            val updatedReview = currentList[index]?.copy(
                likesIds = currentList[index]?.likesIds?.toMutableList()?.apply {
                    if (!contains(currentUserId)) add(currentUserId)
                } ?: mutableListOf(currentUserId)
            )

            if (updatedReview != null) {
                val updatedList = currentList.toMutableList().apply {
                    this[index] = updatedReview
                }

                _uiState.update { it.copy(reviews = updatedList) }

                //backend
                withContext(Dispatchers.IO) {
                    storageService.updateLikes(reviewId, currentUserId)
                }
            }
        }
    }

    /**
     * Unlike a review - remove current user id from likesIds list
     */
    fun unlikeReview(reviewId: String, index: Int) {
        launchCatching {
            val currentUserId = accountService.currentUserId
            val currentList = _uiState.value.reviews

            val updatedReview = currentList[index]?.copy(
                likesIds = currentList[index]?.likesIds?.toMutableList()?.apply {
                    if(contains(currentUserId)) remove(currentUserId)
                } ?: mutableListOf()
            )

            if (updatedReview != null) {
                val updatedList = currentList.toMutableList().apply {
                    this[index] = updatedReview
                }

                _uiState.update { it.copy(reviews = updatedList) }

                //backend
                withContext(Dispatchers.IO) {
                    storageService.removeLike(reviewId, currentUserId)
                }
            }
        }
    }

    /**
     * Remove a review from favorites
     */
    fun removeFavorite(reviewId: String, index: Int) {
        launchCatching {
            val currentUserId = accountService.currentUserId
            val currentList = _uiState.value.reviews

            val updatedReview = currentList[index]?.copy(
                favoriteIds = currentList[index]?.favoriteIds?.toMutableList()?.apply {
                    if(contains(currentUserId)) remove(currentUserId)
                } ?: mutableListOf()
            )

            if (updatedReview != null) {
                val updatedList = currentList.toMutableList().apply {
                    this[index] = updatedReview
                }

                _uiState.update { it.copy(reviews = updatedList) }

                //backend
                withContext(Dispatchers.IO) {
                    storageService.removeFavorite(reviewId, currentUserId)
                }
            }
        }
    }

    /**
     * Add a review back to favorites
     */
    fun addFavorite(reviewId: String, index: Int) {
        launchCatching {
            val currentUserId = accountService.currentUserId
            _uiState.update { state ->
                state.copy(reviews = state.reviews.mapIndexed { i, review ->
                    if (i == index) review?.copy(
                        favoriteIds = (review.favoriteIds + currentUserId).distinct().toMutableList()
                    ) else review
                }.toMutableList())
            }
            withContext(Dispatchers.IO) { storageService.addFavorite(reviewId, currentUserId) }
        }
    }

    /**
     * Update comment text input
     */
    fun onCommentChange(comment: String){
        _uiState.update { it.copy(comment = comment) }
    }

    /***
     * Convert Review model to ReviewUiState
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

    /***
     * Convert ReviewUiState to Review model
     */
    fun ReviewUiState.toReview(): Review {
        return Review(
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
            timestamp = timestamp
        )
    }

}

/**
 * Data class for favorites screen
 * @property userId current user id
 * @property reviews list of favorite reviews
 * @property comment current comment text being typed
 * @property showOtherUsersComments flag to show/hide other users comments
 */
data class FavoriteScreenUiState(
    val userId: String = "",
    val reviews: MutableList<ReviewUiState?> = mutableListOf(),
    val comment: String = "",
    val showOtherUsersComments: Boolean = false,
    // The screen loads the list as soon as it opens
    val isLoading: Boolean = true
)