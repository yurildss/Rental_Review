package com.example.rentalreview.screen.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.rentalreview.R
import com.example.rentalreview.model.Address
import com.example.rentalreview.model.Comments
import com.example.rentalreview.model.Review
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class FeedScreenViewModel @Inject constructor(
    private val storageService: StorageService,
    private val accountService: AccountService,
) : RentalReviewAppViewModel() {

    val _uiState = MutableStateFlow(FeedScreenUiState())
    val uiState = _uiState.asStateFlow()

    val _userUiState = MutableStateFlow(UserUiState())
    val userUiState = _userUiState.asStateFlow()

    init {
        getInitialReviews()
    }

    fun getInitialReviews(){
        _uiState.update { it.copy(isLoading = true) }
        launchCatching {
            try {
                val reviews = withContext(Dispatchers.IO) { storageService.getReviews() }
                _uiState.update { state ->
                    state.copy(
                        userId = accountService.currentUserId,
                        reviews = reviews.map { it?.toReviewUiState() }.toMutableList()
                    )
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }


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
     * Show comments on review card in a list of reviews on
     * a specific position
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
     * Like a review
     * in a list of reviews
     * in a position with given index
     * add a user id to the likesIds list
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
     * Add a review to favorites
     * add a user id in a list of favoriteIds
     */

    fun addFavorite(reviewId: String, index: Int) {
        launchCatching {
            val currentUserId = accountService.currentUserId
            val currentList = _uiState.value.reviews

            val updatedReview = currentList[index]?.copy(
                favoriteIds = currentList[index]?.favoriteIds?.toMutableList()?.apply {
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
                    storageService.addFavorite(reviewId, currentUserId)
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
            _uiState.update { state ->
                state.copy(reviews = state.reviews.mapIndexed { i, review ->
                    if (i == index) review?.copy(
                        favoriteIds = review.favoriteIds.filterNot { it == currentUserId }.toMutableList()
                    ) else review
                }.toMutableList())
            }
            withContext(Dispatchers.IO) { storageService.removeFavorite(reviewId, currentUserId) }
        }
    }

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

    fun hideBlocked(blocked: Set<String>) {
        val before = _uiState.value.reviews.size
        _uiState.update { it.copy(reviews = it.reviews.without(blocked)) }
        val left = _uiState.value.reviews.size
        // Too short to scroll, which is what loads the next page
        if (left < before && left < MIN_REVIEWS) getInitialReviews()
    }

    fun onNavItemClicked(item: NavItem) {
        _uiState.update { it.copy(selectedItem = item) }
        when(item.description){
            "Home" -> getInitialReviews()
        }
    }

    fun onCommentChange(comment: String){
        _uiState.update { it.copy(comment = comment) }
    }

    fun getMoreReviews(){
        launchCatching {

            val newReviews = withContext(Dispatchers.IO) {
                storageService.getMoreReviews(
                    _uiState.value.reviews.last()?.toReview()!!
                )
            }
            val uiStateList: MutableList<ReviewUiState?> = mutableListOf()
            for (review in newReviews){
                uiStateList.add(review?.toReviewUiState())
            }

            _uiState.value = _uiState.value.copy(
                reviews = (_uiState.value.reviews + uiStateList) as MutableList<ReviewUiState?>,
            )
        }
    }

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

    private companion object {
        const val MIN_REVIEWS = 6
    }
}

data class FeedScreenUiState(
    val userId: String = "",
    val navItems: List<NavItem> = listOf(
        NavItem(
            icon = Icons.Default.Home,
            description = "Home",
            testTag = "homeScreen"
        ),
        NavItem(
            icon = Icons.Default.Search,
            description = "Search",
            label = R.string.search,
            testTag = "searchScreen"
        ),
        NavItem(
            icon = Icons.Default.AddCircle,
            description = "AddCircle",
            label = R.string.nav_new_review,
            testTag = "addScreen"
        ),
        NavItem(
            icon = Icons.Default.AccountCircle,
            description = "AccountCircle",
            label = R.string.nav_profile,
            testTag = "accountScreen"
        )
    ),
    val selectedItem: NavItem = NavItem(
        icon = Icons.Default.Home,
        description = "Home",
        testTag = "homeScreen"
    ),
    val reviews: MutableList<ReviewUiState?> = mutableListOf(),
    val otherReviews: List<Review?> = emptyList(),
    val comment: String = "",
    val showComment: Boolean = false,
    val showOtherUsersComments: Boolean = false,
    val isLoading: Boolean = false
)

data class ReviewUiState(
    val id: String = "",
    val title: String = "",
    val rating: Int = 0,
    val review: String = "",
    val type: String = "",
    val platform: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val address: Address,
    val likesIds: MutableList<String> = mutableListOf(),
    val comments: MutableList<Comments> = mutableListOf(),
    val favoriteIds: MutableList<String> = mutableListOf(),
    val timestamp: Date? = null,
    val showComment: Boolean = false,
    val imageUrl: List<String> = mutableListOf(),
    val authorId: String = ""
)

/** For lists loaded before someone was blocked. */
fun List<ReviewUiState?>.without(blocked: Set<String>): MutableList<ReviewUiState?> =
    filterNot { it != null && it.authorId in blocked }
        .map { review -> review?.copy(comments = review.comments.filterNot { it.userId in blocked }.toMutableList()) }
        .toMutableList()

data class UserUiState(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val favoriteReviews: MutableList<String> = mutableListOf()
)

data class NavItem(
    val icon: ImageVector,
    val description: String,
    @StringRes val label: Int = R.string.nav_home,
    val testTag: String = ""
)
