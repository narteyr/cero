package com.crunchy.cero.ui.screens.auth

import com.crunchy.cero.ui.components.withHaptic
import com.crunchy.cero.ui.components.CeroHaptic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.crunchy.cero.R



@Composable
fun AuthenticationScreen(
    modifier: Modifier,
    viewModel: AuthenticationScreenViewModel = hiltViewModel()
) {
    var userName by rememberSaveable {mutableStateOf("")}
    val passwordState = rememberTextFieldState()
    var userEmail by rememberSaveable {mutableStateOf("")}

    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = userEmail,
                onValueChange = { userEmail = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = userName,
                onValueChange = { userName = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedSecureTextField(
                state = passwordState,
                label = { Text("Password") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = withHaptic(CeroHaptic.Confirm) { viewModel.signUp(userEmail, userName, passwordState.text.toString()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign up")
            }
            OutlinedButton(
                onClick = withHaptic(CeroHaptic.Confirm) { viewModel.signIn(userEmail, passwordState.text.toString()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign in")
            }

            when (val state = viewModel.authenticationUiState) {
                AuthenticationUiState.Init -> {}
                is AuthenticationUiState.Success -> Text(stringResource(state.messageRes))
                is AuthenticationUiState.Error -> Text(stringResource(state.messageRes))
            }
        }
    }
}
