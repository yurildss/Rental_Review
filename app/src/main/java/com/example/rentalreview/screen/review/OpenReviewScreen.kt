package com.example.rentalreview.screen.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.model.airbnbListingUrl
import com.example.rentalreview.screen.ads.adsFor
import com.example.rentalreview.screen.moderation.ModerationActions
import com.example.rentalreview.screen.moderation.ModerationDialogs
import com.example.rentalreview.screen.moderation.ModerationMenu
import com.example.rentalreview.screen.moderation.ModerationViewModel
import com.example.rentalreview.screen.moderation.commentTarget
import com.example.rentalreview.screen.moderation.reviewTarget
import com.example.rentalreview.ui.components.AdCard
import com.example.rentalreview.ui.components.AddressLine
import com.example.rentalreview.ui.components.BackTopBar
import com.example.rentalreview.ui.components.CommentInput
import com.example.rentalreview.ui.components.CommentItem
import com.example.rentalreview.ui.components.EmptyState
import com.example.rentalreview.ui.components.FavoriteButton
import com.example.rentalreview.ui.components.LikeButton
import com.example.rentalreview.ui.components.LoadingState
import com.example.rentalreview.ui.components.RatingStars
import com.example.rentalreview.ui.components.ReviewImages
import com.example.rentalreview.ui.components.TypeTags
import com.example.rentalreview.ui.components.formatPeriod
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun OpenReviewScreen(
    onBackClick: () -> Unit,
    viewModel: OpenReviewScreenViewModel = hiltViewModel(),
    moderation: ModerationViewModel = hiltViewModel()
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ModerationDialogs(moderation) { blocked ->
        if (uiState.authorId in blocked) onBackClick() else viewModel.hideBlocked(blocked)
    }
    OpenReviewContent(
        uiState = uiState,
        moderation = moderation,
        ad = adsFor(if (uiState.id.isEmpty() || uiState.notFound) 0 else 1).firstOrNull(),
        onBackClick = onBackClick,
        onLike = viewModel::likeReview,
        onFavorite = viewModel::addFavorite,
        onCommentChange = viewModel::onCommentChange,
        onSendComment = viewModel::addNewComment
    )
}

@Composable
fun OpenReviewContent(
    uiState: ReviewUiState,
    ad: InlineAd? = null,
    moderation: ModerationActions? = null,
    onBackClick: () -> Unit = {},
    onLike: () -> Unit = {},
    onFavorite: () -> Unit = {},
    onCommentChange: (String) -> Unit = {},
    onSendComment: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.review), onBackClick) {
                if (uiState.id.isNotEmpty()) moderation?.let {
                    ModerationMenu(reviewTarget(uiState.id, uiState.authorId, uiState.title), uiState.userId, it)
                }
            }
        },
        bottomBar = {
            if (!uiState.notFound) Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                CommentInput(
                    comment = uiState.commentEntry,
                    onCommentChange = onCommentChange,
                    onSend = onSendComment,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        if (uiState.notFound) {
            EmptyState(
                title = stringResource(R.string.review_not_available),
                description = stringResource(R.string.review_deleted_view),
                modifier = modifier
            )
            return@Scaffold
        }
        if (uiState.id.isEmpty()) {
            LoadingState(modifier)
            return@Scaffold
        }
        BoxWithConstraints(modifier.fillMaxSize()) {
            if (maxWidth >= 720.dp) {
                Row(
                    Modifier.padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    ReviewImages(
                        uiState.imageUrl,
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(bottom = 24.dp)
                            .clip(MaterialTheme.shapes.large)
                    )
                    ReviewDetails(uiState, ad, moderation, onLike, onFavorite, Modifier.weight(1f), showImages = false)
                }
            } else {
                ReviewDetails(uiState, ad, moderation, onLike, onFavorite, Modifier.fillMaxSize(), showImages = true)
            }
        }
    }
}

@Composable
private fun ReviewDetails(
    uiState: ReviewUiState,
    ad: InlineAd?,
    moderation: ModerationActions?,
    onLike: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier,
    showImages: Boolean
) {
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 24.dp)) {
        // With keys, an ad arriving late does not move what is being read
        if (showImages) item("images") {
            ReviewImages(uiState.imageUrl, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        }
        item("review") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(uiState.title, style = MaterialTheme.typography.headlineMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RatingStars(uiState.rating, size = 24.dp)
                    TypeTags(uiState.platform, uiState.type)
                }
                AddressLine(uiState.address, maxLines = Int.MAX_VALUE)
                val period = formatPeriod(uiState.startDate, uiState.endDate)
                if (period.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = stringResource(R.string.rental_period),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            period,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(uiState.review, style = MaterialTheme.typography.bodyLarge)
                // Checked again: what is saved may not come from this app
                airbnbListingUrl(uiState.listingUrl)?.let { url ->
                    val uriHandler = LocalUriHandler.current
                    OutlinedButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                        Text(stringResource(R.string.view_on_airbnb))
                    }
                }
            }
        }
        item("actions") {
            Row(Modifier.padding(horizontal = 4.dp)) {
                LikeButton(uiState.likesIds, uiState.userId, onLike)
                FavoriteButton(uiState.userId in uiState.favoriteIds, onFavorite)
            }
            HorizontalDivider(Modifier.padding(16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        // Below the divider, away from the like and save buttons
        ad?.let {
            item("ad") { AdCard(it, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) }
        }
        item("commentsTitle") {
            Text(
                stringResource(R.string.comments_count, uiState.comments.size),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        if (uiState.comments.isEmpty()) item("noComments") {
            Text(
                stringResource(R.string.no_comments),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        items(uiState.comments) { comment ->
            CommentItem(comment, uiState.userId, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                moderation?.let { ModerationMenu(commentTarget(uiState.id, comment), uiState.userId, it) }
            }
        }
    }
}

@Preview
@Composable
fun OpenReviewScreenPreview() {
    RentalReviewTheme {
        OpenReviewContent(
            ReviewUiState(id = "1", title = "Sunny apartment", rating = 4, type = "Apartment", review = "Loved it.")
        )
    }
}
