package com.example.rentalreview.model

/** [Review.platform] of a stay booked on Airbnb. Empty means a regular rental. */
const val AIRBNB = "Airbnb"

private val LISTING = Regex(
    """^(?:https?://)?(?:[a-z-]+\.)?airbnb\.(?:com|(?:com?\.)?[a-z]{2})/(rooms/(?:plus/|luxury/)?\d+|h/[\w-]+)/?(?:[?#]\S*)?$""",
    RegexOption.IGNORE_CASE
)
private val SHORT_LINK = Regex("""^(?:https?://)?abnb\.me/(\w+)/?(?:[?#]\S*)?$""", RegexOption.IGNORE_CASE)

/**
 * The address of an Airbnb listing, or null when [text] is anything else. Always points to Airbnb,
 * whatever was typed, and leaves out the rest of the link, which can identify who shared it.
 */
fun airbnbListingUrl(text: String): String? {
    val link = text.trim()
    LISTING.find(link)?.let { return "https://www.airbnb.com/${it.groupValues[1]}" }
    SHORT_LINK.find(link)?.let { return "https://abnb.me/${it.groupValues[1]}" }
    return null
}
