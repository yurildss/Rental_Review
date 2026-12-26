package com.example.rentalreview.service.impl

import com.example.rentalreview.model.Report
import com.example.rentalreview.service.ModerationService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/** Blocked people are a map in the user's own profile, which nobody else reads and goes with the account. */
@Singleton
class ModerationServiceImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ModerationService {

    private val _blocked = MutableStateFlow(emptyMap<String, String>())
    override val blocked = _blocked.asStateFlow()

    private val userId get() = checkNotNull(auth.currentUser) { "Nobody is logged in" }.uid
    private val profile get() = firestore.collection("users").document(userId)

    override suspend fun loadBlocked(): Map<String, String> {
        val saved = if (auth.currentUser == null) null else profile.get().await().get(BLOCKED) as? Map<*, *>
        return saved.orEmpty().entries
            .associate { (id, name) -> id.toString() to name.toString() }
            .also { _blocked.value = it }
    }

    override suspend fun block(userId: String, name: String) {
        // The id is for profiles that do not exist yet, required by the security rules
        val change = mapOf("id" to this.userId, BLOCKED to mapOf(userId to name))
        profile.set(change, SetOptions.merge()).await()
        _blocked.update { it + (userId to name) }
    }

    override suspend fun unblock(userId: String) {
        profile.update(FieldPath.of(BLOCKED, userId), FieldValue.delete()).await()
        _blocked.update { it - userId }
    }

    override suspend fun report(reportedUserId: String, reviewId: String, comment: String, reason: String) {
        firestore.collection(REPORTS).add(Report(userId, reportedUserId, reviewId, comment, reason)).await()
    }

    companion object {
        const val REPORTS = "reports"
        private const val BLOCKED = "blocked"
    }
}
