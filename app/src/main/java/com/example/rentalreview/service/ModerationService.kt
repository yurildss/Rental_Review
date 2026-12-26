package com.example.rentalreview.service

import kotlinx.coroutines.flow.StateFlow

interface ModerationService {

    /** People blocked by the user, from id to a name to recognize them. As last loaded or changed. */
    val blocked: StateFlow<Map<String, String>>

    /** Updates and returns [blocked]. */
    suspend fun loadBlocked(): Map<String, String>
    suspend fun block(userId: String, name: String)
    suspend fun unblock(userId: String)
    /** [comment] is the text of the reported comment, empty when reporting the review itself. */
    suspend fun report(reportedUserId: String, reviewId: String, comment: String, reason: String)
}
