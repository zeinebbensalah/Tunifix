package com.tunifix.app.presentation.report

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.tunifix.app.data.model.*
import com.tunifix.app.presentation.common.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: ReportViewModel = viewModel(),
    onSuccess: () -> Unit
) {

    val context = LocalContext.current

    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(IncidentType.OTHER) }
    var selectedSeverity by remember { mutableStateOf(Severity.MEDIUM) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var showCamera by remember { mutableStateOf(false) }

    val state by viewModel.uiState.collectAsState()

    if (state is UiState.Success) {
        LaunchedEffect(Unit) { onSuccess() }
    }

    // ─────────────────────────────────────────────
    // LOCATION FUNCTION
    // ─────────────────────────────────────────────
    @SuppressLint("MissingPermission")
    fun getLocation(onResult: (Double, Double) -> Unit) {

        val fusedLocationClient =
            LocationServices.getFusedLocationProviderClient(context)

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    onResult(location.latitude, location.longitude)
                } else {
                    onResult(0.0, 0.0) // fallback
                }
            }
    }

    if (showCamera) {
        CameraScreen(onPhotoCaptured = {
            photoUri = it
            showCamera = false
        })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text("Report Incident", style = MaterialTheme.typography.headlineMedium)

        Spacer(Modifier.height(16.dp))

        // TYPE
        Text("Type", style = MaterialTheme.typography.labelLarge)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IncidentType.values().forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(type.name) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // SEVERITY
        Text("Severity", style = MaterialTheme.typography.labelLarge)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Severity.values().forEach { severity ->
                FilterChip(
                    selected = selectedSeverity == severity,
                    onClick = { selectedSeverity = severity },
                    label = { Text(severity.name) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // DESCRIPTION
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Spacer(Modifier.height(16.dp))

        // PHOTO
        OutlinedButton(
            onClick = { showCamera = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (photoUri != null) "Photo captured ✓" else "Take Photo")
        }

        Spacer(Modifier.height(24.dp))

        // SUBMIT BUTTON
        Button(
            onClick = {

                val uid = Firebase.auth.currentUser?.uid ?: return@Button
                val uri = photoUri ?: return@Button

                getLocation { lat, lng ->

                    val incident = Incident(
                        type = selectedType,
                        severity = selectedSeverity,
                        description = description,
                        reportedBy = uid,
                        latitude = lat,
                        longitude = lng
                    )

                    viewModel.submit(incident, uri)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = photoUri != null &&
                    description.isNotBlank() &&
                    state !is UiState.Loading
        ) {
            Text("Submit Report")
        }

        Spacer(Modifier.height(16.dp))

        // SOS BUTTON
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            FloatingActionButton(
                onClick = { viewModel.sendSosReport(context) },
                containerColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(72.dp)
            ) {
                Text("SOS", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // ERROR
        if (state is UiState.Error) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = (state as UiState.Error).message,
                color = MaterialTheme.colorScheme.error
            )
        }

        // LOADING
        if (state is UiState.Loading) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}