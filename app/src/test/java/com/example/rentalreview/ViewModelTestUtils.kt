package com.example.rentalreview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.job

/**
 * Waits for every coroutine launched by the ViewModel, including those they launch. `advanceUntilIdle()` is not enough
 * because service calls run on the real `Dispatchers.IO`. Call it inside `runTest`.
 */
suspend fun ViewModel.awaitLaunched() {
    while (true) {
        val running = viewModelScope.coroutineContext.job.children.toList()
        if (running.isEmpty()) return
        running.forEach { it.join() }
    }
}
