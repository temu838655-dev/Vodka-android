package com.vodka.android.core.hwprobe

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.UiState
import com.vodka.android.core.report.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HardwareViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HardwareRepository(application)

    private val mutableState = MutableStateFlow<UiState<DeviceReport>>(UiState.Loading)
    val state: StateFlow<UiState<DeviceReport>> = mutableState.asStateFlow()

    private var job: Job? = null
    private var pendingForce = false

    init {
        refresh(forceVulkan = false)
    }

    /**
     * forceVulkan = true runs the Vulkan probe even if the previous probe never finished.
     * A forced request that arrives while a probe is running is queued and runs right after it.
     */
    fun refresh(forceVulkan: Boolean = false) {
        if (job?.isActive == true) {
            if (forceVulkan) pendingForce = true
            return
        }
        val launched = viewModelScope.launch {
            mutableState.value = UiState.Loading
            try {
                val report = withContext(Dispatchers.Default) { repository.collect(forceVulkan) }
                mutableState.value = UiState.Success(report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.e("Hardware", "Thu thập báo cáo thất bại: ${e.message}")
                mutableState.value = UiState.Error(e.message)
            }
        }
        job = launched
        launched.invokeOnCompletion { cause ->
            if (cause == null && pendingForce) {
                pendingForce = false
                refresh(forceVulkan = true)
            }
        }
    }
}
