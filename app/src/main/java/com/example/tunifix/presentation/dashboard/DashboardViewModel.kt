package com.tunifix.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunifix.app.data.model.Incident
import com.tunifix.app.data.model.IncidentStatus
import com.tunifix.app.data.model.IncidentType
import com.tunifix.app.data.repository.IncidentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val repo: IncidentRepository = IncidentRepository()
) : ViewModel() {

    private val _incidents = MutableStateFlow<List<Incident>>(emptyList())
    val incidents: StateFlow<List<Incident>> = _incidents

    init { loadIncidents() }

    fun loadIncidents() = viewModelScope.launch {
        // Load with SOS priority sorting
        repo.getIncidentsSorted("sos").onSuccess { _incidents.value = it }
    }

    fun updateStatus(incidentId: String, status: IncidentStatus) = viewModelScope.launch {
        repo.updateStatus(incidentId, status).onSuccess { loadIncidents() }
    }

    fun filteredIncidents(type: IncidentType?, status: IncidentStatus?): List<Incident> {
        return _incidents.value.filter { incident ->
            (type == null || incident.type == type) &&
                    (status == null || incident.status == status)
        }
    }

    fun sortedIncidents(sortBy: String = "sos"): List<Incident> {
        return when (sortBy) {
            "sos" -> _incidents.value.sortedWith(
                compareBy<Incident> { !it.isSos }
                    .thenBy { it.fraudScore > 70 }
                    .thenBy { !it.isDuplicate }
            )
            "fraud" -> _incidents.value.sortedByDescending { it.fraudScore }
            "confidence" -> _incidents.value.sortedByDescending { it.aiConfidence }
            "newest" -> _incidents.value.sortedByDescending { it.timestamp.toDate().time }
            else -> _incidents.value
        }
    }
}