package com.example.rentalreview.service.impl

import com.example.rentalreview.helper.toReview
import com.example.rentalreview.model.Comments
import com.example.rentalreview.model.Review
import com.example.rentalreview.service.ModerationService
import com.example.rentalreview.service.StorageService
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.tasks.await


class StorageServiceImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val moderationService: ModerationService
) : StorageService  {

    override suspend fun saveReview(review: Review) {
        val document = firestore.collection(REVIEWS).document()
        firestore.runBatch { batch ->
            batch.set(document, review)
            if (review.openToVisitors) {
                batch.set(publicCopy(document.id), review.content() + (CREATE_AT to FieldValue.serverTimestamp()))
            }
        }.await()
    }

    override suspend fun getReviews(): List<Review?> = feedPage { it }

    override suspend fun getMoreReviews(lastReview: Review): List<Review?> =
        feedPage { it.startAfter(lastReview.timestamp) }

    /** Reads on when blocked people leave the page short, or the feed would take it as the end. */
    private suspend fun feedPage(start: (Query) -> Query): List<Review> {
        val blocked = moderationService.loadBlocked().keys
        val newest = firestore.collection(REVIEWS).orderBy(CREATE_AT, Query.Direction.DESCENDING)
        val page = mutableListOf<Review>()
        var query = start(newest)
        while (true) {
            val documents = query.limit(FEED_PAGE).get().await().documents
            page += documents.map { it.toReview() }.without(blocked)
            if (page.size >= FEED_PAGE || documents.size < FEED_PAGE) return page
            query = newest.startAfter(documents.last())
        }
    }

    private fun List<Review>.without(blocked: Set<String>) =
        filterNot { it.userId in blocked }.map { it.withoutCommentsOf(blocked) }

    private fun Review.withoutCommentsOf(blocked: Set<String>) =
        copy(comments = comments.filterNot { it.userId in blocked }.toMutableList())

    override suspend fun updateLikes(reviewId: String, userId: String) {

        firestore.collection(REVIEWS)
            .document(reviewId)
            .update(LIKES_IDS, FieldValue.arrayUnion(userId))
            .await()
    }

    override suspend fun removeLike(reviewId: String, userId: String) {
        firestore.collection(REVIEWS)
            .document(reviewId)
            .update(LIKES_IDS, FieldValue.arrayRemove(userId))
            .await()
    }

    override suspend fun comment(
        reviewId: String,
        userId: String,
        userName: String,
        comment: String
    ) {
        firestore
            .collection(REVIEWS)
            .document(reviewId)
            .update(COMMENTS, FieldValue.arrayUnion(Comments(userId, comment, Date(), userName)))
            .await()
    }

    override suspend fun addFavorite(reviewId: String, userId: String) {
        firestore
            .collection(REVIEWS)
            .document(reviewId)
            .update(FAVORITES, FieldValue.arrayUnion(userId))
            .await()
    }

    override suspend fun removeFavorite(reviewId: String, userId: String) {
        firestore
            .collection(REVIEWS)
            .document(reviewId)
            .update(FAVORITES, FieldValue.arrayRemove(userId))
            .await()
    }

    override suspend fun findMyReviews(userId: String): List<Review?> {
        val myReviews = firestore.collection(REVIEWS).orderBy(CREATE_AT).whereEqualTo("userId", userId).get().await()
        return myReviews.toReviewsNewestFirst()
    }

    override suspend fun getReviewById(reviewId: String): Review? {
        val doc = firestore.collection(REVIEWS).document(reviewId).get().await()
        return if (doc.exists()) doc.toReview().withoutCommentsOf(moderationService.loadBlocked().keys) else null
    }

    override suspend fun updateReview(
        reviewId: String,
        review: Review
    ) {
        val document = firestore.collection(REVIEWS).document(reviewId)
        val content = review.content()
        // As it was saved: a Date would lose part of it, and the copy must be exactly the same
        val timestamp = if (review.openToVisitors) document.get().await().getTimestamp(CREATE_AT) else null
        firestore.runBatch { batch ->
            batch.update(document, content)
            if (review.openToVisitors) batch.set(publicCopy(reviewId), content + listOfNotNull(timestamp?.let { CREATE_AT to it }))
            else batch.delete(publicCopy(reviewId))
        }.await()
    }

    override suspend fun isOpenToVisitors(reviewId: String) = publicCopy(reviewId).get().await().exists()

    /** What visitors of the website read. The security rules require it to be equal to the review. */
    private fun publicCopy(reviewId: String) = firestore.collection(PUBLIC_REVIEWS).document(reviewId)

    /**
     * Only the fields editable in the form: likes, comments, favorites, author and timestamp must
     * survive an edit, and visitors must not see who wrote, liked or commented.
     */
    private fun Review.content() = mapOf(
        "title" to title,
        "type" to type,
        "platform" to platform,
        "listingUrl" to listingUrl,
        "startDate" to startDate,
        "endDate" to endDate,
        "rating" to rating,
        "review" to review,
        "address" to address,
        "imageUri" to imageUri
    )

    /** Likes, comments and favorites live in the document and go with it; the photos stay on Cloudinary. */
    override suspend fun deleteReview(reviewId: String) {
        firestore.runBatch { batch ->
            batch.delete(firestore.collection(REVIEWS).document(reviewId))
            batch.delete(publicCopy(reviewId))
        }.await()
    }

    /**
     * Reads every review: Firestore cannot search for the author inside the comments. Can be
     * repeated if it fails halfway.
     */
    override suspend fun deleteUserData(userId: String) {
        firestore.collection(ModerationServiceImpl.REPORTS).whereEqualTo("reporterId", userId)
            .get(Source.SERVER).await().documents.forEach { it.reference.delete().await() }
        var page = firestore.collection(REVIEWS).orderBy(FieldPath.documentId()).limit(PAGE_TO_CLEAN)
        while (true) {
            // Never from the cache, which may not have everything
            val documents = page.get(Source.SERVER).await().documents
            documents.forEach { removeUser(it, userId) }
            if (documents.size < PAGE_TO_CLEAN) return
            page = page.startAfter(documents.last())
        }
    }

    private suspend fun removeUser(review: DocumentSnapshot, userId: String) {
        if (review.getString("userId") == userId) {
            deleteReview(review.id)
            return
        }
        for (field in listOf(LIKES_IDS, FAVORITES)) {
            if (userId in (review.get(field) as? List<*>).orEmpty()) {
                review.reference.update(field, FieldValue.arrayRemove(userId)).await()
            }
        }
        (review.get(COMMENTS) as? List<*>).orEmpty()
            .filter { (it as? Map<*, *>)?.get("userId") == userId }
            .forEach { review.reference.update(COMMENTS, FieldValue.arrayRemove(it)).await() }
    }

    override suspend fun getFavoriteReviews(userId: String): List<Review?> {
        val result = firestore
            .collection(REVIEWS)
            .whereArrayContains(FAVORITES, userId)
            .get()
            .await()
        return result.toReviewsNewestFirst()
    }

    override suspend fun getReviewsByCity(city: String): List<Review?> {
        val result = firestore
            .collection(REVIEWS)
            .whereEqualTo(CITY, city)
            .get()
            .await()
        return result.toReviewsNewestFirst()
    }

    /**
     * For filtered queries, which return every match: sorting here avoids a composite index
     * for each filter.
     */
    private suspend fun QuerySnapshot.toReviewsNewestFirst(): List<Review> =
        documents.map { it.toReview() }.without(moderationService.loadBlocked().keys).sortedByDescending { it.timestamp }

    companion object Collections{
        const val REVIEWS = "reviews"
        const val PUBLIC_REVIEWS = "publicReviews"
        const val FEED_PAGE = 6L
        const val PAGE_TO_CLEAN = 100L
        const val CREATE_AT = "timestamp"
        const val LIKES_IDS = "likesIds"
        const val COMMENTS = "comments"
        const val FAVORITES = "favoriteIdsUsers"
        const val CITY = "address.city.name"
    }
}
