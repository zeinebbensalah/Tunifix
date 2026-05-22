package com.tunifix.app.presentation.report

import android.net.Uri
import com.tunifix.app.data.model.IncidentType
import com.tunifix.app.data.model.Severity

data class ReviewReportData(
    val photoUri: Uri,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val detectedType: IncidentType,
    val suggestedSeverity: Severity,
    val suggestedDescription: String,
    val aiConfidence: Float
)
