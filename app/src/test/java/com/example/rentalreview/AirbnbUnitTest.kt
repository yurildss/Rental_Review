package com.example.rentalreview

import com.example.rentalreview.model.AIRBNB
import com.example.rentalreview.model.airbnbListingUrl
import com.example.rentalreview.screen.review.ReviewScreenState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AirbnbUnitTest {

    @Test
    fun `listing links lose everything but the listing`() {
        val expected = "https://www.airbnb.com/rooms/12345"
        listOf(
            "https://www.airbnb.com/rooms/12345",
            " https://www.airbnb.com.br/rooms/12345?adults=2&source=share&unique_share_id=abc ",
            "airbnb.co.uk/rooms/12345/",
            "http://pt.airbnb.com/rooms/12345#reviews",
            "HTTPS://WWW.AIRBNB.PT/rooms/12345"
        ).forEach { assertEquals(it, expected, airbnbListingUrl(it)) }
        assertEquals("https://www.airbnb.com/rooms/plus/99", airbnbListingUrl("https://www.airbnb.com/rooms/plus/99?x=1"))
        assertEquals("https://www.airbnb.com/h/my-beach-house", airbnbListingUrl("https://airbnb.com/h/my-beach-house"))
        assertEquals("https://abnb.me/AbC123", airbnbListingUrl("https://abnb.me/AbC123"))
    }

    @Test
    fun `anything else is refused`() {
        listOf(
            "", "12345", "https://example.com/rooms/12345", "https://airbnb.com.evil.com/rooms/12345",
            "https://evil.com/?u=https://www.airbnb.com/rooms/12345", "https://notairbnb.com/rooms/12345",
            "https://www.airbnb.com@evil.com/rooms/1", "javascript:alert(1)//airbnb.com/rooms/1",
            "https://www.airbnb.com/users/show/12345", "https://www.airbnb.com/rooms/abc",
            "https://www.airbnb.com/rooms/1 https://evil.com"
        ).forEach { assertNull(it, airbnbListingUrl(it)) }
    }

    @Test
    fun `the link is optional and only matters for Airbnb stays`() {
        assertTrue(ReviewScreenState(platform = AIRBNB).isListingValid())
        assertFalse(ReviewScreenState(platform = AIRBNB, listingUrl = "https://example.com").isListingValid())
        val regular = ReviewScreenState(listingUrl = "https://www.airbnb.com/rooms/1")
        assertTrue(regular.isListingValid())
        assertEquals("", regular.listingToSave())
    }
}
