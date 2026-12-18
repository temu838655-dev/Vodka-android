package com.vodka.android.feature.feasibility

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vodka.android.R
import com.vodka.android.core.feasibility.FeasibilityReport
import com.vodka.android.core.feasibility.FeasibilityRepository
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

/**
 * The check is never started automatically: it executes generated code, so it runs only on request.
 */
class FeasibilityViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FeasibilityRepository(application)

    private val mutableState = MutableStateFlow(initialState())
    val state: StateFlow<UiState<FeasibilityReport>> = mutableState.asStateFlow()

    private var job: Job? = null

    private fun initialState(): UiState<FeasibilityReport> =
        if (repository.previousRunCrashed) {
            UiState.Error(getApplication<Application>().getString(R.string.feasibility_previous_crash))
        } else {
            UiState.Empty
        }

    fun run() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            mutableState.value = UiState.Loading
            try {
                val report = withContext(Dispatchers.Default) { repository.run() }
                mutableState.value = if (report.probe.isOk) {
                    UiState.Success(report)
                } else {
                    UiState.Error(report.probe.error)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.e("Feasibility", "Kiểm tra khả thi thất bại: ${e.message}")
                mutableState.value = UiState.Error(e.message)
            }
        }
    }
}
