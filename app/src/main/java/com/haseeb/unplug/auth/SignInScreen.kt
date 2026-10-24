package com.haseeb.unplug.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.haseeb.unplug.R
import com.haseeb.unplug.core.ui.ErrorState
import com.haseeb.unplug.core.ui.SkeletonList
import com.haseeb.unplug.core.ui.UiState

@Composable
fun SignInScreen(state: UiState<AuthScreenState>, viewModel: AuthViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    when (state) {
        UiState.Loading -> SkeletonList(modifier = modifier.fillMaxSize().padding(24.dp))
        is UiState.Error -> Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            ErrorState(state.message, viewModel::retry, Modifier.fillMaxWidth())
            TextButton(onClick = viewModel::editAfterError, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.edit_details)) }
        }
        UiState.Empty -> Unit
        is UiState.Content -> {
            val data = state.data
            Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(24.dp))
                if (data.needsUsername) {
                    Text(stringResource(R.string.choose_username), style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(stringResource(R.string.username)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it.take(40) }, label = { Text(stringResource(R.string.display_name)) }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { viewModel.reserveUsername(username, displayName) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.continue_label)) }
                } else {
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(stringResource(R.string.email)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(stringResource(R.string.password)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { if (data.isSignUp) viewModel.signUp(email, password) else viewModel.signIn(email, password) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (data.isSignUp) stringResource(R.string.sign_up) else stringResource(R.string.sign_in))
                    }
                    val activity = context as? android.app.Activity
                    Button(onClick = { if (activity != null) viewModel.signInWithGoogle(activity) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.continue_with_google)) }
                    TextButton(onClick = { viewModel.setSignUp(!data.isSignUp) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (data.isSignUp) stringResource(R.string.have_account) else stringResource(R.string.need_account))
                    }
                }
            }
        }
    }
}
