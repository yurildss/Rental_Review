package com.example.rentalreview

import com.example.rentalreview.model.Address
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State
import com.example.rentalreview.ui.components.localize
import com.example.rentalreview.ui.components.sortedForDisplay
import com.example.rentalreview.ui.components.toDisplayText
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

class LabelsUnitTest {
    private val original = Locale.getDefault()
    private val brazil = Country("Brazil", "BR", "BRA")
    private val southAfrica = Country("South Africa", "ZA", "ZAF")
    private val germany = Country("Germany", "DE", "DEU")

    @Before
    fun setUp() = Locale.setDefault(Locale("pt", "BR"))

    @After
    fun tearDown() = Locale.setDefault(original)

    @Test
    fun `countries are shown and sorted in Portuguese`() {
        val countries = listOf(brazil, germany, southAfrica).sortedForDisplay()
        assertEquals(listOf("África do Sul", "Alemanha", "Brasil"), countries.map { it.localize(it.name) })
    }

    @Test
    fun `only the country is translated in an address`() {
        val address = Address("Rua A", "10", City(1, "Campinas"), State("BR", "São Paulo", "SP"), country = brazil)
        assertEquals("Rua A, 10, Campinas, São Paulo, Brasil", address.toDisplayText())
    }

    @Test
    fun `a country in place of its state and city is shown once`() {
        val address = Address(city = City(0, "Germany"), state = State("DE", "Germany", "DE"), country = germany)
        assertEquals("Alemanha", address.toDisplayText())
    }

    @Test
    fun `other languages use the names of the data`() {
        Locale.setDefault(Locale("es", "ES"))
        assertEquals("Brazil", brazil.localize("Brazil"))
        assertEquals(listOf(germany, brazil), listOf(germany, brazil).sortedForDisplay())
    }
}
