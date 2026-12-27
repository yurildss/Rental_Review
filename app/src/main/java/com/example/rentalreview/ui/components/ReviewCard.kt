package com.example.rentalreview.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.rentalreview.R
import com.example.rentalreview.model.Address
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Comments
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.model.State
import com.example.rentalreview.screen.home.ReviewUiState
import com.example.rentalreview.screen.moderation.ModerationActions
import com.example.rentalreview.screen.moderation.ModerationMenu
import com.example.rentalreview.screen.moderation.commentTarget
import com.example.rentalreview.screen.moderation.reviewTarget
import com.example.rentalreview.ui.theme.RentalReviewTheme
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * One column on phones, more as the screen gets wider. The [ads] go after the first
 * [REVIEWS_BEFORE_FIRST_AD] reviews and then after every [REVIEWS_BETWEEN_ADS].
 */
@Composable
fun ReviewsGrid(
    reviews: List<ReviewUiState?>,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    onLoadNextPage: () -> Unit = {},
    ads: List<InlineAd> = emptyList(),
    card: @Composable (index: Int, review: ReviewUiState) -> Unit
) {
    val adCount = minOf(ads.size, adSlots(reviews.size))
    val block = REVIEWS_BETWEEN_ADS + 1
    fun adAt(position: Int) =
        (position / block).takeIf { position % block == REVIEWS_BEFORE_FIRST_AD && it < adCount }
    fun reviewAt(position: Int) =
        position - minOf(adCount, (position + block - REVIEWS_BEFORE_FIRST_AD - 1) / block)

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 320.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalItemSpacing = 16.dp
    ) {
        header?.let { item(span = StaggeredGridItemSpan.FullLine) { it() } }
        items(
            count = reviews.size + adCount,
            // An ad arriving late must not move the reviews on the screen
            key = { position -> adAt(position)?.let { "ad $it" } ?: "review ${reviewAt(position)}" },
            contentType = { position -> if (adAt(position) != null) "ad" else "review" }
        ) { position ->
            adAt(position)?.let { AdCard(ads[it]); return@items }
            val index = reviewAt(position)
            reviews[index]?.let { card(index, it) }
            if (index == reviews.lastIndex - 1) {
                LaunchedEffect(reviews.size) { onLoadNextPage() }
            }
        }
    }
}

/**
 * Review summary shared by every list. An action without a callback is read-only (likes and
 * comments show just the count) or hidden (favorite, and reporting or blocking with [moderation]).
 */
@Composable
fun ReviewCard(
    review: ReviewUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    userId: String = "",
    onLike: (() -> Unit)? = null,
    onFavorite: (() -> Unit)? = null,
    onToggleComments: (() -> Unit)? = null,
    comment: String = "",
    onCommentChange: (String) -> Unit = {},
    onSendComment: () -> Unit = {},
    moderation: ModerationActions? = null,
    menu: (@Composable () -> Unit)? = moderation?.takeIf { review.authorId != userId }?.let {
        { ModerationMenu(reviewTarget(review.id, review.authorId, review.title), userId, it) }
    }
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("reviewCard")
    ) {
        Box {
            ReviewImages(review.imageUrl, Modifier.fillMaxWidth().aspectRatio(16f / 10f))
            menu?.let {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) { it() }
            }
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingStars(review.rating)
                Spacer(Modifier.weight(1f))
                TypeTags(review.platform, review.type)
            }
            Text(
                review.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            AddressLine(review.address)
            if (review.review.isNotBlank()) {
                Text(
                    review.review,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LikeButton(review.likesIds, userId, onLike)
            ActionButton(
                painterResource(R.drawable.ic_comment),
                text = review.comments.size.toString(),
                description = stringResource(R.string.comments),
                onClick = onToggleComments
            )
            Spacer(Modifier.weight(1f))
            onFavorite?.let { FavoriteButton(review.favoriteIds.contains(userId), it) }
        }
        AnimatedVisibility(visible = onToggleComments != null && review.showComment) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                review.comments.takeLast(PREVIEW_COMMENTS).forEach { comment ->
                    CommentItem(comment, userId) {
                        moderation?.let { ModerationMenu(commentTarget(review.id, comment), userId, it) }
                    }
                }
                if (review.comments.size > PREVIEW_COMMENTS) {
                    TextButton(onClick = onClick) { Text(stringResource(R.string.view_all_comments, review.comments.size)) }
                }
                CommentInput(comment, onCommentChange, onSendComment)
            }
        }
    }
}

private const val PREVIEW_COMMENTS = 3

@Composable
fun ReviewImages(urls: List<String>, modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.primaryContainer)) {
        if (urls.isEmpty()) {
            Image(
                painterResource(R.drawable.chatgpt_image_12_de_mai__de_2025__21_11_19),
                contentDescription = stringResource(R.string.no_photos),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
        } else {
            val pagerState = rememberPagerState { urls.size }
            HorizontalPager(pagerState, Modifier.fillMaxSize()) { page ->
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(urls[page])
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.property_photo, page + 1, urls.size),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (urls.size > 1) {
                Text(
                    "${pagerState.currentPage + 1}/${urls.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/** Where it was booked, when not a regular rental, and the property type. */
@Composable
fun TypeTags(platform: String, type: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(platform, propertyTypeLabel(type)).filter { it.isNotBlank() }.forEach { TypeTag(it) }
    }
}

@Composable
private fun TypeTag(type: String) {
    Text(
        type,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun AddressLine(address: Address, modifier: Modifier = Modifier, maxLines: Int = 2) {
    val text = address.toDisplayText()
    if (text.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            Icons.Default.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun Address.toDisplayText(): String =
    listOf(street, number, country.localize(city.name), country.localize(state.name), country.localize(country.name))
        .filter { it.isNotBlank() }
        .distinct() // places without cities or states repeat the larger place's name
        .joinToString(", ")

/** Formats the ISO dates stored in a review, e.g. "Jan 10, 2025 – Jan 15, 2025". */
fun formatPeriod(startDate: String, endDate: String): String =
    listOf(startDate, endDate).filter { it.isNotBlank() }.joinToString(" – ") { iso ->
        runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso)!!
                .let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(it) }
        }.getOrDefault(iso)
    }

@Composable
fun LikeButton(likesIds: List<String>, userId: String, onClick: (() -> Unit)?) {
    val liked = likesIds.contains(userId)
    ActionButton(
        rememberVectorPainter(if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp),
        text = likesIds.size.toString(),
        description = if (liked) stringResource(R.string.unlike) else stringResource(R.string.like),
        onClick = onClick,
        selected = liked
    )
}

@Composable
fun FavoriteButton(favorite: Boolean, onClick: () -> Unit) {
    ActionButton(
        rememberVectorPainter(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder),
        text = if (favorite) stringResource(R.string.saved) else stringResource(R.string.save),
        description = null,
        onClick = onClick,
        selected = favorite,
        selectedColor = MaterialTheme.colorScheme.tertiary
    )
}

@Composable
private fun ActionButton(
    icon: Painter,
    text: String,
    description: String?,
    onClick: (() -> Unit)?,
    selected: Boolean = false,
    selectedColor: Color = MaterialTheme.colorScheme.primary
) {
    val color = if (selected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant
    TextButton(
        onClick = onClick ?: {},
        enabled = onClick != null,
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color, disabledContentColor = color)
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(text)
    }
}

@Composable
fun CommentItem(
    comment: Comments,
    currentUserId: String,
    modifier: Modifier = Modifier,
    menu: @Composable () -> Unit = {}
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            Icons.Default.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(6.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(
                if (comment.userId == currentUserId) stringResource(R.string.you) else comment.userName.ifBlank { stringResource(R.string.unnamed_user) },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge
            )
            Text(comment.comment, style = MaterialTheme.typography.bodyMedium)
        }
        menu()
    }
}

@Composable
fun CommentInput(
    comment: String,
    onCommentChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = comment,
            onValueChange = onCommentChange,
            placeholder = { Text(stringResource(R.string.write_comment)) },
            maxLines = 4,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.weight(1f)
        )
        FilledIconButton(
            onClick = {
                // Closes the keyboard, which could otherwise stay open on the next screen
                focusManager.clearFocus()
                onSend()
            },
            enabled = comment.isNotBlank(),
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.send_comment))
        }
    }
}

@Preview
@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ReviewCardPreview() {
    RentalReviewTheme {
        ReviewCard(
            review = ReviewUiState(
                title = "Sunny apartment near the park",
                rating = 4,
                review = "Quiet building and a helpful landlord.",
                type = "Apartment",
                address = Address(
                    street = "Av. Paulista",
                    number = "1000",
                    city = City(1, "São Paulo"),
                    state = State("BR", "São Paulo", "SP"),
                    country = Country("Brazil", "BR", "BRA")
                ),
                comments = mutableListOf(Comments("1", "How is the noise at night?")),
                showComment = true
            ),
            onClick = {},
            userId = "1",
            onLike = {},
            onFavorite = {},
            onToggleComments = {}
        )
    }
}
