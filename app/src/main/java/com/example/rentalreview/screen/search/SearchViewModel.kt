package com.example.rentalreview.screen.search

import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.Review
import com.example.rentalreview.model.State
import com.example.rentalreview.network.GeoApiService
import com.example.rentalreview.network.citiesOf
import com.example.rentalreview.network.statesOf
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.screen.home.ReviewUiState
import com.example.rentalreview.screen.home.without
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * ViewModel for the Search screen.
 *
 * Manages the state and logic for searching reviews by geographic location
 * (country, state, city). Handles user selections, dropdown expansions,
 * API calls to retrieve location data, and filtering reviews from [StorageService].
 *
 * Inherits coroutine launching and error handling from [RentalReviewAppViewModel].
 *
 * @property reviewRepository Service responsible for retrieving and updating review data.
 * @property accountService Service responsible for user account data.
 * @property geoApiService API that lists countries, states and cities.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val reviewRepository: StorageService,
    private val accountService: AccountService,
    private val geoApiService: GeoApiService
): RentalReviewAppViewModel(){
    // Holds the mutable UI state internally
    private val _uiState = MutableStateFlow(SearchScreenUiState())
    /**
     * Publicly exposed immutable state for the UI to observe.
     */
    val uiState = _uiState.asStateFlow()

    init {
        launchCatching {
            val listCountry = withContext(Dispatchers.IO) { geoApiService.getCountry() }
            _uiState.value = _uiState.value.copy(countries = listCountry)
        }
    }
    /**
     * Updates the selected item index (used for UI purposes like tab or pager).
     */
    fun onSelectedItemIndex(index: Int){
        _uiState.value = _uiState.value.copy(selectedItemIndex = index)

    }
    /**
     * Toggles the dropdown menu for country selection.
     */
    fun updateExpandedOptions(){
        _uiState.value = _uiState.value.copy(
            expandedCountryOptions = !_uiState.value.expandedCountryOptions
        )
    }
    /**
     * Toggles the dropdown menu for state selection.
     */
    fun updateExpandedStateOptions(){
        _uiState.value = _uiState.value.copy(
            expandedStateOptions = !_uiState.value.expandedStateOptions
        )
    }
    /**
     * Handles the selection of a country and triggers state loading.
     */
    fun onSelectCountryItem(item: Country){
        _uiState.value = _uiState.value.copy(
            selectedCountryItem = item,
            selectedStateItem = State(),
            selectedCityItem = City(),
            states = emptyList(),
            cities = emptyList()
        )
        getStates()
    }
    /**
     * Handles the selection of a state and triggers city loading.
     */
    fun onSelectStateItem(item: State){
        _uiState.value = _uiState.value.copy(
            selectedStateItem = item,
            selectedCityItem = City(),
            cities = emptyList()
        )
        getCities()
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
                _uiState.value = _uiState.value.copy(states = listState)
            }
        }
    }
    /**
     * Toggles the dropdown menu for city selection.
     */
    fun updateExpandedCityOptions(){
        _uiState.value = _uiState.value.copy(
            expandedCityOptions = !_uiState.value.expandedCityOptions
        )
    }
    /**
     * Handles the selection of a city.
     */
    fun onSelectCityItem(item: City){
        _uiState.value = _uiState.value.copy(selectedCityItem = item)
    }
    /**
     * Retrieves the list of cities for the selected state and country.
     */
    fun getCities(){
        val country = _uiState.value.selectedCountryItem
        val state = _uiState.value.selectedStateItem
        launchCatching {
            val listCity = withContext(Dispatchers.IO){ geoApiService.citiesOf(country, state) }
            if(_uiState.value.selectedCountryItem == country && _uiState.value.selectedStateItem == state){
                _uiState.value = _uiState.value.copy(cities = listCity)
            }
        }
    }
    /**
     * Fetches reviews for the selected city and maps them to [ReviewUiState] for UI rendering.
     */
    fun onSearch(){
        _uiState.update { it.copy(isLoading = true) }
        launchCatching {
            try {
                val reviews = withContext(Dispatchers.IO) { reviewRepository.getReviewsByCity(_uiState.value.selectedCityItem.name) }
                _uiState.update { state ->
                    state.copy(
                        userId = accountService.currentUserId,
                        reviews = reviews.map { it?.toReviewUiState() },
                        successSearching = true,
                        platformFilter = null
                    )
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun hideBlocked(blocked: Set<String>) = _uiState.update { it.copy(reviews = it.reviews.without(blocked)) }

    /** [platform] null shows everything. */
    fun onPlatformFilter(platform: String?){
        _uiState.update { it.copy(platformFilter = platform) }
    }

    /**
     * Goes back from the results to the filters.
     */
    fun onNewSearch(){
        _uiState.update { it.copy(successSearching = false) }
    }

    /**
     * Adds the current user to the favorites list for a given review.
     *
     * @param reviewId ID of the review to favorite.
     * @param index Index of the review in the UI state list.
     */
    fun addFavorite(reviewId: String, index: Int) {
        launchCatching {
            val currentUserId = accountService.currentUserId
            val currentList = _uiState.value.reviews

            val updatedReview = currentList[index]?.copy(
                favoriteIds = currentList[index]?.favoriteIds?.toMutableList()?.apply {
                    if (!contains(currentUserId)) add(currentUserId)
                } ?: mutableListOf(currentUserId)
            )

            if (updatedReview != null) {
                val updatedList = currentList.toMutableList().apply {
                    this[index] = updatedReview
                }

                _uiState.update { it.copy(reviews = updatedList) }

                //backend
                withContext(Dispatchers.IO) { reviewRepository.addFavorite(reviewId, currentUserId) }
            }
        }
    }

    /**
     * Remove a review from favorites
     */
    fun removeFavorite(reviewId: String, index: Int) {
        launchCatching {
            val currentUserId = accountService.currentUserId
            _uiState.update { state ->
                state.copy(reviews = state.reviews.mapIndexed { i, review ->
                    if (i == index) review?.copy(
                        favoriteIds = review.favoriteIds.filterNot { it == currentUserId }.toMutableList()
                    ) else review
                }.toMutableList())
            }
            withContext(Dispatchers.IO) { reviewRepository.removeFavorite(reviewId, currentUserId) }
        }
    }

    /***
     * Convert to data class ReviewUiState
     */
    fun Review.toReviewUiState(): ReviewUiState {
        return ReviewUiState(
            id = id,
            title = title,
            rating = rating,
            review = review,
            type = type,
            platform = platform,
            startDate = startDate,
            endDate = endDate,
            address = address,
            likesIds = likesIds,
            comments = comments,
            timestamp = timestamp,
            favoriteIds = favoriteIdsUsers,
            imageUrl = imageUri,
            authorId = userId
        )
    }
}
/**
 * Holds the UI data for the Search screen.
 *
 * Represents all the state needed to render the search feature,
 * including location selections, dropdown states, and fetched reviews.
 *
 * @property userId ID of the current user.
 * @property reviews List of reviews matching the current search filters.
 * @property countries List of available countries.
 * @property cities List of available cities.
 * @property states List of available states.
 * @property selectedItemIndex Index of the currently selected navigation item/tab.
 * @property selectedCountryItem Currently selected country.
 * @property expandedCountryOptions Whether the country dropdown is expanded.
 * @property selectedStateItem Currently selected state.
 * @property expandedStateOptions Whether the state dropdown is expanded.
 * @property selectedCityItem Currently selected city.
 * @property expandedCityOptions Whether the city dropdown is expanded.
 * @property platformFilter Only shows reviews of this platform; null shows all.
 */
data class SearchScreenUiState(
    val userId: String = "",
    val reviews: List<ReviewUiState?> = mutableListOf(),
    val countries: List<Country> = mutableListOf(),
    val cities: List<City> = mutableListOf(),
    val states: List<State> = mutableListOf(),
    val selectedItemIndex: Int = 0,
    val selectedCountryItem: Country = Country("", "", ""),
    val expandedCountryOptions: Boolean = false,
    val selectedStateItem: State = State("", "", ""),
    val expandedStateOptions: Boolean = false,
    val selectedCityItem: City = City(0, ""),
    val expandedCityOptions: Boolean = false,
    val successSearching: Boolean = false,
    val isLoading: Boolean = false,
    val platformFilter: String? = null
)