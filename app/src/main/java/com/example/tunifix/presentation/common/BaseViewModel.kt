package com.tunifix.app.presentation.common

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

abstract class BaseViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    protected fun setLoading() {
        _uiState.value = UiState.Loading
    }

    protected fun setError(msg: String) {
        _uiState.value = UiState.Error(msg)
    }

    protected fun setSuccess() {
        _uiState.value = UiState.Success
    }

    protected fun setIdle() {
        _uiState.value = UiState.Idle
    }
}