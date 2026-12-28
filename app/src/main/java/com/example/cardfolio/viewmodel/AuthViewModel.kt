package com.example.cardfolio.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cardfolio.R
import com.example.cardfolio.data.remote.ApiClient
import com.example.cardfolio.data.remote.ApiUser
import com.example.cardfolio.data.remote.TokenStore
import com.example.cardfolio.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = true,
    val initializing: Boolean = false,
    val authenticated: Boolean = false,
    val user: ApiUser? = null,
    @StringRes val error: Int? = null,
    @StringRes val message: Int? = null,
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val tokenStore = TokenStore(application)
    private val api = ApiClient.create(tokenStore)
    private val authRepository = AuthRepository(api, tokenStore)

    private val _state = MutableStateFlow(AuthUiState(initializing = true))
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        restoreSession()
    }

    private fun restoreSession() {
        viewModelScope.launch {
            if (!authRepository.isLoggedIn()) {
                _state.value = AuthUiState(loading = false)
                return@launch
            }
            try {
                val me = api.me().user
                _state.value = AuthUiState(loading = false, authenticated = true, user = me)
            } catch (_: Exception) {
                _state.value = AuthUiState(loading = false, error = R.string.restore_failed)
            }
        }
    }

    fun login(email: String, password: String) = authenticate {
        authRepository.login(email.trim(), password)
    }

    fun register(name: String, email: String, password: String) = authenticate {
        authRepository.register(name.trim(), email.trim(), password)
    }

    private fun authenticate(action: suspend () -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null)
            try {
                action()
                val user = api.me().user
                _state.value = AuthUiState(loading = false, authenticated = true, user = user)
            } catch (error: Exception) {
                _state.value =
                    _state.value.copy(
                        loading = false,
                        error =
                            when ((error as? retrofit2.HttpException)?.code()) {
                                401 -> R.string.invalid_login
                                409 -> R.string.email_taken
                                400 -> R.string.invalid_signup
                                else -> R.string.connection_failed
                            },
                    )
            }
        }
    }

    fun updateName(name: String) {
        if (name.trim().length !in 2..60) return
        if (_state.value.user == null) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null)
            try {
                val updated =
                    api.updateProfile(
                            com.example.cardfolio.data.remote.UpdateProfileRequest(name.trim())
                        )
                        .user
                _state.value =
                    _state.value.copy(
                        loading = false,
                        user = updated,
                        message = R.string.profile_updated,
                    )
            } catch (error: Exception) {
                _state.value = _state.value.copy(loading = false, error = R.string.update_failed)
            }
        }
    }

    fun logout() {
        _state.value = AuthUiState(initializing = true)
        viewModelScope.launch {
            try {
                authRepository.logout()
            } catch (_: Exception) {
                tokenStore.clear()
            }
            _state.value = AuthUiState(loading = false, authenticated = false)
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(error = null, message = null)
    }
}
