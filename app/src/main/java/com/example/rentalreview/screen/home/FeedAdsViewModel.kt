package com.example.rentalreview.screen.home

import android.app.Activity
import androidx.lifecycle.viewModelScope
import com.example.rentalreview.model.FeedAd
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.service.AdsService
import com.example.rentalreview.ui.components.adSlots
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Loads the ads of the feed as it grows. Ads failing is not an error for the user. */
@HiltViewModel
class FeedAdsViewModel @Inject constructor(
    private val adsService: AdsService
) : RentalReviewAppViewModel() {

    private val _ads = MutableStateFlow<List<FeedAd>>(emptyList())
    val ads = _ads.asStateFlow()

    private var ready = false
    private var loading = false
    private var slots = 0

    suspend fun start(activity: Activity) {
        ready = adsService.prepare(activity)
        load()
    }

    fun onReviewsLoaded(count: Int) {
        slots = adSlots(count)
        load()
    }

    private fun load() {
        if (!ready || loading) return
        if (_ads.value.any { it.isExpired }) clear()
        loading = true
        viewModelScope.launch {
            try {
                while (_ads.value.size < minOf(slots, MAX_ADS)) {
                    val ad = adsService.loadAd() ?: break
                    _ads.update { it + ad }
                }
            } finally {
                loading = false
            }
        }
    }

    private fun clear() {
        val old = _ads.value
        _ads.value = emptyList()
        old.forEach { it.destroy() }
    }

    public override fun onCleared() = clear()

    private companion object {
        /** Each one keeps its images in memory. */
        const val MAX_ADS = 5
    }
}
