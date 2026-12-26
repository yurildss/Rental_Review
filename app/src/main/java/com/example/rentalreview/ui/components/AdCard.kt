package com.example.rentalreview.ui.components

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.rentalreview.R
import com.example.rentalreview.model.FeedAd
import com.example.rentalreview.ui.theme.RentalReviewTheme
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView

const val REVIEWS_PER_AD = 7

/** How many ads fit between [reviews] reviews. The list never ends in an ad. */
fun adSlots(reviews: Int): Int = if (reviews == 0) 0 else (reviews - 1) / REVIEWS_PER_AD

/**
 * Looks like a review card but is always labelled. Only the ad's own parts are clickable, as
 * AdMob requires, so the card must not get an onClick.
 */
@Composable
fun AdCard(ad: FeedAd, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier.fillMaxWidth().testTag("adCard")
    ) {
        key(ad) {
            // Google only counts views and clicks on Android views
            AndroidView(
                factory = { context ->
                    val view = LayoutInflater.from(context).inflate(R.layout.ad_card, FrameLayout(context), false)
                    (view as NativeAdView).also { it.show(ad) }
                },
                update = { it.applyColors(colors) },
                onRelease = { it.destroy() },
                // Google draws its AdChoices icon in the corner, where the round border would cut it
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            )
        }
    }
}

private fun NativeAdView.show(ad: FeedAd) {
    headlineView = text(R.id.ad_headline, ad.headline)
    bodyView = text(R.id.ad_body, ad.body)
    advertiserView = text(R.id.ad_advertiser, ad.advertiser)
    callToActionView = text(R.id.ad_call_to_action, ad.callToAction)
    val icon = ad.nativeAd?.icon?.drawable
    iconView = findViewById<ImageView>(R.id.ad_icon).apply {
        setImageDrawable(icon)
        visibility = if (icon == null) View.GONE else View.VISIBLE
    }
    val media = findViewById<MediaView>(R.id.ad_media)
    ad.nativeAd?.let { registerNativeAd(it, media) }
}

private fun NativeAdView.text(id: Int, value: String): TextView = findViewById<TextView>(id).apply {
    text = value
    visibility = if (value.isEmpty()) View.GONE else View.VISIBLE
}

private fun NativeAdView.applyColors(colors: ColorScheme) {
    fun paint(id: Int, color: Int, background: Int? = null) = findViewById<TextView>(id).run {
        setTextColor(color)
        background?.let { backgroundTintList = ColorStateList.valueOf(it) }
    }
    paint(R.id.ad_label, colors.onTertiaryContainer.toArgb(), colors.tertiaryContainer.toArgb())
    paint(R.id.ad_advertiser, colors.onSurfaceVariant.toArgb())
    paint(R.id.ad_headline, colors.onSurface.toArgb())
    paint(R.id.ad_body, colors.onSurface.toArgb())
    paint(R.id.ad_call_to_action, colors.onPrimary.toArgb(), colors.primary.toArgb())
}

@Preview
@Composable
private fun AdCardPreview() {
    RentalReviewTheme {
        AdCard(FeedAd("Moving soon?", "Compare moving companies near you.", "Get a quote", "Movers"))
    }
}
