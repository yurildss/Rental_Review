package com.example.rentalreview

import com.example.rentalreview.model.InlineAd
import com.example.rentalreview.screen.ads.AdsViewModel
import com.example.rentalreview.service.AdsService
import com.example.rentalreview.ui.components.adSlots
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AdsViewModelUnitTest {

    private val adsService = mock<AdsService>()
    private val viewModel = AdsViewModel(adsService)

    @Before
    fun setup() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the first ad needs three reviews before it, the others six, and none ends the list`() {
        assertEquals(listOf(0, 0, 0, 1, 1, 2, 2, 3), listOf(0, 1, 3, 4, 9, 10, 15, 16).map(::adSlots))
    }

    @Test
    fun `loads only the ads that fit`() = runTest {
        whenever(adsService.prepare(any())).thenReturn(true)
        whenever(adsService.loadAd()).thenAnswer { InlineAd("Ad") }
        viewModel.start(mock())
        viewModel.onSlotsChanged(0)
        viewModel.awaitLaunched()
        verify(adsService, never()).loadAd()

        viewModel.onSlotsChanged(2)
        viewModel.awaitLaunched()
        assertEquals(2, viewModel.ads.value.size)

        viewModel.onSlotsChanged(80)
        viewModel.awaitLaunched()
        assertEquals(5, viewModel.ads.value.size)
    }

    @Test
    fun `without consent no ad is requested`() = runTest {
        whenever(adsService.prepare(any())).thenReturn(false)
        viewModel.start(mock())
        viewModel.onSlotsChanged(8)
        viewModel.awaitLaunched()

        verify(adsService, never()).loadAd()
    }

    @Test
    fun `a failure is not retried until more slots appear`() = runTest {
        whenever(adsService.prepare(any())).thenReturn(true)
        viewModel.start(mock())
        viewModel.onSlotsChanged(8)
        viewModel.awaitLaunched()

        verify(adsService, times(1)).loadAd()
        assertTrue(viewModel.ads.value.isEmpty())
    }

    @Test
    fun `old ads are destroyed and replaced, and all are destroyed at the end`() = runTest {
        val old = mock<NativeAd>()
        val new = mock<NativeAd>()
        whenever(adsService.prepare(any())).thenReturn(true)
        whenever(adsService.loadAd())
            .thenReturn(InlineAd("Old", nativeAd = old, loadedAt = 0), InlineAd("New", nativeAd = new))
        viewModel.start(mock())
        viewModel.onSlotsChanged(1)
        viewModel.awaitLaunched()
        viewModel.onSlotsChanged(1)
        viewModel.awaitLaunched()

        verify(old).destroy()
        assertEquals(listOf("New"), viewModel.ads.value.map { it.headline })

        viewModel.onCleared()
        verify(new).destroy()
    }
}
