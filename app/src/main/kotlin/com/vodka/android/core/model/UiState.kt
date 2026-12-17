package com.vodka.android.core.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    data object Empty : UiState<Nothing>

    data class Error(val detail: String?) : UiState<Nothing>

    data class Success<out T>(val data: T) : UiState<T>
}
