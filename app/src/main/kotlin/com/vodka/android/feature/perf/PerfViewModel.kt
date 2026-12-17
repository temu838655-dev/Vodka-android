package com.vodka.android.feature.perf

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class PerfViewModel(application: Application) : AndroidViewModel(application) {
    private val sampler = PerfSampler(application)

    private val mutableRunning = MutableStateFlow(true)
    val running: StateFlow<Boolean> = mutableRunning.asStateFlow()

    /** Last [MAX_SAMPLES] readings, one per second while sampling is running and the screen is visible. */
    val samples: StateFlow<List<PerfSample>> = mutableRunning
        .flatMapLatest { isRunning -> if (isRunning) sampleFlow() else emptyFlow() }
        .runningFold(emptyList<PerfSample>()) { history, sample -> (history + sample).takeLast(MAX_SAMPLES) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun toggleRunning() {
        mutableRunning.update { !it }
    }

    private fun sampleFlow(): Flow<PerfSample> = flow {
        while (true) {
            emit(sampler.sample())
            delay(SAMPLE_INTERVAL_MS)
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val MAX_SAMPLES = 60
        const val SAMPLE_INTERVAL_MS = 1_000L
    }
}
