package com.example.rentalreview.common

import java.util.Locale

/** The pages in `docs/`, in Portuguese or English. */
object Website {
    private const val HOME = "https://yurildss.github.io/Rental_Review/"

    val terms get() = page("terms.html")
    val privacy get() = page("privacy.html")

    private fun page(file: String) = HOME + (if (Locale.getDefault().language == "pt") "" else "en/") + file
}
