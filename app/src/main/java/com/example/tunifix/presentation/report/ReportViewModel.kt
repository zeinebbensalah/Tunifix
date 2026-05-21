package com.tunifix.app.presentation.report

import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.tunifix.app.data.model.Incident
import com.tunifix.app.data.model.IncidentType
import com.tunifix.app.data.model.Severity
import com.tunifix.app.data.repository.IncidentRepository
import com.tunifix.app.presentation.common.BaseViewModel
import com.tunifix.app.util.LocationHelper
import kotlinx.coroutines.launch

class ReportViewModel(
    private val repo: IncidentRepository = IncidentRepository()
) : BaseViewModel() {

    // ─────────────────────────────────────────────
    // NORMAL REPORT (SAFE VERSION)
    // ─────────────────────────────────────────────
    fun submit(incident: Incident, photoUri: Uri) = viewModelScope.launch {
        setLoading()

        try {
            val safeIncident = incident.copy(
                latitude = incident.latitude,
                longitude = incident.longitude
            )

            repo.uploadReport(safeIncident, photoUri)
                .onSuccess { setSuccess() }
                .onFailure { setError(it.message ?: "Upload failed") }

        } catch (e: Exception) {
            setError(e.message ?: "Unexpected error")
        }
    }

    // ─────────────────────────────────────────────
    // SOS REPORT (GOOD - KEEP THIS)
    // ─────────────────────────────────────────────
    fun sendSosReport(context: Context) = viewModelScope.launch {
        setLoading()

        try {
            val location = LocationHelper(context).getCurrentLocation()
            val uid = Firebase.auth.currentUser?.uid ?: return@launch

            val incident = Incident(
                type = IncidentType.OTHER,
                severity = Severity.HIGH,
                description = "[SOS] Emergency report",
                latitude = location?.latitude ?: 0.0,
                longitude = location?.longitude ?: 0.0,
                reportedBy = uid
            )

            repo.uploadReport(incident, Uri.EMPTY)
                .onSuccess { setSuccess() }
                .onFailure { setError(it.message ?: "SOS failed") }

        } catch (e: Exception) {
            setError(e.message ?: "SOS error")
        }
    }
}