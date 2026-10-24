package com.haseeb.unplug.auth

import android.app.Activity
import com.google.firebase.auth.FirebaseUser
import com.haseeb.unplug.core.ui.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeAuthRepository
    private lateinit var viewModel: AuthViewModel

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeAuthRepository()
        viewModel = AuthViewModel(repository)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun signUpSuccessRequiresUsername() = runTest(dispatcher) {
        viewModel.signUp("a@example.com", "password")
        advanceUntilIdle()
        val content = viewModel.state.value as UiState.Content
        assertTrue(content.data.needsUsername)
        assertFalse(content.data.authenticated)
    }

    @Test fun signInSuccessWithProfileAuthenticates() = runTest(dispatcher) {
        repository.signInResult = Result.success(true)
        viewModel.signIn("a@example.com", "password")
        advanceUntilIdle()
        assertTrue((viewModel.state.value as UiState.Content).data.authenticated)
    }

    @Test fun errorRetryMovesToContent() = runTest(dispatcher) {
        repository.signInResult = Result.failure(IllegalStateException("Try again"))
        viewModel.signIn("a@example.com", "password")
        advanceUntilIdle()
        assertEquals(UiState.Error("Try again"), viewModel.state.value)

        repository.signInResult = Result.success(false)
        viewModel.retry()
        advanceUntilIdle()
        val content = viewModel.state.value as UiState.Content
        assertTrue(content.data.needsUsername)
        assertFalse(content.data.authenticated)
    }

    @Test fun takenUsernameShowsErrorAndCanReturnToPicker() = runTest(dispatcher) {
        repository.signUp("a@example.com", "password")
        advanceUntilIdle()
        repository.reserveResult = Result.failure(UsernameTakenException())
        viewModel.reserveUsername("taken", "Name")
        advanceUntilIdle()
        assertEquals(UiState.Error("That username is already taken"), viewModel.state.value)
        viewModel.editAfterError()
        assertTrue((viewModel.state.value as UiState.Content).data.needsUsername)
    }

    private class FakeAuthRepository : AuthRepository {
        override val currentUser: FirebaseUser? = null
        override val authState: Flow<FirebaseUser?> = emptyFlow()
        var signInResult: Result<Boolean> = Result.success(true)
        var reserveResult: Result<Unit> = Result.success(Unit)
        override suspend fun signUp(email: String, password: String) = Result.success(false)
        override suspend fun signIn(email: String, password: String) = signInResult
        override suspend fun signInWithGoogle(activity: Activity) = Result.success(false)
        override suspend fun signOut() = Result.success(Unit)
        override suspend fun hasProfile(uid: String) = Result.success(false)
        override suspend fun reserveUsername(username: String, displayName: String) = reserveResult
    }
}
