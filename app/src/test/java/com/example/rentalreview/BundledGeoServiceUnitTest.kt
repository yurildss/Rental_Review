package com.example.rentalreview

import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State
import com.example.rentalreview.network.BundledGeoService
import com.example.rentalreview.network.citiesOf
import com.example.rentalreview.network.statesOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Reads the real files of `src/main/assets`, so it also checks the bundled data. */
class BundledGeoServiceUnitTest {

    private val opened = mutableListOf<String>()
    private val service = BundledGeoService { path ->
        opened.add(path)
        File("src/main/assets", path).inputStream()
    }

    private suspend fun country(iso2: String) = service.getCountry().single { it.iso2 == iso2 }

    @Test
    fun `read a country with its states and cities`() = runBlocking {
        val brazil = country("BR")
        assertEquals(Country("Brazil", "BR", "BRA"), brazil)

        val states = service.statesOf(brazil)
        assertEquals(27, states.size)
        val saoPaulo = states.single { it.iso2 == "SP" }
        assertEquals(State(countryCode = "BR", name = "São Paulo", iso2 = "SP"), saoPaulo)

        val cities = service.citiesOf(brazil, saoPaulo)
        assertEquals(649, cities.size)
        assertEquals(City(10080, "Adamantina"), cities.first())
        assertEquals(1, cities.count { it.name == "São Paulo" })
    }

    @Test
    fun `offer the state when it has no cities`() = runBlocking {
        val aland = country("AX")
        val eckero = service.statesOf(aland).single { it.iso2 == "08" }

        assertEquals("Eckerö", eckero.name)
        assertEquals(emptyList<City>(), service.getCities("AX", "08"))
        assertEquals(listOf(City(name = "Eckerö")), service.citiesOf(aland, eckero))
    }

    @Test
    fun `offer the country when it has no states`() = runBlocking {
        val gibraltar = country("GI")

        assertEquals(emptyList<State>(), service.getState("GI"))
        val state = service.statesOf(gibraltar).single()
        assertEquals("Gibraltar", state.name)
        assertEquals(listOf(City(name = "Gibraltar")), service.citiesOf(gibraltar, state))
    }

    @Test
    fun `read the file of a country only once in a row`() = runBlocking {
        service.getState("BR")
        service.getCities("BR", "SP")
        service.getCities("BR", "RJ")
        assertEquals(listOf("locations/BR.txt"), opened)

        assertEquals("PT", service.getState("PT").first().countryCode)
        assertEquals("BR", service.getState("BR").first().countryCode)
    }

    @Test
    fun `every bundled country can be read`() = runBlocking {
        val countries = service.getCountry()
        assertEquals(250, countries.size)
        assertEquals(250, countries.distinctBy { it.iso2 }.size)

        var stateCount = 0
        var cityCount = 0
        for (country in countries) {
            assertTrue("$country", country.name.isNotBlank() && country.iso3.length == 3)
            val states = service.getState(country.iso2)
            assertEquals(country.name, states.size, states.distinctBy { it.iso2 }.size)
            for (state in states) {
                assertTrue("$state", state.name.isNotBlank() && state.iso2.isNotBlank())
                val cities = service.getCities(country.iso2, state.iso2)
                assertTrue("$state", cities.all { it.id > 0 && it.name.isNotBlank() })
                cityCount += cities.size
            }
            stateCount += states.size
        }
        assertEquals(5327, stateCount)
        assertEquals(171342, cityCount)
    }
}
