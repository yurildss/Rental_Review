package com.example.rentalreview

import com.example.rentalreview.screen.StartViewModel
import com.example.rentalreview.service.AccountService
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class StartViewModelUnitTest {

    private val accountService = mock<AccountService>()

    private fun startWith(userId: String): StartViewModel {
        whenever(accountService.currentUserId).thenReturn(userId)
        return StartViewModel(accountService)
    }

    @Test
    fun `logged in user starts on the feed`() {
        assertEquals(Screens.FEED_SCREEN, startWith("user1").startDestination)
    }

    @Test
    fun `without a session starts on the welcome screen`() {
        assertEquals(Screens.OPEN_SCREEN, startWith("").startDestination)
    }

    @Test
    fun `logging in does not change the start destination`() {
        val viewModel = startWith("")
        whenever(accountService.currentUserId).thenReturn("user1")
        assertEquals(Screens.OPEN_SCREEN, viewModel.startDestination)
    }

    @Test
    fun `logging out does not change the start destination`() {
        val viewModel = startWith("user1")
        whenever(accountService.currentUserId).thenReturn("")
        assertEquals(Screens.FEED_SCREEN, viewModel.startDestination)
    }
}
