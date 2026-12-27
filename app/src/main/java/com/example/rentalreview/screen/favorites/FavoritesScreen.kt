package com.example.rentalreview.screen.favorites

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.screen.moderation.ModerationDialogs
import com.example.rentalreview.screen.moderation.ModerationViewModel
import com.example.rentalreview.ui.components.BackTopBar
import com.example.rentalreview.ui.components.EmptyState
import com.example.rentalreview.ui.components.LoadingState
import com.example.rentalreview.ui.components.ReviewCard
import com.example.rentalreview.ui.components.ReviewsGrid

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel = hiltViewModel(),
    moderation: ModerationViewModel = hiltViewModel(),
    onReviewClick: (String) -> Unit,
    onBackClick: () -> Unit
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Also reloads when coming back from a review
    LaunchedEffect(Unit) { viewModel.getMyFavsReviews() }

    ModerationDialogs(moderation, viewModel::hideBlocked)
    Scaffold(topBar = { BackTopBar(stringResource(R.string.favorites), onBackClick) }) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        when {
            uiState.reviews.isEmpty() && uiState.isLoading -> LoadingState(modifier)
            uiState.reviews.isEmpty() -> EmptyState(
                title = stringResource(R.string.no_favorites),
                description = stringResource(R.string.no_favorites_hint),
                modifier = modifier
            )
            else -> ReviewsGrid(uiState.reviews, modifier) { index, review ->
                val userId = uiState.userId
                ReviewCard(
                    review = review,
                    userId = userId,
                    onClick = { onReviewClick(review.id) },
                    onLike = {
                        if (userId in review.likesIds) viewModel.unlikeReview(review.id, index)
                        else viewModel.likeReview(review.id, index)
                    },
                    onFavorite = {
                        if (userId in review.favoriteIds) viewModel.removeFavorite(review.id, index)
                        else viewModel.addFavorite(review.id, index)
                    },
                    onToggleComments = { viewModel.onShowCommentClick(index) },
                    comment = uiState.comment,
                    onCommentChange = viewModel::onCommentChange,
                    onSendComment = { viewModel.addNewComment(review.id, index) },
                    moderation = moderation
                )
            }
        }
    }
}
