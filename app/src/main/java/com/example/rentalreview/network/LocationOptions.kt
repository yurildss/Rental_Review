package com.example.rentalreview.network

import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State

// The data has no states for some countries and no cities for hundreds of states. Every form
// requires both, so the larger place is offered as the only option instead of an empty list.

/** States of [country], or the country itself when it has none. */
suspend fun GeoApiService.statesOf(country: Country): List<State> =
    getState(country.iso2).ifEmpty { listOf(country.asState()) }

/** Cities of [state], or the state itself when it has none. */
suspend fun GeoApiService.citiesOf(country: Country, state: State): List<City> {
    val cities = if (state == country.asState()) emptyList() else getCities(country.iso2, state.iso2)
    return cities.ifEmpty { listOf(City(name = state.name)) }
}

private fun Country.asState() = State(countryCode = iso2, name = name, iso2 = iso2)
