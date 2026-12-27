package com.example.rentalreview.screen.home

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.screen.ads.adsFor
import com.example.rentalreview.screen.moderation.ModerationActions
import com.example.rentalreview.screen.moderation.ModerationDialogs
import com.example.rentalreview.screen.moderation.ModerationViewModel
import com.example.rentalreview.screen.perfil.ProfileScreen
import com.example.rentalreview.screen.review.ReviewEntryScreen
import com.example.rentalreview.screen.search.SearchScreen
import com.example.rentalreview.ui.components.EmptyState
import com.example.rentalreview.ui.components.LoadingState
import com.example.rentalreview.ui.components.ReviewCard
import com.example.rentalreview.ui.components.ReviewsGrid
import com.example.rentalreview.ui.components.adSlots
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun FeedScreen(
    onSave: () -> Unit,
    onMyReviewsClick: () -> Unit,
    onMyFavoritesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onReviewClick: (String) -> Unit,
    navAfterLogOut: () -> Unit,
    viewModel: FeedScreenViewModel = hiltViewModel(),
    moderation: ModerationViewModel = hiltViewModel()
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ads = adsFor(adSlots(uiState.reviews.size))

    ModerationDialogs(moderation, viewModel::hideBlocked)
    HomeScaffold(uiState.navItems, uiState.selectedItem, viewModel::onNavItemClicked) { page ->
        when(page){
            0 -> FeedContent(
                uiState = uiState,
                ads = ads,
                moderation = moderation,
                onRefresh = viewModel::getInitialReviews,
                onLoadNextPage = viewModel::getMoreReviews,
                onLike = viewModel::likeReview,
                onUnlike = viewModel::unlikeReview,
                onFavorite = viewModel::addFavorite,
                onRemoveFavorite = viewModel::removeFavorite,
                onToggleComments = viewModel::onShowCommentClick,
                onCommentChange = viewModel::onCommentChange,
                onSendComment = viewModel::addNewComment,
                onReviewClick = onReviewClick
            )
            1 -> SearchScreen(onReviewClick = onReviewClick)
            2 -> ReviewEntryScreen(onSaved = onSave)
            3 -> ProfileScreen(
                onMyReviewsClick = onMyReviewsClick,
                onMyFavoritesClick = onMyFavoritesClick,
                onSettingsClick = onSettingsClick,
                navAfterLogOut = navAfterLogOut
            )
        }
    }
}

/** Bottom bar on phones; side rail on tablets and in landscape. */
@Composable
fun HomeScaffold(
    navItems: List<NavItem>,
    selectedItem: NavItem,
    onItemClick: (NavItem) -> Unit,
    page: @Composable (Int) -> Unit
) {
    val pagerState = rememberPagerState(
        initialPage = navItems.indexOf(selectedItem).coerceAtLeast(0)
    ) { navItems.size }

    LaunchedEffect(selectedItem) {
        val index = navItems.indexOf(selectedItem)
        if (index != -1) pagerState.scrollToPage(index)
    }

    BoxWithConstraints {
        val useRail = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
            if (useRail) SideRail(navItems, selectedItem, onItemClick)
            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = { if (!useRail) BottomBar(navItems, selectedItem, onItemClick) }
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    // Tabs change from the navigation only: swiping belongs to the photos
                    userScrollEnabled = false,
                    modifier = Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) { page(it) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedContent(
    uiState: FeedScreenUiState,
    ads: List<InlineAd> = emptyList(),
    moderation: ModerationActions? = null,
    onRefresh: () -> Unit = {},
    onLoadNextPage: () -> Unit = {},
    onLike: (id: String, index: Int) -> Unit = { _, _ -> },
    onUnlike: (id: String, index: Int) -> Unit = { _, _ -> },
    onFavorite: (id: String, index: Int) -> Unit = { _, _ -> },
    onRemoveFavorite: (id: String, index: Int) -> Unit = { _, _ -> },
    onToggleComments: (index: Int) -> Unit = {},
    onCommentChange: (String) -> Unit = {},
    onSendComment: (id: String, index: Int) -> Unit = { _, _ -> },
    onReviewClick: (String) -> Unit = {}
) {
    if (uiState.reviews.isEmpty()) {
        if (uiState.isLoading) LoadingState()
        else EmptyState(
            title = stringResource(R.string.no_reviews),
            description = stringResource(R.string.no_reviews_hint),
            actionLabel = stringResource(R.string.refresh),
            onAction = onRefresh
        )
        return
    }
    PullToRefreshBox(isRefreshing = uiState.isLoading, onRefresh = onRefresh) {
        ReviewsGrid(
            reviews = uiState.reviews,
            modifier = Modifier.testTag("homeScreen"),
            header = {
                Text(
                    stringResource(R.string.latest_reviews),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            },
            onLoadNextPage = onLoadNextPage,
            ads = ads
        ) { index, review ->
            val userId = uiState.userId
            ReviewCard(
                review = review,
                userId = userId,
                onClick = { onReviewClick(review.id) },
                onLike = {
                    if (userId in review.likesIds) onUnlike(review.id, index) else onLike(review.id, index)
                },
                onFavorite = {
                    if (userId in review.favoriteIds) onRemoveFavorite(review.id, index)
                    else onFavorite(review.id, index)
                },
                onToggleComments = { onToggleComments(index) },
                comment = uiState.comment,
                onCommentChange = onCommentChange,
                onSendComment = { onSendComment(review.id, index) },
                moderation = moderation
            )
        }
    }
}

@Composable
fun BottomBar(
    navItems: List<NavItem>,
    selectedItem: NavItem,
    onItemClick: (NavItem) -> Unit
){
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        navItems.forEach { item ->
            NavigationBarItem(
                selected = selectedItem == item,
                onClick = { onItemClick(item) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResource(item.label)) },
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}

@Composable
private fun SideRail(
    navItems: List<NavItem>,
    selectedItem: NavItem,
    onItemClick: (NavItem) -> Unit
) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Spacer(Modifier.weight(1f))
        navItems.forEach { item ->
            NavigationRailItem(
                selected = selectedItem == item,
                onClick = { onItemClick(item) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResource(item.label)) },
                modifier = Modifier.testTag(item.testTag)
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun HomeScaffoldPreview() {
    RentalReviewTheme {
        val state = FeedScreenUiState()
        HomeScaffold(state.navItems, state.selectedItem, {}) { FeedContent(state) }
    }
}
