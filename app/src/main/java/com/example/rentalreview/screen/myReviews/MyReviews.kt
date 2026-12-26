package com.example.rentalreview.screen.myReviews

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.ui.components.BackTopBar
import com.example.rentalreview.ui.components.EmptyState
import com.example.rentalreview.ui.components.LoadingState
import com.example.rentalreview.ui.components.ReviewCard
import com.example.rentalreview.ui.components.ReviewsGrid

@Composable
fun MyReviewsScreen(
    viewModel: MyReviewsViewModel = hiltViewModel(),
    onEditReviewClick: (String) -> Unit,
    onReviewClick: (String) -> Unit,
    onBackClick: () -> Unit
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Also reloads when coming back from editing a review
    LaunchedEffect(Unit) { viewModel.getMyReviews() }

    MyReviewsContent(uiState, onEditReviewClick, onReviewClick, onBackClick)
}

@Composable
fun MyReviewsContent(
    uiState: ReviewScreenUiState,
    onEditReviewClick: (String) -> Unit,
    onReviewClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    Scaffold(topBar = { BackTopBar("My reviews", onBackClick) }) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        when {
            uiState.reviews.isEmpty() && uiState.isLoading -> LoadingState(modifier)
            uiState.reviews.isEmpty() -> EmptyState(
                title = "You have no reviews yet",
                description = "Share your experience from the New review tab.",
                modifier = modifier
            )
            else -> ReviewsGrid(uiState.reviews, modifier) { _, review ->
                ReviewCard(
                    review = review,
                    userId = uiState.userId,
                    onClick = { onReviewClick(review.id) },
                    menu = {
                        IconButton(onClick = { onEditReviewClick(review.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit review")
                        }
                    }
                )
            }
        }
    }
}
