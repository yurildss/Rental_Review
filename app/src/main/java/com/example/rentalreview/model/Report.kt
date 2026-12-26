package com.example.rentalreview.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Someone's review or comment reported to the people who run the app, who read it in the Firebase
 * console. The app only writes it.
 *
 * @property comment text of the reported comment; empty when the report is about the review itself
 */
data class Report(
    val reporterId: String = "",
    val reportedUserId: String = "",
    val reviewId: String = "",
    val comment: String = "",
    val reason: String = "",
    @ServerTimestamp val timestamp: Date? = null
)
