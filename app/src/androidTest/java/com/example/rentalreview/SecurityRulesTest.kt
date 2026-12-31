package com.example.rentalreview

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Date
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit

/**
 * What `e2e/firestore.rules` must refuse, sent without the app's screens, as an attacker would.
 * What it must accept is covered by [EndToEndTest].
 */
class SecurityRulesTest {

    private val reviews = FirebaseFirestore.getInstance().collection("reviews")
    private val publicReviews = FirebaseFirestore.getInstance().collection("publicReviews")
    private val users = FirebaseFirestore.getInstance().collection("users")
    private lateinit var ana: String
    private lateinit var bia: String
    private lateinit var biasReview: String

    @Before
    fun setUp() {
        LocalFirebase.reset()
        bia = LocalFirebase.createUser("bia@example.com", "Bia")
        biasReview = LocalFirebase.addReview("Bia's review", bia, likes = listOf(bia), comments = listOf("Bia's comment"))
        ana = LocalFirebase.createUser("ana@example.com", "Ana")
    }

    @Test
    fun nothingIsReadWithoutAnAccount() {
        LocalFirebase.signOut()
        denied("read a review") { reviews.document(biasReview).get() }
        denied("list reviews") { reviews.get() }
        denied("read a profile") { users.document(bia).get() }
        denied("like") { change("likesIds" to FieldValue.arrayUnion("someone")) }
    }

    @Test
    fun visitorsOnlyReadTheCopies() {
        val open = LocalFirebase.addReview("Open", bia, openToVisitors = true)
        LocalFirebase.signOut()
        allowed { publicReviews.document(open).get() }
        allowed { publicReviews.limit(6).get() }
        denied("read everything at once") { publicReviews.get() }
        denied("read the original") { reviews.document(open).get() }
        denied("change a copy") { publicReviews.document(open).update("title", "Hacked") }
        denied("delete a copy") { publicReviews.document(open).delete() }
    }

    @Test
    fun theCopyIsAlwaysEqualToTheReviewAndOnlyFromItsAuthor() {
        val open = LocalFirebase.addReview("Open", bia, openToVisitors = true)
        val closed = mapOf("title" to "Bia's review")
        denied("open someone else's review") { publicReviews.document(biasReview).set(closed) }
        denied("change someone else's copy") { publicReviews.document(open).update("title", "Hacked") }
        denied("delete someone else's copy") { publicReviews.document(open).delete() }
        denied("copy of nothing") { publicReviews.document("nothing").set(closed) }

        LocalFirebase.signIn("bia@example.com")
        denied("another text in the copy") { publicReviews.document(open).update("title", "Other") }
        denied("show who wrote it") { publicReviews.document(open).update("userId", bia) }
        denied("something that is not in the review") { publicReviews.document(open).update("extra", "x") }
        denied("leave an old copy behind") { reviews.document(open).update("title", "Edited") }
        denied("delete only the review") { reviews.document(open).delete() }
        allowed { publicReviews.document(biasReview).set(closed) }
        allowed { publicReviews.document(open).delete() }
        allowed { reviews.document(open).delete() }
    }

    @Test
    fun profilesArePrivate() {
        allowed { users.document(ana).get() }
        denied("read someone's email") { users.document(bia).get() }
        denied("list everyone's emails") { users.get() }
        denied("change someone's profile") { users.document(bia).update("name", "Hacked") }
        denied("delete someone's profile") { users.document(bia).delete() }
    }

    @Test
    fun onlyTheAuthorChangesOrDeletesAReview() {
        denied("change the text") { change("review" to "Hacked") }
        denied("change the rating along with a like") {
            reviews.document(biasReview).update("likesIds", FieldValue.arrayUnion(ana), "rating", 1)
        }
        denied("steal the review") { change("userId" to ana) }
        denied("delete") { reviews.document(biasReview).delete() }

        LocalFirebase.signIn("bia@example.com")
        allowed { change("review" to "Edited") }
        denied("give it to someone else") { change("userId" to ana) }
        denied("jump to the top of the feed") { change("timestamp" to Date()) }
        denied("invalid rating") { change("rating" to 1000) }
        allowed { reviews.document(biasReview).delete() }
    }

    @Test
    fun peopleOnlyActInTheirOwnName() {
        for (field in listOf("likesIds", "favoriteIdsUsers")) {
            allowed { change(field to FieldValue.arrayUnion(ana)) }
            allowed { change(field to FieldValue.arrayRemove(ana)) }
            denied("add someone else to $field") { change(field to FieldValue.arrayUnion("carla")) }
        }
        denied("remove Bia's like") { change("likesIds" to FieldValue.arrayRemove(bia)) }
        denied("replace every like") { change("likesIds" to listOf(ana)) }

        allowed { change("comments" to FieldValue.arrayUnion(comment(ana))) }
        denied("comment as Bia") { change("comments" to FieldValue.arrayUnion(comment(bia))) }
        denied("delete every comment") { change("comments" to emptyList<Any>()) }
        denied("comment without a text") { change("comments" to FieldValue.arrayUnion(mapOf("userId" to ana))) }
        allowed { change("comments" to FieldValue.arrayRemove(comment(ana))) }
        denied("delete Bia's comment") {
            change("comments" to FieldValue.arrayRemove(mapOf("userId" to bia, "comment" to "Bia's comment")))
        }
    }

    @Test
    fun reportsAreSentInOnesOwnNameAndArePrivate() {
        val reports = FirebaseFirestore.getInstance().collection("reports")
        val report = mapOf(
            "reporterId" to ana, "reportedUserId" to bia, "reviewId" to biasReview, "comment" to "",
            "reason" to "Spam", "timestamp" to FieldValue.serverTimestamp()
        )
        allowed { reports.document("mine").set(report) }
        denied("report as Bia") { reports.add(report + ("reporterId" to bia)) }
        denied("no reason") { reports.add(report + ("reason" to "")) }
        denied("fake date") { reports.add(report + ("timestamp" to Date())) }
        denied("extra data") { reports.add(report + ("extra" to "x")) }
        denied("change a report") { reports.document("mine").update("reason", "Other") }

        LocalFirebase.signIn("bia@example.com")
        denied("see who reported me") { reports.document("mine").get() }
        denied("list reports") { reports.get() }
        denied("delete a report about me") { reports.document("mine").delete() }
    }

    @Test
    fun reviewsArePublishedInTheAuthorsNameAndWithoutLikes() {
        allowed { reviews.add(review()) }
        denied("publish as Bia") { reviews.add(review() + ("userId" to bia)) }
        denied("start with likes") { reviews.add(review() + ("likesIds" to listOf("a", "b"))) }
        denied("invalid rating") { reviews.add(review() + ("rating" to 6)) }
        denied("no title") { reviews.add(review() + ("title" to "")) }
    }

    private fun review() = mapOf(
        "title" to "Ana's review", "review" to "", "rating" to 3, "userId" to ana,
        "likesIds" to emptyList<String>(), "favoriteIdsUsers" to emptyList<String>(), "comments" to emptyList<Any>()
    )

    private fun comment(author: String) = mapOf("userId" to author, "comment" to "Hello", "userName" to "Name")

    private fun change(field: Pair<String, Any>) = reviews.document(biasReview).update(field.first, field.second)

    private fun allowed(action: () -> Task<*>) {
        Tasks.await(action(), 20, TimeUnit.SECONDS)
    }

    private fun denied(what: String, action: () -> Task<*>) {
        val error = try {
            Tasks.await(action(), 20, TimeUnit.SECONDS)
            null
        } catch (e: ExecutionException) {
            (e.cause as? FirebaseFirestoreException)?.code ?: throw e
        }
        assertEquals("Must not be able to: $what", PERMISSION_DENIED, error)
    }
}
