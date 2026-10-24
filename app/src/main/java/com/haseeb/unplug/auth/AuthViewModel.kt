package com.haseeb.unplug.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.haseeb.unplug.core.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthScreenState(
    val isSignUp: Boolean = false,
    val needsUsername: Boolean = false,
    val authenticated: Boolean = false,
    val user: FirebaseUser? = null,
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<AuthScreenState>>(UiState.Content(AuthScreenState()))
    val state: StateFlow<UiState<AuthScreenState>> = _state.asStateFlow()
    private var retryAction: (suspend () -> Unit)? = null
    private var formBeforeError: AuthScreenState? = null

    init {
        repository.currentUser?.let { user ->
            viewModelScope.launch {
                _state.value = UiState.Loading
                repository.hasProfile(user.uid).fold(
                    onSuccess = { exists -> _state.value = UiState.Content(AuthScreenState(needsUsername = !exists, authenticated = exists, user = user)) },
                    onFailure = { _state.value = UiState.Error(it.message ?: "Could not load your account") },
                )
            }
        }
    }

    fun setSignUp(enabled: Boolean) = update { it.copy(isSignUp = enabled) }

    fun signUp(email: String, password: String) = execute { repository.signUp(email, password) }
    fun signIn(email: String, password: String) = execute { repository.signIn(email, password) }
    fun signInWithGoogle(activity: Activity) = execute { repository.signInWithGoogle(activity) }

    fun reserveUsername(username: String, displayName: String) {
        formBeforeError = (_state.value as? UiState.Content)?.data?.copy(needsUsername = true) ?: formBeforeError
        retryAction = { reserveUsername(username, displayName) }
        viewModelScope.launch {
            _state.value = UiState.Loading
            repository.reserveUsername(username, displayName).fold(
                onSuccess = { _state.value = UiState.Content(AuthScreenState(authenticated = true, user = repository.currentUser)) },
                onFailure = { _state.value = UiState.Error(it.message ?: "Could not save username") },
            )
        }
    }

    fun retry() {
        val action = retryAction ?: return
        viewModelScope.launch { action() }
    }

    fun editAfterError() {
        formBeforeError?.let { _state.value = UiState.Content(it) }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _state.value = UiState.Content(AuthScreenState())
        }
    }

    private fun execute(action: suspend () -> Result<Boolean>) {
        val previous = (_state.value as? UiState.Content)?.data ?: formBeforeError ?: AuthScreenState()
        formBeforeError = previous
        retryAction = { execute(action) }
        viewModelScope.launch {
            _state.value = UiState.Loading
            action().fold(
                onSuccess = { hasProfile ->
                    _state.value = UiState.Content(previous.copy(needsUsername = !hasProfile, authenticated = hasProfile, user = repository.currentUser))
                },
                onFailure = { _state.value = UiState.Error(it.message ?: "Sign-in failed. Please try again.") },
            )
        }
    }

    private inline fun update(transform: (AuthScreenState) -> AuthScreenState) {
        val content = _state.value as? UiState.Content ?: return
        _state.value = UiState.Content(transform(content.data))
    }
}
