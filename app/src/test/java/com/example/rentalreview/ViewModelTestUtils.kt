package com.example.rentalreview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.job

/**
 * Waits for every coroutine launched by the ViewModel. `advanceUntilIdle()` is not enough
 * because service calls run on the real `Dispatchers.IO`. Call it inside `runTest`.
 */
suspend fun ViewModel.awaitLaunched() {
    viewModelScope.coroutineContext.job.children.toList().forEach { it.join() }
}
