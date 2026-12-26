package com.example.rentalreview.screen.myReviews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.ui.components.BackTopBar
import com.example.rentalreview.ui.components.EmptyState
import com.example.rentalreview.ui.components.LoadingState
import com.example.rentalreview.ui.components.ReviewCard
import com.example.rentalreview.ui.components.ReviewsGrid
import com.example.rentalreview.ui.theme.RentalReviewTheme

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

    MyReviewsContent(uiState, onEditReviewClick, viewModel::deleteReview, onReviewClick, onBackClick)
}

@Composable
fun MyReviewsContent(
    uiState: ReviewScreenUiState,
    onEditReviewClick: (String) -> Unit,
    onDeleteReview: (String) -> Unit,
    onReviewClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    var idToDelete by rememberSaveable { mutableStateOf<String?>(null) }

    uiState.reviews.find { it != null && it.id == idToDelete }?.let { review ->
        DeleteReviewDialog(
            title = review.title,
            onConfirm = {
                idToDelete = null
                onDeleteReview(review.id)
            },
            onDismiss = { idToDelete = null }
        )
    }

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
                // Without the key, the next card would inherit the photo position of a deleted one
                key(review.id) {
                    ReviewCard(
                        review = review,
                        userId = uiState.userId,
                        onClick = { onReviewClick(review.id) },
                        menu = {
                            ReviewMenu(
                                isDeleting = review.id in uiState.deletingIds,
                                onEdit = { onEditReviewClick(review.id) },
                                onDelete = { idToDelete = review.id }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewMenu(isDeleting: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    if (isDeleting) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                Modifier
                    .size(24.dp)
                    .semantics { contentDescription = "Deleting review" },
                strokeWidth = 2.dp
            )
        }
        return
    }
    Row {
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Edit review")
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete review",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun DeleteReviewDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete review?") },
        text = {
            Text(
                "This cannot be undone. The review and its comments will be deleted: \"$title\"",
                maxLines = 8,
                overflow = TextOverflow.Ellipsis
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Preview
@Composable
private fun DeleteReviewDialogPreview() {
    RentalReviewTheme { DeleteReviewDialog("Sunny apartment near the park", {}, {}) }
}
