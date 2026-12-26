package com.example.rentalreview.screen.myReviews

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.screen.review.ReviewEntryForm
import com.example.rentalreview.ui.components.BackTopBar
import com.example.rentalreview.ui.components.EmptyState

@Composable
fun ReviewEditEntryScreen(
    onSaved: () -> Unit = {},
    onBackClick: () -> Unit = {},
    viewModel: EditReviewViewModel = hiltViewModel(),
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val startDate by viewModel.startDate.collectAsStateWithLifecycle()
    val endDate by viewModel.endDate.collectAsStateWithLifecycle()
    val notFound by viewModel.notFound.collectAsStateWithLifecycle()

    Scaffold(topBar = { BackTopBar("Edit review", onBackClick) }) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        if (notFound) {
            EmptyState(
                title = "Review not available",
                description = "It has been deleted and can no longer be edited.",
                modifier = modifier
            )
            return@Scaffold
        }
        ReviewEntryForm(
            modifier = modifier,
            saveLabel = "Save changes",
            canSave = viewModel.isFormValid(startDate, endDate, uiState),
            uiState = uiState,
            onSaved = { viewModel.onSave(onSaved) },
            startDate = startDate,
            endDate = endDate,
            updateExpandedOptions = viewModel::updateExpandedOptions,
            typeRental = viewModel::typeRental,
            openDialog = viewModel::openDialog,
            closeDialog = viewModel::closeDialog,
            onRatingChanged = viewModel::onRatingChanged,
            updateReview = viewModel::updateReview,
            onDateRangeSelected = viewModel::onDateRangeSelected,
            onTitleChanged = viewModel::onTitleChanged,
            onPlatformChanged = viewModel::onPlatformChanged,
            onListingUrlChanged = viewModel::onListingUrlChanged,
            onStreetChanged = viewModel::onStreetChanged,
            onNumberChanged = viewModel::onNumberChanged,
            onCountrySelected = viewModel::onCountryChanged,
            onCountryExpandedOptions = viewModel::onCountryExpandedOptions,
            onStateExpandedOptions = viewModel::onStateExpandedOptions,
            onCityExpandedOptions = viewModel::onCityExpandedOptions,
            onStateSelected = viewModel::onStateSelected,
            onCitySelected = viewModel::onCitySelected,
            onImageSelect = viewModel::onImageSelect
        )
    }
}
