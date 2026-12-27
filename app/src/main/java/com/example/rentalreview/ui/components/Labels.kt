package com.example.rentalreview.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.rentalreview.R
import com.example.rentalreview.model.Country
import java.text.Collator
import java.util.Locale

// Reviews save the property type and the places in English, whatever the language of the app, so
// that everyone finds the same ones. These translate them only to be shown.

@Composable
fun propertyTypeLabel(type: String): String = when (type) {
    "House" -> stringResource(R.string.type_house)
    "Apartment" -> stringResource(R.string.type_apartment)
    "Studio" -> stringResource(R.string.type_studio)
    "Room" -> stringResource(R.string.type_room)
    "Commercial Space" -> stringResource(R.string.type_commercial)
    "Other" -> stringResource(R.string.type_other)
    else -> type
}

private val inPortuguese get() = Locale.getDefault().language == "pt"

/**
 * The name of a [place] of this country. Only the country itself is translated, also when it stands
 * for a state or city that the data does not have.
 */
fun Country.localize(place: String): String {
    if (place != name || iso2.isBlank() || !inPortuguese) return place
    // Android answers with the code when it does not know the country
    return Locale("", iso2).displayCountry.takeIf { it.isNotBlank() && it != iso2 } ?: place
}

fun List<Country>.sortedForDisplay(): List<Country> =
    if (inPortuguese) sortedWith(compareBy(Collator.getInstance()) { it.localize(it.name) }) else this
