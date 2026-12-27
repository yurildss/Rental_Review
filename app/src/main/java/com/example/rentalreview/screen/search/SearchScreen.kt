package com.example.rentalreview.screen.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.model.AIRBNB
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.model.State
import com.example.rentalreview.screen.ads.adsFor
import com.example.rentalreview.screen.home.ReviewUiState
import com.example.rentalreview.screen.moderation.ModerationActions
import com.example.rentalreview.screen.moderation.ModerationDialogs
import com.example.rentalreview.screen.moderation.ModerationViewModel
import com.example.rentalreview.ui.components.EmptyState
import com.example.rentalreview.ui.components.PrimaryButton
import com.example.rentalreview.ui.components.ReviewCard
import com.example.rentalreview.ui.components.ReviewsGrid
import com.example.rentalreview.ui.components.SelectField
import com.example.rentalreview.ui.components.adSlots
import com.example.rentalreview.ui.components.localize
import com.example.rentalreview.ui.components.sortedForDisplay
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun SearchScreen(
    onReviewClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
    // The feed, under the same route, has its own
    moderation: ModerationViewModel = hiltViewModel(key = "searchModeration")
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.successSearching){
        BackHandler(onBack = viewModel::onNewSearch)
        ModerationDialogs(moderation, viewModel::hideBlocked)
        SearchResults(
            uiState = uiState,
            ads = adsFor(adSlots(uiState.filteredReviews.size), hiltViewModel(key = "searchAds")),
            moderation = moderation,
            onNewSearch = viewModel::onNewSearch,
            onFavorite = viewModel::addFavorite,
            onRemoveFavorite = viewModel::removeFavorite,
            onReviewClick = onReviewClick,
            onPlatformFilter = viewModel::onPlatformFilter
        )
    }else{
        SearchFilters(
            uiState = uiState,
            onCountryExpanded = viewModel::updateExpandedOptions,
            onStateExpanded = viewModel::updateExpandedStateOptions,
            onCityExpanded = viewModel::updateExpandedCityOptions,
            onCountrySelected = viewModel::onSelectCountryItem,
            onStateSelected = viewModel::onSelectStateItem,
            onCitySelected = viewModel::onSelectCityItem,
            onSearch = viewModel::onSearch
        )
    }
}

@Composable
fun SearchFilters(
    uiState: SearchScreenUiState,
    onCountryExpanded: () -> Unit = {},
    onStateExpanded: () -> Unit = {},
    onCityExpanded: () -> Unit = {},
    onCountrySelected: (Country) -> Unit = {},
    onStateSelected: (State) -> Unit = {},
    onCitySelected: (City) -> Unit = {},
    onSearch: () -> Unit = {}
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.find_reviews), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.find_reviews_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            LocationFields(
                countries = uiState.countries,
                states = uiState.states,
                cities = uiState.cities,
                country = uiState.selectedCountryItem,
                state = uiState.selectedStateItem,
                city = uiState.selectedCityItem,
                countryExpanded = uiState.expandedCountryOptions,
                stateExpanded = uiState.expandedStateOptions,
                cityExpanded = uiState.expandedCityOptions,
                onCountryExpanded = onCountryExpanded,
                onStateExpanded = onStateExpanded,
                onCityExpanded = onCityExpanded,
                onCountrySelected = onCountrySelected,
                onStateSelected = onStateSelected,
                onCitySelected = onCitySelected
            )
            PrimaryButton(
                stringResource(R.string.search),
                onClick = onSearch,
                enabled = uiState.selectedCityItem.name.isNotBlank(),
                loading = uiState.isLoading,
                modifier = Modifier.padding(top = 8.dp).testTag("searchButton")
            )
        }
    }
}

/** Country, state and city, each one enabled when its options are loaded. */
@Composable
fun LocationFields(
    countries: List<Country>,
    states: List<State>,
    cities: List<City>,
    country: Country,
    state: State,
    city: City,
    countryExpanded: Boolean,
    stateExpanded: Boolean,
    cityExpanded: Boolean,
    onCountryExpanded: () -> Unit,
    onStateExpanded: () -> Unit,
    onCityExpanded: () -> Unit,
    onCountrySelected: (Country) -> Unit,
    onStateSelected: (State) -> Unit,
    onCitySelected: (City) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectField(
            stringResource(R.string.country), remember(countries) { countries.sortedForDisplay() },
            country.localize(country.name), { it.localize(it.name) },
            countryExpanded, { onCountryExpanded() }, onCountrySelected, testTag = "Country"
        )
        SelectField(
            stringResource(R.string.state), states, country.localize(state.name), { country.localize(it.name) },
            stateExpanded, { onStateExpanded() }, onStateSelected, testTag = "State"
        )
        SelectField(
            stringResource(R.string.city), cities, country.localize(city.name), { country.localize(it.name) },
            cityExpanded, { onCityExpanded() }, onCitySelected, testTag = "City"
        )
    }
}

@Composable
fun SearchResults(
    uiState: SearchScreenUiState,
    ads: List<InlineAd> = emptyList(),
    moderation: ModerationActions? = null,
    onNewSearch: () -> Unit = {},
    onFavorite: (id: String, index: Int) -> Unit = { _, _ -> },
    onRemoveFavorite: (id: String, index: Int) -> Unit = { _, _ -> },
    onReviewClick: (String) -> Unit = {},
    onPlatformFilter: (String?) -> Unit = {}
) {
    val cityName = uiState.selectedCountryItem.localize(uiState.selectedCityItem.name)
    if (uiState.reviews.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.no_reviews_in, cityName),
            description = stringResource(R.string.no_reviews_in_hint),
            actionLabel = stringResource(R.string.new_search),
            onAction = onNewSearch
        )
        return
    }
    ReviewsGrid(
        reviews = uiState.filteredReviews,
        ads = ads,
        modifier = Modifier.testTag("searchResults"),
        header = {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        cityName,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onNewSearch) { Text(stringResource(R.string.new_search)) }
                }
                // Only when there is something to separate
                if (uiState.reviews.mapNotNull { it?.platform }.distinct().size > 1) {
                    PlatformFilters(uiState.platformFilter, onPlatformFilter)
                }
            }
        }
    ) { _, review ->
        // The actions use the position in the whole list, not in the filtered one
        val index = uiState.reviews.indexOfFirst { it?.id == review.id }
        ReviewCard(
            review = review,
            userId = uiState.userId,
            onClick = { onReviewClick(review.id) },
            moderation = moderation,
            onFavorite = {
                if (uiState.userId in review.favoriteIds) onRemoveFavorite(review.id, index)
                else onFavorite(review.id, index)
            }
        )
    }
}

private val SearchScreenUiState.filteredReviews: List<ReviewUiState?>
    get() = reviews.filter { platformFilter == null || it?.platform == platformFilter }

@Composable
private fun PlatformFilters(selected: String?, onSelected: (String?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(null to stringResource(R.string.filter_all), "" to stringResource(R.string.filter_regular), AIRBNB to stringResource(R.string.filter_airbnb)).forEach { (platform, label) ->
            FilterChip(selected == platform, { onSelected(platform) }, { Text(label) })
        }
    }
}

@Preview
@Composable
private fun SearchFiltersPreview(){
    RentalReviewTheme {
        Surface { SearchFilters(SearchScreenUiState(countries = listOf(Country("Brazil", "BR", "BRA")))) }
    }
}
