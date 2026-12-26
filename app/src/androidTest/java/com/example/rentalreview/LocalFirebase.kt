package com.example.rentalreview

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import java.util.concurrent.TimeUnit

/** The Firebase emulators started by `e2e/run.sh`, and shortcuts to prepare and read their data. */
object LocalFirebase {
    private const val HOST = "10.0.2.2"
    private const val AUTH_PORT = 9099
    private const val FIRESTORE_PORT = 8080
    const val PASSWORD = "password123yY"

    private val auth get() = FirebaseAuth.getInstance()
    private val firestore get() = FirebaseFirestore.getInstance()

    fun connect(context: Context) {
        auth.useEmulator(HOST, AUTH_PORT)
        firestore.useEmulator(HOST, FIRESTORE_PORT)
        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder(firestore.firestoreSettings)
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()
        FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(false)
    }

    /** Signed out, no accounts and no reviews. */
    fun reset() {
        auth.signOut()
        // Auth keeps the accounts under the project of e2e/run.sh, Firestore under the app's
        delete("http://$HOST:$AUTH_PORT/emulator/v1/projects/demo-rental-review/accounts")
        val project = FirebaseApp.getInstance().options.projectId
        delete("http://$HOST:$FIRESTORE_PORT/emulator/v1/projects/$project/databases/(default)/documents")
    }

    private fun delete(url: String) {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "DELETE"
        connection.setRequestProperty("Authorization", "Bearer owner")
        check(connection.responseCode == 200) { "DELETE $url: ${connection.responseCode}" }
        connection.disconnect()
    }

    fun signOut() = auth.signOut()

    fun signIn(email: String) {
        auth.signInWithEmailAndPassword(email, PASSWORD).await()
    }

    /** Creates an account and returns its id. The account stays signed in. */
    fun createUser(email: String, name: String): String {
        val user = auth.createUserWithEmailAndPassword(email, PASSWORD).await().user!!
        user.updateProfile(userProfileChangeRequest { displayName = name }).await()
        val id = user.uid
        firestore.collection("users").document(id)
            .set(mapOf("id" to id, "name" to name, "email" to email)).await()
        return id
    }

    /** Adds a review published [minutesAgo] in Campinas, Brazil, and returns its id. */
    fun addReview(
        title: String,
        userId: String,
        minutesAgo: Int = 0,
        likes: List<String> = emptyList(),
        comments: List<String> = emptyList()
    ): String {
        val document = firestore.collection("reviews").document()
        document.set(
            mapOf(
                "timestamp" to Timestamp(Date(System.currentTimeMillis() - minutesAgo * 60_000L)),
                "title" to title,
                "rating" to 4,
                "review" to "Seeded by the test",
                "type" to "House",
                "startDate" to "2024-01-10",
                "endDate" to "2024-06-10",
                "address" to mapOf(
                    "street" to "Rua A",
                    "number" to "10",
                    "city" to mapOf("id" to 1, "name" to "Campinas"),
                    "state" to mapOf("name" to "São Paulo", "iso2" to "SP", "countryCode" to "BR"),
                    "zip" to "",
                    "country" to mapOf("name" to "Brazil", "iso2" to "BR", "iso3" to "BRA"),
                    "countryCode" to "BR"
                ),
                "likesIds" to likes,
                "comments" to comments.map { mapOf("userId" to userId, "comment" to it) },
                "favoriteIdsUsers" to emptyList<String>(),
                "userId" to userId,
                "imageUri" to emptyList<String>()
            )
        ).await()
        return document.id
    }

    /** [userId] likes, saves and comments twice on a review that also has someone else's comment. */
    fun interact(reviewId: String, userId: String) {
        val comments = listOf(userId to "First", "carla" to "Keep me", userId to "Second")
        firestore.collection("reviews").document(reviewId).update(
            "likesIds", listOf(userId, "carla"),
            "favoriteIdsUsers", listOf("carla", userId),
            "comments", comments.map { (author, text) ->
                mapOf("userId" to author, "comment" to text, "timestamp" to Timestamp.now(), "userName" to "Name")
            }
        ).await()
    }

    fun profileExists(userId: String) =
        firestore.collection("users").document(userId).get().await().exists()

    fun review(id: String): DocumentSnapshot =
        firestore.collection("reviews").document(id).get().await()

    fun reviewTitled(title: String): DocumentSnapshot =
        firestore.collection("reviews").whereEqualTo("title", title).get().await().documents.single()

    private fun <T> Task<T>.await(): T = Tasks.await(this, 20, TimeUnit.SECONDS)
}
