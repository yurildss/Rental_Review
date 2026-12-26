package com.example.rentalreview

import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State
import com.example.rentalreview.network.GeoApiService
import kotlinx.coroutines.test.resetMain

import com.example.rentalreview.screen.review.ReviewScreenViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import com.example.rentalreview.service.UploadImageService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import java.time.ZoneId

class ReviewScreenViewModelUnitTest {
    private lateinit var viewModel: ReviewScreenViewModel
    private lateinit var reviewRepository: StorageService
    private lateinit var accountService: AccountService
    private lateinit var uploadImageService: UploadImageService
    private lateinit var geoApiService: GeoApiService
    private lateinit var testDispatcher: TestDispatcher
    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setup(){

        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        reviewRepository = mock<StorageService>()
        accountService = mock<AccountService>()
        uploadImageService = mock<UploadImageService>()
        geoApiService = mock<GeoApiService>()

        runBlocking {
            whenever(reviewRepository.saveReview(any())).thenReturn(Unit)
            whenever(accountService.currentUserId).thenReturn("user_1")
            whenever(geoApiService.getCountry()).thenReturn(emptyList())
            whenever(geoApiService.getState(any())).thenReturn(emptyList())
            whenever(geoApiService.getCities(any(), any())).thenReturn(emptyList())
        }

        viewModel = ReviewScreenViewModel(reviewRepository, accountService, uploadImageService, geoApiService)


    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @After
    fun tearDown(){
        // Work still running after resetMain() would fail the next test
        runTest { viewModel.awaitLaunched() }
        Dispatchers.resetMain()
    }

    @Test
    fun `on rating change`(){
        viewModel.onRatingChanged(5)
        assert(viewModel.uiState.value.rating == 5)

    }

    @Test
    fun `on country changed`(){
        viewModel.onCountryChanged(Country("Unit Test", "Unit Test", "Unit Test"))
        assert(viewModel.uiState.value.selectedCountryItem == Country("Unit Test", "Unit Test", "Unit Test"))

    }

    @Test
    fun `on Zip Changed`(){
        viewModel.onZipChanged("Unit Test")
        assert(viewModel.uiState.value.zip == "Unit Test")
    }

    @Test
    fun `on State Changed`(){
        viewModel.onStateSelected(State("Unit Test", "Unit Test", "Unit Test"))
        assert(viewModel.uiState.value.selectedStateItem == State("Unit Test", "Unit Test", "Unit Test"))
    }

    @Test
    fun `on City Changed`(){
        viewModel.onCitySelected(City(0, "Unit Test"))
    }

    @Test
    fun `on Number Changed`(){
        viewModel.onNumberChanged("Unit Test")
        assert(viewModel.uiState.value.number == "Unit Test")
    }

    @Test
    fun `on Street Changed`(){
        viewModel.onStreetChanged("Unit Test")
        assert(viewModel.uiState.value.street == "Unit Test")
    }

    @Test
    fun `on Title Changed`(){
        viewModel.onTitleChanged("Unit Test")
        assert(viewModel.uiState.value.title == "Unit Test")
    }

    @Test
    fun `on Type Changed`(){
        viewModel.typeRental("Unit Test")
        assert(viewModel.uiState.value.type == "Unit Test")
    }

    @Test
    fun `on Review Changed`(){
        viewModel.updateReview("Unit Test")
        assert(viewModel.uiState.value.review == "Unit Test")
    }

    @Test
    fun `on Expanded Options Changed`(){
        viewModel.updateExpandedOptions(true)
        assert(viewModel.uiState.value.expandedOptions)
    }


    @Test
    fun `on Date Range Selected`() {

        val startMillis = LocalDate.of(2025, 7, 26)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()


        val endMillis = LocalDate.of(2025, 7, 27)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        viewModel.onDateRangeSelected(startMillis, endMillis)

        assert(LocalDate.of(2025, 7, 26)==viewModel.startDate.value)
        assert(LocalDate.of(2025, 7, 27)==viewModel.endDate.value)
    }

    @Test
    fun `a state without cities is offered as the city`() = runTest {
        val aland = Country("Aland Islands", "AX", "ALA")
        val eckero = State(name = "Eckerö", iso2 = "08")
        viewModel.awaitLaunched() // stubbing while another thread uses the mock is not safe
        whenever(geoApiService.getState("AX")).thenReturn(listOf(eckero))

        viewModel.onCountryChanged(aland)
        viewModel.awaitLaunched()
        assert(viewModel.uiState.value.listOfStates == listOf(eckero))

        viewModel.onStateSelected(eckero)
        viewModel.awaitLaunched()
        assert(viewModel.uiState.value.listOfCities == listOf(City(name = "Eckerö")))
    }

    @Test
    fun `a country without states is offered as state and city`() = runTest {
        viewModel.onCountryChanged(Country("Gibraltar", "GI", "GIB"))
        viewModel.awaitLaunched()
        val state = viewModel.uiState.value.listOfStates.single()
        assert(state.name == "Gibraltar")

        viewModel.onStateSelected(state)
        viewModel.awaitLaunched()
        assert(viewModel.uiState.value.listOfCities == listOf(City(name = "Gibraltar")))
        verify(geoApiService, never()).getCities(any(), any())
    }
}
