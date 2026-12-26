package com.example.rentalreview.service

import android.app.Activity
import com.example.rentalreview.model.InlineAd

interface AdsService {
    /** Whether the law where the user is requires a way to change the ad consent. */
    val privacyOptionsRequired: Boolean

    /** Asks for consent where it is required. Returns whether ads can be loaded. */
    suspend fun prepare(activity: Activity): Boolean

    /** Null when there is no ad to show. The caller must destroy the ad. */
    suspend fun loadAd(): InlineAd?

    fun showPrivacyOptions(activity: Activity)
}
