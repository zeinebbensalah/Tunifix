package com.tunifix.app.presentation.report

import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.tunifix.app.data.ai.DuplicateCheckData
import com.tunifix.app.data.ai.DuplicateDetector
import com.tunifix.app.data.ai.FraudDetector
import com.tunifix.app.data.ai.ImageAnalyzer
import com.tunifix.app.data.model.Incident
import com.tunifix.app.data.model.IncidentStatus
import com.tunifix.app.data.model.IncidentType
import com.tunifix.app.data.model.Severity
import com.tunifix.app.data.repository.IncidentRepository
import com.tunifix.app.presentation.common.BaseViewModel
import com.tunifix.app.util.LocationHelper
import com.tunifix.app.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ReportViewModel(
    private val repo: IncidentRepository = IncidentRepository(),
    private val fraudDetector: FraudDetector = FraudDetector(),
    private val duplicateDetector: DuplicateDetector = DuplicateDetector()
) : BaseViewModel() {

    private val _reviewData = MutableStateFlow<ReviewReportData?>(null)
    val reviewData: StateFlow<ReviewReportData?> = _reviewData

    // ─────────────────────────────────────────────
    // ANALYZE PHOTO & PREPARE REVIEW
    // ─────────────────────────────────────────────
    fun analyzePhotoForReview(
        photoUri: Uri,
        latitude: Double,
        longitude: Double,
        context: Context
    ) = viewModelScope.launch {
        setLoading()
        try {
            // Ensure we have proper permissions for the URI
            android.util.Log.d("ReportViewModel", "=== ANALYSIS STARTED ===")
            android.util.Log.d("ReportViewModel", "Photo URI: $photoUri")
            android.util.Log.d("ReportViewModel", "Location: $latitude, $longitude")
            
            val imageAnalyzer = ImageAnalyzer(context)
            android.util.Log.d("ReportViewModel", "ImageAnalyzer created, starting analysis...")
            
            val analysis = imageAnalyzer.analyzeImage(photoUri)

            if (analysis != null) {
                android.util.Log.d("ReportViewModel", "✅ Analysis successful!")
                android.util.Log.d("ReportViewModel", "   Type: ${analysis.detectedType}")
                android.util.Log.d("ReportViewModel", "   Severity: ${analysis.suggestedSeverity}")
                android.util.Log.d("ReportViewModel", "   Confidence: ${analysis.confidence}")
                
                val reviewData = ReviewReportData(
                    photoUri = photoUri,
                    latitude = latitude,
                    longitude = longitude,
                    timestamp = System.currentTimeMillis(),
                    detectedType = analysis.detectedType,
                    suggestedSeverity = analysis.suggestedSeverity,
                    suggestedDescription = analysis.suggestedDescription,
                    aiConfidence = analysis.confidence
                )
                android.util.Log.d("ReportViewModel", "ReviewData created: lat=$latitude, lng=$longitude")
                
                _reviewData.value = reviewData
                // ✅ FIX: Don't call setSuccess() here - that triggers navigation
                // Only set Idle state to allow ReviewScreen to display
                setIdle()
                android.util.Log.d("ReportViewModel", "=== ANALYSIS COMPLETE ===")
            } else {
                android.util.Log.e("ReportViewModel", "❌ Analysis returned NULL")
                setError("Failed to analyze image - invalid URI or image loading failed")
                android.util.Log.e("ReportViewModel", "Analysis returned null for URI: $photoUri")
            }
        } catch (e: Exception) {
            val errorMsg = e.message ?: "Analysis error"
            android.util.Log.e("ReportViewModel", "❌ EXCEPTION: $errorMsg", e)
            setError(errorMsg)
            android.util.Log.e("ReportViewModel", "Analysis exception: $errorMsg", e)
        }
    }

    // ─────────────────────────────────────────────
    // SUBMIT FROM REVIEW SCREEN
    // ─────────────────────────────────────────────
    fun submitFromReview(
        photoUri: Uri,
        type: IncidentType,
        severity: Severity,
        description: String,
        latitude: Double,
        longitude: Double,
        context: Context
    ) = viewModelScope.launch {
        setLoading()

        try {
            val uid = Firebase.auth.currentUser?.uid ?: run {
                setError("User not authenticated")
                return@launch
            }

            val incident = Incident(
                type = type,
                severity = severity,
                description = description,
                reportedBy = uid,
                latitude = latitude,
                longitude = longitude
            )

            // ── STEP 1: Image Analysis ──
            val imageAnalyzer = ImageAnalyzer(context)
            val imageAnalysis = imageAnalyzer.analyzeImage(photoUri)
            val aiConfidence = imageAnalysis?.confidence ?: 0.5f
            val aiDetectedType = imageAnalysis?.detectedType?.name ?: type.name

            // ── STEP 2: Duplicate Detection ──
            val recentIncidents = repo.getRecentIncidents(30).getOrNull() ?: emptyList()
            val duplicateCheckData = recentIncidents.map {
                DuplicateCheckData(
                    id = it.id,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    timestamp = it.timestamp.toDate().time,
                    imageHash = duplicateDetector.generateImageHash(null)
                )
            }

            val duplicateResult = duplicateDetector.checkDuplicate(
                newLatitude = latitude,
                newLongitude = longitude,
                newTimestamp = System.currentTimeMillis(),
                newImageHash = "",
                recentIncidents = duplicateCheckData
            )

            // ── STEP 3: Fraud Detection ──
            val userReports = repo.getUserRecentReports(uid, 60).getOrNull() ?: emptyList()
            val lastReportTime = userReports.firstOrNull()?.timestamp?.toDate()?.time ?: System.currentTimeMillis()
            val minutesSinceLastReport = ((System.currentTimeMillis() - lastReportTime) / 60000).toInt()

            val fraudResult = fraudDetector.detectFraud(
                description = description,
                userHistoryCount = repo.getUserReportCount(uid).getOrNull() ?: 0,
                minutesSinceLastReport = minutesSinceLastReport,
                userCreatedAgo = 86400000,
                latitude = latitude,
                longitude = longitude,
                previousLocations = userReports.map { it.latitude to it.longitude }
            )

            // ── STEP 4: Build Final Incident ──
            val finalIncident = incident.copy(
                aiConfidence = aiConfidence,
                aiDetectedType = aiDetectedType,
                fraudScore = fraudResult.fraudScore,
                isDuplicate = duplicateResult.isDuplicate,
                duplicateOfId = duplicateResult.duplicateId,
                duplicateSimilarity = duplicateResult.similarity,
                status = if (fraudResult.fraudScore > 70) IncidentStatus.FLAGGED else IncidentStatus.PENDING
            )

            // ── STEP 5: Upload ──
            repo.uploadReport(finalIncident, photoUri)
                .onSuccess { docId ->
                    repo.updateAIFields(
                        docId,
                        aiConfidence,
                        aiDetectedType,
                        fraudResult.fraudScore,
                        duplicateResult.isDuplicate,
                        duplicateResult.duplicateId,
                        duplicateResult.similarity
                    )
                    _reviewData.value = null  // Clear review data
                    setSuccess()
                }
                .onFailure { setError(it.message ?: "Upload failed") }

        } catch (e: Exception) {
            setError(e.message ?: "Unexpected error")
        }
    }

    // ─────────────────────────────────────────────
    // SOS REPORT
    // ─────────────────────────────────────────────
    fun sendSosReport(context: Context) = viewModelScope.launch {
        setLoading()

        try {
            val uid = Firebase.auth.currentUser?.uid ?: run {
                setError("User not authenticated")
                return@launch
            }

            // Check location permission
            if (!PermissionHelper.hasLocationPermission(context)) {
                setError("Location permission required for SOS report")
                return@launch
            }

            val location = LocationHelper(context).getCurrentLocation()
            
            val incident = Incident(
                type = IncidentType.OTHER,
                severity = Severity.HIGH,
                description = "[SOS] Emergency report",
                latitude = location?.latitude ?: 0.0,
                longitude = location?.longitude ?: 0.0,
                reportedBy = uid,
                isSos = true,
                status = IncidentStatus.PENDING
            )

            repo.uploadReport(incident, Uri.EMPTY)
                .onSuccess { setSuccess() }
                .onFailure { setError(it.message ?: "SOS failed") }

        } catch (e: Exception) {
            setError(e.message ?: "SOS error")
        }
    }
}