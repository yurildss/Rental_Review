package com.example.rentalreview.service.module

import com.example.rentalreview.network.GeoApi
import com.example.rentalreview.network.GeoApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    fun geoApiService(): GeoApiService = GeoApi.retrofitService
}
