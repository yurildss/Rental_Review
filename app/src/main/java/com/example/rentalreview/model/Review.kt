package com.example.rentalreview.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Review model
 */
data class Review(
    @DocumentId val id: String = "",
    @ServerTimestamp val timestamp: Date? = null,
    val title: String = "",
    val rating: Int = 0,
    val review: String = "",
    val type: String = "",
    val platform: String = "",
    val listingUrl: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val address: Address = Address(),
    val likesIds: MutableList<String> = mutableListOf(),
    val comments: MutableList<Comments> = mutableListOf(),
    val favoriteIdsUsers: MutableList<String> = mutableListOf(),
    val userId: String = "",
    val imageUri: MutableList<String> = mutableListOf(),
    /** Whether people without an account can read it on the website. Only used to save: see `StorageServiceImpl`. */
    @get:Exclude val openToVisitors: Boolean = false
)