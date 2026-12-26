package com.example.rentalreview

import android.util.Log
import com.example.rentalreview.screen.settings.SettingsViewModel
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
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelUnitTest {

    private val accountService = mock<AccountService>()
    private val storageService = mock<StorageService>()
    private lateinit var viewModel: SettingsViewModel
    private var deleted = 0

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        whenever(accountService.currentUserId).thenReturn("user_1")
        viewModel = SettingsViewModel(accountService, storageService, mock(), mock())
        viewModel.openDeleteDialog()
        viewModel.onPasswordChange("secret")
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the password is checked first and the login is deleted last`() = runTest {
        viewModel.deleteAccount { deleted++ }
        viewModel.awaitLaunched()

        inOrder(accountService, storageService) {
            verify(accountService).confirmPassword("secret")
            verify(storageService).deleteUserData("user_1")
            verify(accountService).deleteAccount()
        }
        assertEquals(1, deleted)
        assertFalse(viewModel.uiState.value.confirmingDelete)
        assertEquals("", viewModel.uiState.value.password)
    }

    @Test
    fun `nothing is deleted with the wrong password`() = runTest {
        whenever(accountService.confirmPassword("secret")).thenThrow(IllegalStateException("wrong"))
        mockStatic(Log::class.java).use {
            viewModel.deleteAccount { deleted++ }
            viewModel.awaitLaunched()
        }

        verify(storageService, never()).deleteUserData(any())
        verify(accountService, never()).deleteAccount()
        assertEquals(0, deleted)
        assertTrue("Can try again", viewModel.uiState.value.confirmingDelete)
        assertFalse(viewModel.uiState.value.isDeleting)
    }

    @Test
    fun `the login is kept when the data could not be deleted`() = runTest {
        whenever(storageService.deleteUserData("user_1")).thenThrow(IllegalStateException("offline"))
        mockStatic(Log::class.java).use {
            viewModel.deleteAccount { deleted++ }
            viewModel.awaitLaunched()
        }

        verify(accountService, never()).deleteAccount()
        assertEquals(0, deleted)
    }
}
