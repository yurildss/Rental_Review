package com.example.rentalreview.service.module

import com.example.rentalreview.network.BundledGeoService
import com.example.rentalreview.network.GeoApiService
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.AdsService
import com.example.rentalreview.service.ModerationService
import com.example.rentalreview.service.StorageService
import com.example.rentalreview.service.UploadImageService
import com.example.rentalreview.service.impl.AccountServiceImpl
import com.example.rentalreview.service.impl.AdsServiceImpl
import com.example.rentalreview.service.impl.ModerationServiceImpl
import com.example.rentalreview.service.impl.StorageServiceImpl
import com.example.rentalreview.service.impl.UploadImageImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {
    @Binds
    abstract fun provideAccountService(impl: AccountServiceImpl): AccountService

    @Binds
    abstract fun provideStorageService(impl: StorageServiceImpl): StorageService

    @Binds
    abstract fun provideUploadImageService(impl: UploadImageImpl): UploadImageService

    @Binds
    abstract fun provideGeoApiService(impl: BundledGeoService): GeoApiService

    @Binds
    abstract fun provideModerationService(impl: ModerationServiceImpl): ModerationService

    @Binds
    abstract fun provideAdsService(impl: AdsServiceImpl): AdsService
}