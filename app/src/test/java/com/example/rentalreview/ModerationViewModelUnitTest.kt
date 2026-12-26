package com.example.rentalreview

import android.util.Log
import com.example.rentalreview.screen.moderation.ModerationTarget
import com.example.rentalreview.screen.moderation.ModerationUiState
import com.example.rentalreview.screen.moderation.ModerationViewModel
import com.example.rentalreview.service.ModerationService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ModerationViewModelUnitTest {

    private val service = mock<ModerationService>()
    private lateinit var viewModel: ModerationViewModel
    private val comment = ModerationTarget("review_1", "bia", "Bia", "Rude words")

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        viewModel = ModerationViewModel(service)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a report says who, what and why`() = runTest {
        viewModel.askReport(comment)
        viewModel.onReasonChange("Spam")
        viewModel.report()
        viewModel.awaitLaunched()

        verify(service).report("bia", "review_1", "Rude words", "Spam")
        assertEquals(ModerationUiState(), viewModel.uiState.value)
    }

    @Test
    fun `the dialog stays open when blocking fails`() = runTest {
        whenever(service.block("bia", "Bia")).thenThrow(IllegalStateException("offline"))
        viewModel.askBlock(comment)
        mockStatic(Log::class.java).use {
            viewModel.block()
            viewModel.awaitLaunched()
        }

        assertEquals(comment, viewModel.uiState.value.blocking)
        assertFalse(viewModel.uiState.value.isSending)
    }
}
