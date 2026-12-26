package com.example.rentalreview

import android.util.Log
import com.example.rentalreview.common.SnackbarManager
import com.example.rentalreview.common.SnackbarMessage
import com.example.rentalreview.model.Review
import com.example.rentalreview.screen.myReviews.MyReviewsViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.kotlin.wheneverBlocking

@OptIn(ExperimentalCoroutinesApi::class)
class MyReviewsViewModelUnitTest {

    private val storageService = mock<StorageService>()
    private val accountService = mock<AccountService>()
    private lateinit var viewModel: MyReviewsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        SnackbarManager.clearSnackbarMessage()
        whenever(accountService.currentUserId).thenReturn("user_1")
        viewModel = MyReviewsViewModel(storageService, accountService)
    }

    @After
    fun tearDown() {
        SnackbarManager.clearSnackbarMessage()
        Dispatchers.resetMain()
    }

    private suspend fun load(vararg ids: String) {
        whenever(storageService.findMyReviews("user_1")).thenReturn(ids.map { Review(id = it, title = it) })
        viewModel.getMyReviews()
        viewModel.awaitLaunched()
    }

    private fun shownIds() = viewModel.uiState.value.reviews.map { it?.id }

    private fun message() = (SnackbarManager.snackbarMessages.value as? SnackbarMessage.StringSnackbar)?.message

    @Test
    fun `deleting removes only that review`() = runTest {
        load("a", "b", "c")

        viewModel.deleteReview("b")
        viewModel.awaitLaunched()

        verify(storageService).deleteReview("b")
        assertEquals(listOf("a", "c"), shownIds())
        assertTrue(viewModel.uiState.value.deletingIds.isEmpty())
        assertEquals("Review deleted", message())
    }

    @Test
    fun `a failed delete keeps the review and allows another try`() = runTest {
        load("a", "b")
        wheneverBlocking { storageService.deleteReview("a") }
            .thenThrow(RuntimeException("PERMISSION_DENIED"))
            .thenReturn(Unit)

        // android.util.Log is only a stub in local unit tests
        mockStatic(Log::class.java).use {
            viewModel.deleteReview("a")
            viewModel.awaitLaunched()
        }

        assertEquals(listOf("a", "b"), shownIds())
        assertTrue(viewModel.uiState.value.deletingIds.isEmpty())
        assertEquals("Failed to delete review. Please try again.", message())

        viewModel.deleteReview("a")
        viewModel.awaitLaunched()

        assertEquals(listOf("b"), shownIds())
    }

    @Test
    fun `a double tap calls the service once and the review stays until it finishes`() = runTest {
        load("a", "b")
        val response = CompletableDeferred<Unit>()
        wheneverBlocking { storageService.deleteReview("a") }.thenAnswer { runBlocking { response.await() } }

        viewModel.deleteReview("a")
        viewModel.deleteReview("a")

        assertEquals(setOf("a"), viewModel.uiState.value.deletingIds)
        assertEquals(listOf("a", "b"), shownIds())

        response.complete(Unit)
        viewModel.awaitLaunched()

        verify(storageService, times(1)).deleteReview("a")
        assertEquals(listOf("b"), shownIds())
    }

    @Test
    fun `the list is empty after deleting the last review`() = runTest {
        load("a")

        viewModel.deleteReview("a")
        viewModel.awaitLaunched()

        assertTrue(viewModel.uiState.value.reviews.isEmpty())
        // The screen shows the empty state, not the loading one
        assertEquals(false, viewModel.uiState.value.isLoading)
    }

    @Test
    fun `a review that is not in my list is not deleted`() = runTest {
        load("a")

        viewModel.deleteReview("someone_else")
        viewModel.awaitLaunched()

        verify(storageService, never()).deleteReview(any())
    }
}
