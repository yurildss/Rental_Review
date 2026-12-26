package com.example.rentalreview.screen.ads

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.screen.RentalReviewAppViewModel
import com.example.rentalreview.service.AdsService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Ads for the [slots] a screen has now. They arrive one at a time, and there may be fewer than asked.
 *
 * An ad belongs to a single place. Screens under the same route, like the home tabs, must pass their
 * own [viewModel] by key.
 */
@Composable
fun adsFor(slots: Int, viewModel: AdsViewModel = hiltViewModel()): List<InlineAd> {
    val ads by viewModel.ads.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    LaunchedEffect(activity) { activity?.let { viewModel.start(it) } }
    LaunchedEffect(slots) { viewModel.onSlotsChanged(slots) }
    return ads
}

/** Loads the ads of one screen as it grows. Ads failing is not an error for the user. */
@HiltViewModel
class AdsViewModel @Inject constructor(
    private val adsService: AdsService
) : RentalReviewAppViewModel() {

    private val _ads = MutableStateFlow<List<InlineAd>>(emptyList())
    val ads = _ads.asStateFlow()

    private var ready = false
    private var loading = false
    private var slots = 0

    suspend fun start(activity: Activity) {
        ready = adsService.prepare(activity)
        load()
    }

    fun onSlotsChanged(count: Int) {
        slots = count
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
