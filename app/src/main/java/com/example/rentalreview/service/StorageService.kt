package com.example.rentalreview.service

import com.example.rentalreview.model.Review

/** What it returns leaves out reviews and comments of the people blocked in [ModerationService]. */
interface StorageService {

    suspend fun saveReview(review: Review)
    suspend fun getReviews(): List<Review?>
    suspend fun getMoreReviews(lastReview: Review): List<Review?>
    suspend fun updateLikes(reviewId: String, userId: String)
    suspend fun removeLike(reviewId: String, userId: String)
    suspend fun comment(reviewId: String, userId: String, userName: String, comment: String)
    suspend fun addFavorite(reviewId: String, userId: String)
    suspend fun removeFavorite(reviewId: String, userId: String)
    suspend fun findMyReviews(userId: String): List<Review?>
    suspend fun getReviewById(reviewId: String): Review?
    /** Whether people without an account can read it on the website. */
    suspend fun isOpenToVisitors(reviewId: String): Boolean
    suspend fun updateReview(reviewId: String, review: Review)
    suspend fun deleteReview(reviewId: String)
    /** Deletes the user's reviews and reports, and removes their likes, favorites and comments from the others. */
    suspend fun deleteUserData(userId: String)
    suspend fun getFavoriteReviews(userId: String): List<Review?>
    suspend fun getReviewsByCity(city: String): List<Review?>
}