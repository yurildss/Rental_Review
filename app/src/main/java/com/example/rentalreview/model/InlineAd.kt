package com.example.rentalreview.model

import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd

/** An ad shown among the reviews, never over them. [nativeAd] is what Google counts; only tests and previews lack it. */
class InlineAd(
    val headline: String,
    val body: String = "",
    val callToAction: String = "",
    val advertiser: String = "",
    val nativeAd: NativeAd? = null,
    val loadedAt: Long = System.currentTimeMillis()
) {
    /** Google does not pay for ads shown more than an hour after loading. */
    val isExpired: Boolean
        get() = System.currentTimeMillis() - loadedAt > 60 * 60 * 1000

    fun destroy() {
        nativeAd?.destroy()
    }
}
