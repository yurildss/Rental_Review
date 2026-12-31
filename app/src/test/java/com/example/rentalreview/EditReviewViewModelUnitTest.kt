package com.example.rentalreview

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.example.rentalreview.model.Address
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.Review
import com.example.rentalreview.model.State
import com.example.rentalreview.screen.myReviews.EditReviewViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import com.example.rentalreview.service.UploadImageService
import com.example.rentalreview.network.GeoApiService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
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
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.kotlin.wheneverBlocking
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

class EditReviewViewModelUnitTest {

    private lateinit var viewModel: EditReviewViewModel
    private lateinit var storageService: StorageService
    private lateinit var accountService: AccountService
    private lateinit var uploadImageService: UploadImageService
    private lateinit var geoApiService: GeoApiService
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var testDispatcher: TestDispatcher

    private val brazil = Country(name = "Brasil", iso2 = "BR", iso3 = "BRA")
    private val portugal = Country(name = "Portugal", iso2 = "PT", iso3 = "PRT")
    private val saoPaulo = State(name = "São Paulo", iso2 = "SP")
    private val rio = State(name = "Rio de Janeiro", iso2 = "RJ")
    private val lisbon = State(name = "Lisbon", iso2 = "11")

    private val mockReview = Review(
        id = "review_1",
        title = "Beautiful Apartment",
        rating = 5,
        review = "Amazing location and cleanliness",
        type = "Apartment",
        startDate = "2025-01-10",
        endDate = "2025-01-15",
        address = Address(
            street = "Av. Paulista",
            number = "1000",
            city = City(1, "São Paulo"),
            state = State(countryCode = "BR", name = "São Paulo", iso2 = "SP"),
            zip = "01310-100",
            country = Country(name = "Brasil", iso2 = "BR", iso3 = "BRA"),
            countryCode = "BR"
        ),
        likesIds = mutableListOf(),
        comments = mutableListOf(),
        favoriteIdsUsers = mutableListOf(),
        userId = "user_1",
        imageUri = mutableListOf("https://example.com/image1.jpg", "https://example.com/image2.jpg"),
        timestamp = Date(1234567890L)
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setup() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        storageService = mock<StorageService>()
        accountService = mock<AccountService>()
        uploadImageService = mock<UploadImageService>()
        geoApiService = mock<GeoApiService>()
        savedStateHandle = SavedStateHandle()
        savedStateHandle["reviewId"] = "review_1"

        runBlocking {
            whenever(storageService.getReviewById("review_1")).thenReturn(mockReview)
            whenever(storageService.isOpenToVisitors("review_1")).thenReturn(false)
            whenever(accountService.currentUserId).thenReturn("user_1")
            whenever(geoApiService.getCountry()).thenReturn(listOf(brazil, portugal))
            whenever(geoApiService.getState(any())).thenReturn(emptyList())
            whenever(geoApiService.getCities(any(), any())).thenReturn(emptyList())
            whenever(geoApiService.getState("BR")).thenReturn(listOf(saoPaulo, rio))
            whenever(geoApiService.getState("PT")).thenReturn(listOf(lisbon))
            whenever(geoApiService.getCities("BR", "SP")).thenReturn(listOf(City(1, "São Paulo"), City(2, "Campinas")))
            whenever(geoApiService.getCities("BR", "RJ")).thenReturn(listOf(City(3, "Niterói")))
            whenever(geoApiService.getCities("PT", "11")).thenReturn(listOf(City(4, "Sintra")))
        }

        viewModel = EditReviewViewModel(
            storageService = storageService,
            accountService = accountService,
            uploadImageService = uploadImageService,
            geoApiService = geoApiService,
            savedStateHandle = savedStateHandle
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @After
    fun tearDown() {
        // Work still running after resetMain() would fail the next test
        runTest { viewModel.awaitLaunched() }
        Dispatchers.resetMain()
    }

    private fun millisOf(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun `onImageSelect updates imageGallery in state`() {
        val images = listOf(
            mock<Uri>(),
            mock<Uri>()
        )

        viewModel.onImageSelect(images)

        assertEquals(viewModel.uiState.value.imageGallery, images)
        assertEquals(viewModel.uiState.value.imageGallery.size, 2)
    }

    @Test
    fun `removeImage removes image at specified index`() {
        val images = listOf(
            mock<Uri>(),
            mock<Uri>(),
            mock<Uri>()
        )
        viewModel.onImageSelect(images)

        viewModel.removeImage(1)

        assertEquals(viewModel.uiState.value.imageGallery.size, 2)
        assertEquals(viewModel.uiState.value.imageGallery[0], images[0])
        assertEquals(viewModel.uiState.value.imageGallery[1], images[2])
    }

    @Test
    fun `removeImage does nothing when index is out of bounds`() {
        val images = listOf(mock<Uri>())
        viewModel.onImageSelect(images)

        viewModel.removeImage(5)

        assertEquals(viewModel.uiState.value.imageGallery.size, 1)
    }

    @Test
    fun `onTitleChanged updates title in state`() {
        viewModel.onTitleChanged("New Title")

        assertEquals(viewModel.uiState.value.title, "New Title")
    }

    @Test
    fun `onStreetChanged updates street in state`() {
        viewModel.onStreetChanged("Nueva Calle")

        assertEquals(viewModel.uiState.value.street, "Nueva Calle")
    }

    @Test
    fun `onNumberChanged updates number in state`() {
        viewModel.onNumberChanged("42")

        assertEquals(viewModel.uiState.value.number, "42")
    }

    @Test
    fun `onRatingChanged updates rating in state`() {
        viewModel.onRatingChanged(4)

        assertEquals(viewModel.uiState.value.rating, 4)
    }

    @Test
    fun `updateReview updates review text in state`() {
        val reviewText = "This is a detailed review of my stay."
        viewModel.updateReview(reviewText)

        assertEquals(viewModel.uiState.value.review, reviewText)
    }

    @Test
    fun `typeRental updates property type in state`() {
        viewModel.typeRental("House")

        assertEquals(viewModel.uiState.value.type, "House")
    }

    @Test
    fun `onCountryChanged updates country in state`() {
        val newCountry = Country("US", "United States", "USA")
        viewModel.onCountryChanged(newCountry)

        assertEquals(viewModel.uiState.value.selectedCountryItem, newCountry)
    }

    @Test
    fun `onStateChanged updates state in UI state`() {
        val newState = State("CA", "California", "USA")
        viewModel.onStateSelected(newState)

        assertEquals(viewModel.uiState.value.selectedStateItem, newState)
    }

    @Test
    fun `onCityChanged updates city in state`() {
        val newCity = City(100, "Los Angeles")
        viewModel.onCitySelected(newCity)

        assertEquals(viewModel.uiState.value.selectedCityItem, newCity)
    }

    @Test
    fun `onZipChanged updates zip in state`() {
        viewModel.onZipChanged("90210")

        assertEquals(viewModel.uiState.value.zip, "90210")
    }

    @Test
    fun `onCountryExpandedOptions toggles country options visibility`() {
        val initialState = viewModel.uiState.value.expandedCountryOptions
        viewModel.onCountryExpandedOptions()

        assertEquals(!initialState, viewModel.uiState.value.expandedCountryOptions)
    }

    @Test
    fun `onStateExpandedOptions toggles state options visibility`() {
        val initialState = viewModel.uiState.value.expandedStateOptions
        viewModel.onStateExpandedOptions()

        assertEquals(!initialState, viewModel.uiState.value.expandedStateOptions)
    }

    @Test
    fun `onCityExpandedOptions toggles city options visibility`() {
        val initialState = viewModel.uiState.value.expandedCityOptions
        viewModel.onCityExpandedOptions()

        assertEquals(!initialState, viewModel.uiState.value.expandedCityOptions)
    }

    @Test
    fun `openDialog sets openDialog to true`() {
        viewModel.openDialog()

        assertTrue(viewModel.uiState.value.openDialog)
    }

    @Test
    fun `closeDialog sets openDialog to false`() {
        viewModel.openDialog()
        viewModel.closeDialog()

        assertFalse(viewModel.uiState.value.openDialog)
    }

    @Test
    fun `isFormValid returns false when title is empty`() {
        val state = viewModel.uiState.value.copy(title = "")
        val result = viewModel.isFormValid(
            startDate = LocalDate.of(2025, 1, 10),
            endDate = LocalDate.of(2025, 1, 15),
            state = state
        )

        assertFalse(result)
    }

    @Test
    fun `isFormValid returns false when type is empty`() {
        val state = viewModel.uiState.value.copy(
            title = "Valid Title",
            type = ""
        )
        val result = viewModel.isFormValid(
            startDate = LocalDate.of(2025, 1, 10),
            endDate = LocalDate.of(2025, 1, 15),
            state = state
        )

        assertFalse(result)
    }

    @Test
    fun `isFormValid returns false when startDate is default`() {
        val state = viewModel.uiState.value.copy(
            title = "Valid Title",
            type = "Apartment"
        )
        val result = viewModel.isFormValid(
            startDate = LocalDate.now(),
            endDate = LocalDate.of(2025, 1, 15),
            state = state
        )

        assertFalse(result)
    }

    @Test
    fun `isFormValid returns false when endDate is default`() {
        val state = viewModel.uiState.value.copy(
            title = "Valid Title",
            type = "Apartment"
        )
        val result = viewModel.isFormValid(
            startDate = LocalDate.of(2025, 1, 10),
            endDate = LocalDate.of(2025, 12, 31),
            state = state
        )

        assertFalse(result)
    }

    @Test
    fun `isFormValid returns false when country is not selected`() {
        val state = viewModel.uiState.value.copy(
            title = "Valid Title",
            type = "Apartment",
            selectedCountryItem = Country("", "", "")
        )
        val result = viewModel.isFormValid(
            startDate = LocalDate.of(2025, 1, 10),
            endDate = LocalDate.of(2025, 1, 15),
            state = state
        )

        assertFalse(result)
    }

    @Test
    fun `isFormValid returns false when state is not selected`() {
        val selectedCountry = Country(name = "Brasil", iso2 = "BR", iso3 = "BRA")
        val state = viewModel.uiState.value.copy(
            title = "Valid Title",
            type = "Apartment",
            selectedCountryItem = selectedCountry,
            selectedStateItem = State("", "", "")
        )
        val result = viewModel.isFormValid(
            startDate = LocalDate.of(2025, 1, 10),
            endDate = LocalDate.of(2025, 1, 15),
            state = state
        )

        assertFalse(result)
    }

    @Test
    fun `isFormValid returns false when city is not selected`() {
        val selectedCountry = Country(name = "Brasil", iso2 = "BR", iso3 = "BRA")
        val selectedState = State(countryCode = "BR", name = "São Paulo", iso2 = "SP")
        val state = viewModel.uiState.value.copy(
            title = "Valid Title",
            type = "Apartment",
            selectedCountryItem = selectedCountry,
            selectedStateItem = selectedState,
            selectedCityItem = City(0, "")
        )
        val result = viewModel.isFormValid(
            startDate = LocalDate.of(2025, 1, 10),
            endDate = LocalDate.of(2025, 1, 15),
            state = state
        )

        assertFalse(result)
    }

    @Test
    fun `isFormValid returns true when all fields are valid`() {
        val selectedCountry = Country(name = "Brasil", iso2 = "BR", iso3 = "BRA")
        val selectedState = State(countryCode = "BR", name = "São Paulo", iso2 = "SP")
        val selectedCity = City(1, "São Paulo")
        val state = viewModel.uiState.value.copy(
            title = "Valid Title",
            type = "Apartment",
            selectedCountryItem = selectedCountry,
            selectedStateItem = selectedState,
            selectedCityItem = selectedCity
        )
        val result = viewModel.isFormValid(
            startDate = LocalDate.of(2025, 1, 10),
            endDate = LocalDate.of(2025, 1, 15),
            state = state
        )

        assertTrue(result)
    }

    @Test
    fun `onDateRangeSelected updates both startDate and endDate`() = runTest {
        val startMillis = millisOf(LocalDate.of(2025, 1, 10))
        val endMillis = millisOf(LocalDate.of(2025, 1, 16))

        viewModel.onDateRangeSelected(startMillis, endMillis)

        assertEquals(viewModel.startDate.value, LocalDate.of(2025, 1, 10))
        assertEquals(viewModel.endDate.value, LocalDate.of(2025, 1, 16))
    }

    @Test
    fun `onDateRangeSelected handles null startDate`() = runTest {
        val endMillis = millisOf(LocalDate.of(2025, 1, 16))

        viewModel.onDateRangeSelected(null, endMillis)

        assertEquals(viewModel.startDate.value, null)
        assertEquals(viewModel.endDate.value, LocalDate.of(2025, 1, 16))
    }

    @Test
    fun `onDateRangeSelected handles null endDate`() = runTest {
        val startMillis = millisOf(LocalDate.of(2025, 1, 10))

        viewModel.onDateRangeSelected(startMillis, null)

        assertEquals(viewModel.startDate.value, LocalDate.of(2025, 1, 10))
        assertEquals(viewModel.endDate.value, null)
    }

    @Test
    fun `getReviewById loads review data into state`() = runTest {
        viewModel.getReviewById("review_1")
        viewModel.awaitLaunched()

        assertEquals(viewModel.uiState.value.title, "Beautiful Apartment")
        assertEquals(viewModel.uiState.value.type, "Apartment")
        assertEquals(viewModel.uiState.value.review, "Amazing location and cleanliness")
        assertEquals(viewModel.uiState.value.rating, 5)
    }

    @Test
    fun `a deleted review is reported as not found`() = runTest {
        viewModel.awaitLaunched()
        assertFalse(viewModel.notFound.value)
        whenever(storageService.getReviewById("review_1")).thenReturn(null)

        viewModel.getReviewById("review_1")
        viewModel.awaitLaunched()

        assertTrue(viewModel.notFound.value)
    }

    @Test
    fun `getReviewById loads image URIs from review`() = runTest {
        // android.net.Uri is only a stub in local unit tests
        val uris = mockReview.imageUri.associateWith { mock<Uri>() }
        mockStatic(Uri::class.java).use { uriStatic ->
            uris.forEach { (url, uri) ->
                uriStatic.`when`<Uri> { Uri.parse(url) }.thenReturn(uri)
            }

            viewModel.getReviewById("review_1")
            viewModel.awaitLaunched()
        }

        assertEquals(uris.values.toList(), viewModel.uiState.value.imageGallery)
    }

    @Test
    fun `toAddress creates correct Address from state`() {
        val country = Country(name = "Brasil", iso2 = "BR", iso3 = "BRA")
        val state = State(countryCode = "BR", name = "São Paulo", iso2 = "SP")
        val city = City(1, "São Paulo")

        viewModel.onCountryChanged(country)
        viewModel.onStateSelected(state)
        viewModel.onCitySelected(city)
        viewModel.onStreetChanged("Av. Paulista")
        viewModel.onNumberChanged("1000")
        viewModel.onZipChanged("01310-100")

        val address = with(viewModel) { uiState.value.toAddress() }

        assertEquals(address.street, "Av. Paulista")
        assertEquals(address.number, "1000")
        assertEquals(address.zip, "01310-100")
        assertEquals(address.country.iso2, "BR")
        assertEquals(address.state.iso2, "SP")
        assertEquals(address.city.id, 1)
        assertEquals(address.countryCode, "BR")
    }

    @Test
    fun `loading a review keeps its location and loads the options to change it`() = runTest {
        viewModel.awaitLaunched()

        val state = viewModel.uiState.value
        assertEquals(mockReview.address.country, state.selectedCountryItem)
        assertEquals(mockReview.address.state, state.selectedStateItem)
        assertEquals(mockReview.address.city, state.selectedCityItem)
        assertEquals(listOf(brazil, portugal), state.listOfCountries)
        assertEquals(listOf(saoPaulo, rio), state.listOfStates)
        assertEquals(listOf("São Paulo", "Campinas"), state.listOfCities.map { it.name })
    }

    @Test
    fun `changing the country clears state and city and blocks saving`() = runTest {
        viewModel.awaitLaunched()
        viewModel.onCountryChanged(portugal)

        assertEquals(State(), viewModel.uiState.value.selectedStateItem)
        assertEquals(City(), viewModel.uiState.value.selectedCityItem)
        assertTrue(viewModel.uiState.value.listOfCities.isEmpty())
        assertFalse(viewModel.isFormValid(viewModel.startDate.value, viewModel.endDate.value, viewModel.uiState.value))

        viewModel.awaitLaunched()
        assertEquals(listOf(lisbon), viewModel.uiState.value.listOfStates)
    }

    @Test
    fun `changing the state clears the city and loads the new cities`() = runTest {
        viewModel.awaitLaunched()
        viewModel.onStateSelected(rio)

        assertEquals(City(), viewModel.uiState.value.selectedCityItem)
        viewModel.awaitLaunched()
        assertEquals(listOf(City(3, "Niterói")), viewModel.uiState.value.listOfCities)
    }

    @Test
    fun `states of a country that is no longer selected are ignored`() = runTest {
        viewModel.awaitLaunched()
        val slow = CompletableDeferred<List<State>>()
        wheneverBlocking { geoApiService.getState("PT") }.thenAnswer { runBlocking { slow.await() } }

        viewModel.onCountryChanged(portugal)
        testDispatcher.scheduler.runCurrent()
        viewModel.onCountryChanged(brazil)
        slow.complete(listOf(lisbon))
        viewModel.awaitLaunched()

        assertEquals(listOf(saoPaulo, rio), viewModel.uiState.value.listOfStates)
    }

    @Test
    fun `saving sends the new location`() = runTest {
        viewModel.awaitLaunched()
        viewModel.onCountryChanged(portugal)
        viewModel.onStateSelected(lisbon)
        viewModel.onCitySelected(City(4, "Sintra"))
        viewModel.onImageSelect(emptyList())

        viewModel.onSave()
        viewModel.awaitLaunched()

        val saved = argumentCaptor<Review>()
        verify(storageService).updateReview(eq("review_1"), saved.capture())
        val address = saved.firstValue.address
        assertEquals(portugal, address.country)
        assertEquals("PT", address.countryCode)
        assertEquals(lisbon, address.state)
        assertEquals(City(4, "Sintra"), address.city)
        assertEquals("Av. Paulista", address.street)
        assertEquals("Only the author opens an older review", false, saved.firstValue.openToVisitors)
    }
}
