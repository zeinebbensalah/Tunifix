package com.tunifix.app.presentation.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tunifix.app.data.remote.FirestoreService
import com.tunifix.app.data.model.TunifixUser
import com.tunifix.app.data.model.UserRole
import com.tunifix.app.presentation.common.UiState

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel = viewModel(),
    onSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {

    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val state by viewModel.uiState.collectAsState()

    if (state is UiState.Success) {
        LaunchedEffect(Unit) { onSuccess() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text("Create Account", style = MaterialTheme.typography.headlineLarge)

        Spacer(modifier = Modifier.height(24.dp))

        // NAME
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // EMAIL
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // PASSWORD
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // CONFIRM PASSWORD
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {

                if (password != confirmPassword) return@Button
                if (displayName.isBlank()) return@Button

                viewModel.registerEmail(email, password) { uid ->

                    val user = TunifixUser(
                        uid = uid,
                        displayName = displayName,
                        email = email,
                        points = 0,
                        reportCount = 0,
                        role = UserRole.CITIZEN,
                        watchedAreas = emptyList(),
                        fcmToken = ""
                    )

                    FirestoreService.db
                        .collection("users")
                        .document(uid)
                        .set(user)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = state !is UiState.Loading
        ) {
            Text("Register")
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onNavigateToLogin) {
            Text("Already have an account? Login")
        }

        if (state is UiState.Error) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = (state as UiState.Error).message,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (state is UiState.Loading) {
            Spacer(modifier = Modifier.height(8.dp))
            CircularProgressIndicator()
        }
    }
}