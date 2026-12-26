package com.example.rentalreview

import androidx.lifecycle.SavedStateHandle
import com.example.rentalreview.model.Review
import com.example.rentalreview.screen.review.OpenReviewScreenViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class OpenReviewScreenViewModelUnitTest {

    private val storageService = mock<StorageService>()
    private val accountService = mock<AccountService>()

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        whenever(accountService.currentUserId).thenReturn("user_1")
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun open(review: Review?): OpenReviewScreenViewModel {
        whenever(storageService.getReviewById("review_1")).thenReturn(review)
        return OpenReviewScreenViewModel(
            storageService, accountService, SavedStateHandle(mapOf("idReview" to "review_1"))
        ).also { it.awaitLaunched() }
    }

    @Test
    fun `an existing review is shown`() = runTest {
        val state = open(Review(id = "review_1", title = "Sunny apartment")).uiState.value

        assertEquals("Sunny apartment", state.title)
        assertFalse(state.notFound)
    }

    @Test
    fun `a deleted review is reported as not found`() = runTest {
        assertTrue(open(null).uiState.value.notFound)
    }
}
