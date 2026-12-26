package com.example.rentalreview.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Comments model
 *
 * @property userName name of the author when commenting; empty in comments saved before it existed
 */
data class Comments(
    val userId: String = "",
    val comment: String = "",
    @ServerTimestamp val timestamp: Date? = null,
    val userName: String = "",
)
