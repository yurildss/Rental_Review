package com.example.rentalreview

import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State
import com.example.rentalreview.network.GeoApiService
import com.example.rentalreview.screen.search.SearchViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelUnitTest {

    private val storageService = mock<StorageService>()
    private val accountService = mock<AccountService>()
    private val geoApiService = mock<GeoApiService>()

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `reviews can be searched in a state without cities`() = runTest {
        val aland = Country("Aland Islands", "AX", "ALA")
        val eckero = State(name = "Eckerö", iso2 = "08")
        whenever(accountService.currentUserId).thenReturn("user_1")
        whenever(geoApiService.getCountry()).thenReturn(listOf(aland))
        whenever(geoApiService.getState("AX")).thenReturn(listOf(eckero))
        whenever(geoApiService.getCities("AX", "08")).thenReturn(emptyList())
        whenever(storageService.getReviewsByCity("Eckerö")).thenReturn(emptyList())

        val viewModel = SearchViewModel(storageService, accountService, geoApiService)
        viewModel.onSelectCountryItem(aland)
        viewModel.awaitLaunched()
        viewModel.onSelectStateItem(eckero)
        viewModel.awaitLaunched()
        assertEquals(listOf(City(name = "Eckerö")), viewModel.uiState.value.cities)

        viewModel.onSelectCityItem(viewModel.uiState.value.cities.single())
        viewModel.onSearch()
        viewModel.awaitLaunched()

        verify(storageService).getReviewsByCity("Eckerö")
        assertTrue(viewModel.uiState.value.successSearching)
    }
}
