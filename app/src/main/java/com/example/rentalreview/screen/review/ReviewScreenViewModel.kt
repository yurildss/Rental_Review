package com.example.rentalreview.screen.review

import android.net.Uri
import com.example.rentalreview.common.SnackbarManager
import com.example.rentalreview.common.SnackbarMessage
import com.example.rentalreview.model.AIRBNB
import com.example.rentalreview.model.Address
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.Review
import com.example.rentalreview.model.State
import com.example.rentalreview.model.airbnbListingUrl
import com.example.rentalreview.network.GeoApiService
import com.example.rentalreview.network.citiesOf
import com.example.rentalreview.network.statesOf
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import com.example.rentalreview.service.UploadImageService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class ReviewScreenViewModel @Inject constructor(
    private val reviewRepository: StorageService,
    private val accountService: AccountService,
    private val uploadImageService: UploadImageService,
    private val geoApiService: GeoApiService
) : RentalReviewAppViewModel() {

    private val _uiState = MutableStateFlow(ReviewScreenState())
    val uiState: StateFlow<ReviewScreenState> = _uiState.asStateFlow()

    private val _startDate = MutableStateFlow<LocalDate?>(LocalDate.now())
    val startDate: StateFlow<LocalDate?> = _startDate.asStateFlow()

    private val _endDate = MutableStateFlow<LocalDate?>(LocalDate.of(2025, 12, 31))
    val endDate: StateFlow<LocalDate?> = _endDate.asStateFlow()

    private val _uploadState = MutableStateFlow(ImageUploadState())

    private var imageUri: MutableList<String> = mutableListOf()
    init {
        launchCatching {
            _uiState.value = _uiState.value.copy(userId = accountService.currentUserId)
            val listCountry = withContext(Dispatchers.IO) { geoApiService.getCountry() }
            _uiState.value = _uiState.value.copy(listOfCountries = listCountry)
        }
    }

    /**
     * Retrieves the list of states for the selected country.
     */
    fun getStates(){
        val country = _uiState.value.selectedCountryItem
        launchCatching {
            val listState = withContext(Dispatchers.IO) { geoApiService.statesOf(country) }
            // Ignore a late response for a country that is no longer selected
            if(_uiState.value.selectedCountryItem == country){
                _uiState.value = _uiState.value.copy(listOfStates = listState)
            }
        }
    }

    /**
     * Retrieves the list of cities for the selected state and country.
     */
    fun getCities(){
        val country = _uiState.value.selectedCountryItem
        val state = _uiState.value.selectedStateItem
        launchCatching {
            val listCity = withContext(Dispatchers.IO) { geoApiService.citiesOf(country, state) }
            if(_uiState.value.selectedCountryItem == country && _uiState.value.selectedStateItem == state){
                _uiState.value = _uiState.value.copy(listOfCities = listCity)
            }
        }
    }

    fun onDateRangeSelected(startMillis: Long?, endMillis: Long?) {
        val zoneId = ZoneId.systemDefault()
        _startDate.value = startMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
        }
        _endDate.value = endMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
        }
    }

    fun openDialog() {
        _uiState.value = _uiState.value.copy(openDialog = true)
    }

    fun closeDialog() {
        _uiState.value = _uiState.value.copy(openDialog = false)
    }

    fun updateReview(review: String) {
        _uiState.value = _uiState.value.copy(review = review)
    }

    fun updateExpandedOptions(expanded: Boolean) {
        _uiState.value = _uiState.value.copy(expandedOptions = expanded)
    }

    fun typeRental(type: String){
        _uiState.value = _uiState.value.copy(type = type)
    }

    fun onPlatformChanged(platform: String){
        _uiState.value = _uiState.value.copy(platform = platform)
    }

    fun onListingUrlChanged(listingUrl: String){
        _uiState.value = _uiState.value.copy(listingUrl = listingUrl)
    }

    fun onTitleChanged(title: String){
        _uiState.value = _uiState.value.copy(title = title)
    }

    fun onStreetChanged(street: String){
        _uiState.value = _uiState.value.copy(street = street)
    }

    fun onNumberChanged(number: String){
        _uiState.value = _uiState.value.copy(number = number)
    }

    fun onZipChanged(zip: String){
        _uiState.value = _uiState.value.copy(zip = zip)
    }

    fun onCountryChanged(country: Country){
        _uiState.value = _uiState.value.copy(
            selectedCountryItem = country,
            selectedStateItem = State(),
            selectedCityItem = City(),
            listOfStates = emptyList(),
            listOfCities = emptyList()
        )
        getStates()
    }

    fun onCountryExpandedOptions(){
        _uiState.value = _uiState.value.copy(expandedCountryOptions = !_uiState.value.expandedCountryOptions)
    }

    fun onStateExpandedOptions(){
        _uiState.value = _uiState.value.copy(expandedStateOptions = !_uiState.value.expandedStateOptions)
    }

    fun onCityExpandedOptions(){
        _uiState.value = _uiState.value.copy(expandedCityOptions = !_uiState.value.expandedCityOptions)
    }

    fun onStateSelected(state: State){
        _uiState.value = _uiState.value.copy(
            selectedStateItem = state,
            selectedCityItem = City(),
            listOfCities = emptyList()
        )
        getCities()
    }

    fun onCitySelected(city: City){
        _uiState.value = _uiState.value.copy(selectedCityItem = city)
    }

    fun onImageSelect(imageGallery: List<Uri>){
        _uiState.value = _uiState.value.copy(imageGallery = imageGallery)
    }

    fun onSave(onSaved: () -> Unit = {}){
        launchCatching {
            _uiState.value = _uiState.value.copy(buttonClick = true)
            try {
                if(_uiState.value.title.isEmpty()){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Title cannot be empty"))
                    return@launchCatching
                }

                if(_uiState.value.type.isEmpty()){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Type cannot be empty"))
                    return@launchCatching
                }

                if(!_uiState.value.isListingValid()){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Enter the link of an Airbnb listing or leave it empty"))
                    return@launchCatching
                }

                if(startDate.value == LocalDate.now()){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Start date cannot be empty"))
                    return@launchCatching
                }

                if(endDate.value == LocalDate.of(2025, 12, 31)){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("End date cannot be empty"))
                    return@launchCatching
                }

                if(_uiState.value.selectedCountryItem == Country("", "", "")){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Country cannot be empty"))
                    return@launchCatching
                }

                if(_uiState.value.selectedStateItem == State("", "", "")){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("State cannot be empty"))
                    return@launchCatching
                }

                if(_uiState.value.selectedCityItem == City(0, "")){
                    SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("City cannot be empty"))
                    return@launchCatching
                }

                imageUri = mutableListOf()
                if(_uiState.value.imageGallery.isNotEmpty()){
                    runCatching {
                        _uiState.value.imageGallery.map {
                           uploadImageService.uploadImage(it)
                        }
                    }.onSuccess { uploadUrls ->
                       imageUri = uploadUrls.toMutableList()
                    }.onFailure {
                        SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Image upload failed"))
                        return@launchCatching
                    }
                }

                reviewRepository.saveReview(Review(
                    title = _uiState.value.title,
                    type = _uiState.value.type,
                    platform = _uiState.value.platform,
                    listingUrl = _uiState.value.listingToSave(),
                    startDate = _startDate.value?.format(DateTimeFormatter.ISO_LOCAL_DATE) ?: "",
                    endDate = _endDate.value?.format(DateTimeFormatter.ISO_LOCAL_DATE) ?: "",
                    rating = _uiState.value.rating,
                    review = _uiState.value.review,
                    address = _uiState.value.toAddress(),
                    userId = uiState.value.userId,
                    imageUri = imageUri
                ))
                SnackbarManager.showMessage(SnackbarMessage.StringSnackbar("Review published"))
                onSaved()
            } finally {
                _uiState.value = _uiState.value.copy(buttonClick = false)
            }
        }
    }

    fun onRatingChanged(rating: Int){
        _uiState.value = _uiState.value.copy(rating = rating)
    }

    fun ReviewScreenState.toAddress() = Address(
        street = if(isAirbnb) "" else street,
        number = if(isAirbnb) "" else number,
        city = selectedCityItem,
        state = selectedStateItem,
        zip = zip,
        country = selectedCountryItem,
        countryCode = selectedCountryItem.iso2
    )

}

data class ReviewScreenState(
    val title: String = "",
    val options: List<String> = listOf("",
        "House",
        "Apartment",
        "Studio",
        "Room",
        "Commercial Space",
        "Other"),
    val expandedOptions: Boolean = false,
    val rating: Int = 0,
    val review: String = "",
    val type: String = "",
    val platform: String = "",
    val listingUrl: String = "",
    val openDialog: Boolean = false,
    val street: String = "",
    val number: String = "",
    val zip: String = "",
    val selectedItemIndex: Int = 0,
    val selectedCountryItem: Country = Country("", "", ""),
    val expandedCountryOptions: Boolean = false,
    val selectedStateItem: State = State("", "", ""),
    val expandedStateOptions: Boolean = false,
    val selectedCityItem: City = City(0, ""),
    val expandedCityOptions: Boolean = false,
    val userId: String = "",
    val listOfCountries: List<Country> = listOf(),
    val listOfStates: List<State> = listOf(),
    val listOfCities: List<City> = listOf(),
    val imageGallery: List<Uri> = emptyList(),
    val buttonClick: Boolean = false
) {
    /** Reviews are public: for these, the street and number of the host are not asked nor saved. */
    val isAirbnb get() = platform == AIRBNB

    /** The link is optional. */
    fun isListingValid() = !isAirbnb || listingUrl.isBlank() || airbnbListingUrl(listingUrl) != null

    fun listingToSave() = if (isAirbnb) airbnbListingUrl(listingUrl).orEmpty() else ""
}

data class ImageUploadState(
    val imageUrl: String = "",
    val error: Boolean = false,
    val success: Boolean = false
)