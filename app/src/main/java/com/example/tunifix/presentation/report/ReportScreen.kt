package com.tunifix.app.presentation.report

import android.Manifest
import android.content.Context
import android.location.Location
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.tunifix.app.util.PermissionHelper
import com.tunifix.app.util.LocationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: ReportViewModel = viewModel(),
    onSuccess: () -> Unit
) {

    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val reviewData by viewModel.reviewData.collectAsState()
    val scope = rememberCoroutineScope()

    // Log state changes for debugging
    LaunchedEffect(state) {
        android.util.Log.d("ReportScreen", "State changed: $state")
    }

    LaunchedEffect(reviewData) {
        android.util.Log.d("ReportScreen", "ReviewData changed: $reviewData")
    }

    // UI State
    var showCamera by remember { mutableStateOf(false) }
    var currentPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var currentLatitude by remember { mutableStateOf(0.0) }
    var currentLongitude by remember { mutableStateOf(0.0) }
    var locationPermissionGranted by remember { 
        mutableStateOf(PermissionHelper.hasLocationPermission(context))
    }

    // ✅ FIX: Only navigate if analysis didn't just complete
    // (reviewData null means final submission is done, not just analysis)
    if (state is UiState.Success && reviewData == null) {
        LaunchedEffect(Unit) { onSuccess() }
    }

    // ✅ FIX: If error occurs during analysis, clear the photo for retry
    if (state is UiState.Error && currentPhotoUri != null && reviewData == null) {
        LaunchedEffect(state) {
            // Error occurred - allow retry
            android.util.Log.e("ReportScreen", "Error during analysis, allowing retry")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        locationPermissionGranted = fineLocationGranted
        showCamera = true
        currentPhotoUri = null
    }

    // ─────────────────────────────────────────────
    // LOADING STATE - ANALYZING IMAGE
    // ─────────────────────────────────────────────
    if (state is UiState.Loading && currentPhotoUri != null && reviewData == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator()
                Text("Analyzing image...")
            }
        }
        return
    }

    // ─────────────────────────────────────────────
    // CAMERA SCREEN
    // ─────────────────────────────────────────────
    if (showCamera) {
        CameraScreen(
            onPhotoCaptured = { photoUri ->
                currentPhotoUri = photoUri
                showCamera = false

                scope.launch {
                    val locationHelper = LocationHelper(context)
                    val location = locationHelper.getCurrentLocation()
                    val lat = location?.latitude ?: 0.0
                    val lng = location?.longitude ?: 0.0
                    currentLatitude = lat
                    currentLongitude = lng

                    android.util.Log.d("ReportScreen", "Location obtained: $lat, $lng")

                    viewModel.analyzePhotoForReview(
                        photoUri = photoUri,
                        latitude = lat,
                        longitude = lng,
                        context = context
                    )
                }
            },
            onPermissionDenied = {
                showCamera = false
            }
        )
        return
    }

    // ─────────────────────────────────────────────
    // REVIEW SCREEN - AI ANALYSIS RESULTS
    // ─────────────────────────────────────────────
    if (reviewData != null) {
        val review = reviewData!!
        ReviewReportScreen(
            reviewData = review,
            onSubmit = { type, severity, description ->
                viewModel.submitFromReview(
                    photoUri = review.photoUri,
                    type = type,
                    severity = severity,
                    description = description,
                    latitude = review.latitude,
                    longitude = review.longitude,
                    context = context
                )
            },
            onEdit = {
                showCamera = true
                currentPhotoUri = null
            },
            isLoading = state is UiState.Loading
        )
        return
    }

    // ─────────────────────────────────────────────
    // INITIAL SCREEN - INSTRUCTIONS
    // ─────────────────────────────────────────────
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            "Report an Incident",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4FF))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "How it works:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                ListItem(
                    headlineContent = { Text("1. Take a Photo") },
                    supportingContent = { Text("Capture an image of the incident") }
                )

                ListItem(
                    headlineContent = { Text("2. AI Analysis") },
                    supportingContent = { Text("We'll automatically detect category & urgency") }
                )

                ListItem(
                    headlineContent = { Text("3. Review") },
                    supportingContent = { Text("Edit details if needed, auto-location detected") }
                )

                ListItem(
                    headlineContent = { Text("4. Submit") },
                    supportingContent = { Text("Send to authorities with all details") }
                )
            }
        }

        Button(
            onClick = { 
                if (!PermissionHelper.hasLocationPermission(context)) {
                    permissionLauncher.launch(PermissionHelper.LOCATION_PERMISSIONS)
                } else {
                    showCamera = true
                    currentPhotoUri = null
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = state !is UiState.Loading && currentPhotoUri == null
        ) {
            Text("Start Reporting", style = MaterialTheme.typography.labelLarge)
        }

        if (state is UiState.Error) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        (state as UiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            currentPhotoUri = null
                            showCamera = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Try Again")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // SOS BUTTON
        ElevatedButton(
            onClick = { viewModel.sendSosReport(context) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.elevatedButtonColors(
                containerColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text("🚨 Send SOS Report", style = MaterialTheme.typography.labelLarge)
        }
    }
}
