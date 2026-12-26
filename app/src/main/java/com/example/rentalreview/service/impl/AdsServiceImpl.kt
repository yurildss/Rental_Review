package com.example.rentalreview.service.impl

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.rentalreview.BuildConfig
import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.service.AdsService
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration.PublisherPrivacyPersonalizationState
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.android.ump.ConsentInformation.PrivacyOptionsRequirementStatus
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class AdsServiceImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : AdsService {

    private val consent by lazy { UserMessagingPlatform.getConsentInformation(context) }
    private val initializing = Mutex()
    private var consentChecked = false

    private val adsConfigured = BuildConfig.ADMOB_APP_ID.isNotEmpty() && BuildConfig.NATIVE_AD_UNIT_ID.isNotEmpty()

    override val privacyOptionsRequired: Boolean
        get() = adsConfigured &&
                consent.privacyOptionsRequirementStatus == PrivacyOptionsRequirementStatus.REQUIRED

    override suspend fun prepare(activity: Activity): Boolean {
        if (!adsConfigured) return false
        if (!consentChecked) {
            // After an error, the answer from an earlier session still counts
            if (updateConsent(activity)) showConsentFormIfRequired(activity)
            consentChecked = true
        }
        if (!consent.canRequestAds()) return false
        withContext(Dispatchers.IO) { initializing.withLock { if (!MobileAds.isInitialized) initialize() } }
        return true
    }

    override suspend fun loadAd(): InlineAd? {
        if (!consent.canRequestAds() || !MobileAds.isInitialized) return null
        val request = NativeAdRequest.Builder(BuildConfig.NATIVE_AD_UNIT_ID, listOf(NativeAd.NativeAdType.NATIVE))
            .setMediaAspectRatio(NativeAd.NativeMediaAspectRatio.LANDSCAPE)
            .build()
        val ad = suspendCancellableCoroutine<NativeAd?> { continuation ->
            NativeAdLoader.load(request, object : NativeAdLoaderCallback {
                override fun onNativeAdLoaded(nativeAd: NativeAd) {
                    continuation.resume(nativeAd) { _, _, _ -> nativeAd.destroy() }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.w(TAG, "No ad: ${adError.message}")
                    continuation.resume(null)
                }
            })
        }
        return ad?.let {
            InlineAd(
                headline = it.headline.orEmpty(),
                body = it.body.orEmpty(),
                callToAction = it.callToAction.orEmpty(),
                advertiser = it.advertiser.orEmpty(),
                nativeAd = it
            )
        }
    }

    override fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            error?.let { Log.w(TAG, "Privacy options: ${it.message}") }
        }
    }

    private suspend fun updateConsent(activity: Activity): Boolean = suspendCancellableCoroutine { continuation ->
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            { continuation.resume(true) },
            { error ->
                Log.w(TAG, "Consent update: ${error.message}")
                continuation.resume(false)
            }
        )
    }

    private suspend fun showConsentFormIfRequired(activity: Activity) = suspendCancellableCoroutine { continuation ->
        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
            error?.let { Log.w(TAG, "Consent form: ${it.message}") }
            continuation.resume(Unit)
        }
    }

    /** Ads never follow the user's interests: Google has no consent form for Brazil's LGPD. */
    private fun initialize() {
        MobileAds.initialize(
            context,
            InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID)
                // Its popup, only on test devices, covers the reviews. Enable it after changing AdCard
                .setNativeValidatorDisabled()
                .setRequestConfiguration(
                    RequestConfiguration.Builder()
                        .setPublisherPrivacyPersonalizationState(PublisherPrivacyPersonalizationState.DISABLED)
                        .build()
                )
                .build()
        )
    }

    private companion object {
        const val TAG = "AdsService"
    }
}
