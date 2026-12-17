package com.vodka.android.feature.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vodka.android.core.model.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LibraryRepository(application)

    private val mutableState = MutableStateFlow<UiState<List<LibraryFolder>>>(UiState.Loading)
    val state: StateFlow<UiState<List<LibraryFolder>>> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            mutableState.value = UiState.Loading
            try {
                val folders = withContext(Dispatchers.IO) {
                    repository.savedUris().map { repository.describe(it) }
                }
                mutableState.value = if (folders.isEmpty()) UiState.Empty else UiState.Success(folders)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = UiState.Error(e.message)
            }
        }
    }

    fun addFolder(uri: Uri) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.add(uri) }
            load()
        }
    }

    fun removeFolder(uri: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.remove(uri) }
            load()
        }
    }
}
