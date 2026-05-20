package com.tunifix.app.presentation.auth

import androidx.lifecycle.viewModelScope
import com.tunifix.app.data.repository.AuthRepository
import com.tunifix.app.presentation.common.BaseViewModel
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : BaseViewModel() {

    fun loginEmail(email: String, password: String) = viewModelScope.launch {
        setLoading()
        repo.loginEmail(email, password)
            .onSuccess { setSuccess() }
            .onFailure { setError(it.message ?: "Login failed") }
    }

    fun registerEmail(email: String, password: String) = viewModelScope.launch {
        setLoading()
        repo.registerEmail(email, password)
            .onSuccess { setSuccess() }
            .onFailure { setError(it.message ?: "Registration failed") }
    }

    fun loginGoogle(idToken: String) = viewModelScope.launch {
        setLoading()
        repo.loginGoogle(idToken)
            .onSuccess { setSuccess() }
            .onFailure { setError(it.message ?: "Google login failed") }
    }

    fun loginAnonymous() = viewModelScope.launch {
        setLoading()
        repo.loginAnonymous()
            .onSuccess { setSuccess() }
            .onFailure { setError(it.message ?: "Anonymous login failed") }
    }

    fun resetPassword(email: String) = viewModelScope.launch {
        setLoading()
        repo.resetPassword(email)
            .onSuccess { setSuccess() }
            .onFailure { setError(it.message ?: "Reset failed") }
    }

    fun logout() = repo.logout()
}