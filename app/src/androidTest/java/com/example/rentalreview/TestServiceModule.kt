package com.example.rentalreview

import android.app.Activity
import android.net.Uri
import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.network.BundledGeoService
import com.example.rentalreview.network.GeoApiService
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.AdsService
import com.example.rentalreview.service.ModerationService
import com.example.rentalreview.service.StorageService
import com.example.rentalreview.service.UploadImageService
import com.example.rentalreview.service.impl.AccountServiceImpl
import com.example.rentalreview.service.impl.ModerationServiceImpl
import com.example.rentalreview.service.impl.StorageServiceImpl
import com.example.rentalreview.service.module.ServiceModule
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Inject

/** The real services, except for Cloudinary and AdMob, which have no local version. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ServiceModule::class])
abstract class TestServiceModule {
    @Binds
    abstract fun accountService(impl: AccountServiceImpl): AccountService

    @Binds
    abstract fun storageService(impl: StorageServiceImpl): StorageService

    @Binds
    abstract fun moderationService(impl: ModerationServiceImpl): ModerationService

    @Binds
    abstract fun geoApiService(impl: BundledGeoService): GeoApiService

    @Binds
    abstract fun uploadImageService(impl: FakeUploadImageService): UploadImageService

    @Binds
    abstract fun adsService(impl: FakeAdsService): AdsService
}

class FakeUploadImageService @Inject constructor() : UploadImageService {
    override suspend fun uploadImage(imageUri: Uri): String = "https://photos.invalid/${imageUri.lastPathSegment}"

    override suspend fun deleteImage(imageUrl: String): Boolean = true
}

class FakeAdsService @Inject constructor() : AdsService {
    companion object {
        var enabled = true
    }

    override val privacyOptionsRequired = false

    override suspend fun prepare(activity: Activity) = enabled

    override suspend fun loadAd() = InlineAd("Fake ad", "Nothing for sale", "Open", "Tests")

    override fun showPrivacyOptions(activity: Activity) = Unit
}
