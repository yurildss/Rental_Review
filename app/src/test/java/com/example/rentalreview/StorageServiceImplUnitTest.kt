package com.example.rentalreview

import com.example.rentalreview.model.Review
import com.example.rentalreview.service.ModerationService
import com.example.rentalreview.service.impl.StorageServiceImpl
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.WriteBatch
import java.util.Date
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever

class StorageServiceImplUnitTest {

    private val firestore = mock<FirebaseFirestore>()
    private val reviews = mock<CollectionReference>()
    private val query = mock<Query>()
    private val moderationService = mock<ModerationService>()
    private val service = StorageServiceImpl(firestore, moderationService)

    @Before
    fun setup() = runBlocking<Unit> {
        whenever(moderationService.loadBlocked()).thenReturn(emptyMap())
        val documents = listOf(document("old", 1), document("new", 3), document("middle", 2))
        val snapshot = mock<QuerySnapshot>()
        whenever(snapshot.documents).thenReturn(documents)

        whenever(firestore.collection("reviews")).thenReturn(reviews)
        whenever(reviews.orderBy(any<String>())).thenReturn(query)
        whenever(reviews.orderBy(any<String>(), any())).thenReturn(query)
        whenever(reviews.whereEqualTo(any<String>(), any())).thenReturn(query)
        whenever(reviews.whereArrayContains(any<String>(), any())).thenReturn(query)
        whenever(query.whereEqualTo(any<String>(), any())).thenReturn(query)
        whenever(query.startAfter(any<Date>())).thenReturn(query)
        whenever(query.limit(any())).thenReturn(query)
        whenever(query.get()).thenReturn(Tasks.forResult(snapshot))
    }

    private fun document(id: String, seconds: Long, author: String = "user_1"): DocumentSnapshot {
        val document = mock<DocumentSnapshot>()
        whenever(document.id).thenReturn(id)
        whenever(document.getString("userId")).thenReturn(author)
        whenever(document.getTimestamp("timestamp")).thenReturn(Timestamp(seconds, 0))
        return document
    }

    @Test
    fun `feed asks for the newest reviews`() = runTest {
        service.getReviews()
        verify(reviews).orderBy("timestamp", Query.Direction.DESCENDING)
    }

    @Test
    fun `next page continues from the last review in the same order`() = runTest {
        val last = Date(1000)
        service.getMoreReviews(Review(timestamp = last))
        verify(reviews).orderBy("timestamp", Query.Direction.DESCENDING)
        verify(query).startAfter(last)
    }

    @Test
    fun `blocked people do not shorten the page and their comments are hidden`() = runTest {
        whenever(moderationService.loadBlocked()).thenReturn(mapOf("bia" to "Bia"))
        val first = List(6) { document("blocked $it", 20L - it, "bia") }
        val second = List(2) { document("visible $it", 10L - it, "ana") }
        whenever(second[0].get("comments")).thenReturn(
            listOf(mapOf("userId" to "bia", "comment" to "Hidden"), mapOf("userId" to "ana", "comment" to "Shown"))
        )
        val pages = listOf(first, second).map { page ->
            Tasks.forResult(mock<QuerySnapshot>().also { whenever(it.documents).thenReturn(page) })
        }
        whenever(query.startAfter(any<DocumentSnapshot>())).thenReturn(query)
        whenever(query.get()).thenReturn(pages[0], pages[1])

        val reviews = service.getReviews()

        assertEquals(listOf("visible 0", "visible 1"), reviews.map { it?.id })
        assertEquals(listOf("Shown"), reviews[0]?.comments?.map { it.comment })
        verify(query).startAfter(first.last())
    }

    @Test
    fun `delete removes only the review and its public copy`() = runTest {
        val target = mock<DocumentReference>()
        val copy = mock<DocumentReference>()
        val copies = mock<CollectionReference>()
        val batch = mock<WriteBatch>()
        whenever(firestore.collection("publicReviews")).thenReturn(copies)
        whenever(reviews.document("review_1")).thenReturn(target)
        whenever(copies.document("review_1")).thenReturn(copy)
        whenever(firestore.runBatch(any())).thenAnswer {
            it.getArgument<WriteBatch.Function>(0).apply(batch)
            Tasks.forResult<Void>(null)
        }

        service.deleteReview("review_1")

        verify(batch).delete(target)
        verify(batch).delete(copy)
        verifyNoMoreInteractions(batch)
    }

    @Test
    fun `my reviews, favorites and search are sorted by newest`() = runTest {
        val expected = listOf("new", "middle", "old")
        assertEquals(expected, service.findMyReviews("user_1").map { it?.id })
        assertEquals(expected, service.getFavoriteReviews("user_1").map { it?.id })
        assertEquals(expected, service.getReviewsByCity("Campinas").map { it?.id })
    }
}
