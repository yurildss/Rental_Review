package com.example.rentalreview.network

import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State

/** Countries, states and cities that a review can be located in. See [BundledGeoService]. */
interface GeoApiService {

    suspend fun getCountry(): List<Country>

    suspend fun getState(countryCode: String): List<State>

    suspend fun getCities(countryCode: String, stateCode: String): List<City>
}
