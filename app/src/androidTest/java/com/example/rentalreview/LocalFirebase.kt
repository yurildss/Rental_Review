package com.example.rentalreview

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.TimeUnit

/** The Firebase emulators started by `e2e/run.sh`, and shortcuts to prepare and read their data. */
object LocalFirebase {
    private const val HOST = "10.0.2.2"
    private const val AUTH_PORT = 9099
    private const val FIRESTORE_PORT = 8080
    val PRIVATE_FIELDS = setOf("userId", "likesIds", "favoriteIdsUsers", "comments")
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
        write("users/$id", mapOf("id" to id, "name" to name, "email" to email))
        return id
    }

    /** Adds a review published [minutesAgo] in Campinas, Brazil, and returns its id. [fields] replace the usual ones. */
    fun addReview(
        title: String,
        userId: String,
        minutesAgo: Int = 0,
        likes: List<String> = emptyList(),
        comments: List<String> = emptyList(),
        fields: Map<String, Any?> = emptyMap(),
        openToVisitors: Boolean = false
    ): String {
        val id = UUID.randomUUID().toString()
        val review = mapOf(
                "timestamp" to Instant.now().minusSeconds(minutesAgo * 60L),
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
            ) + fields
        write("reviews/$id", review)
        if (openToVisitors) write("publicReviews/$id", review - PRIVATE_FIELDS)
        return id
    }

    /** [userId] likes, saves and comments twice on a review that also has someone else's comment. */
    fun interact(reviewId: String, userId: String) {
        val comments = listOf(userId to "First", "carla" to "Keep me", userId to "Second")
        write(
            "reviews/$reviewId",
            mapOf(
                "likesIds" to listOf(userId, "carla"),
                "favoriteIdsUsers" to listOf("carla", userId),
                "comments" to comments.map { (author, text) ->
                    mapOf("userId" to author, "comment" to text, "timestamp" to Instant.now(), "userName" to "Name")
                }
            )
        )
    }

    fun profileExists(userId: String) = read("users/$userId") != null

    /** Null when it does not exist. Dates come as [Instant]. */
    fun review(id: String): Map<String, Any?>? = read("reviews/$id")

    /** What visitors of the website can read. Null when they cannot. */
    fun publicCopy(id: String): Map<String, Any?>? = read("publicReviews/$id")

    fun publicCopies() = all("publicReviews")

    fun reviewTitled(title: String): Map<String, Any?> = all("reviews").single { it["title"] == title }

    fun addReport(id: String, reporterId: String) = write("reports/$id", mapOf("reporterId" to reporterId))

    fun reports() = all("reports")

    @Suppress("UNCHECKED_CAST")
    fun blockedBy(userId: String) = read("users/$userId")?.get("blocked") as Map<String, Any?>? ?: emptyMap()

    private fun all(collection: String): List<Map<String, Any?>> {
        val documents = request("GET", "$documents/$collection?pageSize=300")?.optJSONArray("documents") ?: JSONArray()
        return (0 until documents.length()).map { fields(documents.getJSONObject(it)) }
    }

    // The app is subject to firestore.rules, but preparing and checking the data is not: "Bearer
    // owner" is the administrator of the emulator.

    private val documents: String
        get() = "http://$HOST:$FIRESTORE_PORT/v1/projects/${FirebaseApp.getInstance().options.projectId}" +
                "/databases/(default)/documents"

    /** Creates the document or changes only the given fields. */
    private fun write(path: String, fields: Map<String, Any?>) {
        val mask = fields.keys.joinToString("&") { "updateMask.fieldPaths=$it" }
        request("PATCH", "$documents/$path?$mask", JSONObject().put("fields", encodeFields(fields)))
    }

    private fun read(path: String): Map<String, Any?>? = request("GET", "$documents/$path")?.let(::fields)

    /** Null when not found. */
    private fun request(method: String, url: String, body: JSONObject? = null): JSONObject? {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.setRequestProperty("Authorization", "Bearer owner")
        body?.let {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { out -> out.write(it.toString().toByteArray()) }
        }
        try {
            if (connection.responseCode == 404) return null
            check(connection.responseCode == 200) {
                "$method $url: ${connection.responseCode} ${connection.errorStream?.reader()?.readText()}"
            }
            return JSONObject(connection.inputStream.reader().readText())
        } finally {
            connection.disconnect()
        }
    }

    private fun encodeFields(map: Map<*, *>) =
        JSONObject().apply { map.forEach { (key, value) -> put(key as String, encode(value)) } }

    private fun encode(value: Any?): JSONObject = when (value) {
        is String -> JSONObject().put("stringValue", value)
        is Int -> JSONObject().put("integerValue", value.toString())
        is Instant -> JSONObject().put("timestampValue", value.truncatedTo(ChronoUnit.MICROS).toString())
        is Map<*, *> -> JSONObject().put("mapValue", JSONObject().put("fields", encodeFields(value)))
        is List<*> -> JSONObject().put("arrayValue", JSONObject().put("values", JSONArray(value.map(::encode))))
        else -> error("Not supported: $value")
    }

    private fun fields(owner: JSONObject): Map<String, Any?> {
        val fields = owner.optJSONObject("fields") ?: return emptyMap()
        return fields.keys().asSequence().associateWith { decode(fields.getJSONObject(it)) }
    }

    private fun decode(value: JSONObject): Any? = when (val type = value.keys().next()) {
        "integerValue" -> value.getString(type).toLong()
        "timestampValue" -> Instant.parse(value.getString(type))
        "nullValue" -> null
        "mapValue" -> fields(value.getJSONObject(type))
        "arrayValue" -> {
            val values = value.getJSONObject(type).optJSONArray("values") ?: JSONArray()
            (0 until values.length()).map { decode(values.getJSONObject(it)) }
        }
        else -> value.get(type)
    }

    private fun <T> Task<T>.await(): T = Tasks.await(this, 20, TimeUnit.SECONDS)
}
