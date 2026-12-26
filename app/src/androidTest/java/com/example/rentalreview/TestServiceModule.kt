package com.example.rentalreview

import android.net.Uri
import com.example.rentalreview.network.BundledGeoService
import com.example.rentalreview.network.GeoApiService
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import com.example.rentalreview.service.UploadImageService
import com.example.rentalreview.service.impl.AccountServiceImpl
import com.example.rentalreview.service.impl.StorageServiceImpl
import com.example.rentalreview.service.module.ServiceModule
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Inject

/** The real services, except for Cloudinary, which has no local version. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ServiceModule::class])
abstract class TestServiceModule {
    @Binds
    abstract fun accountService(impl: AccountServiceImpl): AccountService

    @Binds
    abstract fun storageService(impl: StorageServiceImpl): StorageService

    @Binds
    abstract fun geoApiService(impl: BundledGeoService): GeoApiService

    @Binds
    abstract fun uploadImageService(impl: FakeUploadImageService): UploadImageService
}

class FakeUploadImageService @Inject constructor() : UploadImageService {
    override suspend fun uploadImage(imageUri: Uri): String = "https://photos.invalid/${imageUri.lastPathSegment}"

    override suspend fun deleteImage(imageUrl: String): Boolean = true
}
