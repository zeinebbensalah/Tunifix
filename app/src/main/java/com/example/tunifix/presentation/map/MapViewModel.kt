package com.tunifix.app.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunifix.app.data.model.Incident
import com.tunifix.app.data.repository.IncidentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MapViewModel(
    private val repo: IncidentRepository = IncidentRepository()
) : ViewModel() {

    private val _incidents = MutableStateFlow<List<Incident>>(emptyList())
    val incidents: StateFlow<List<Incident>> = _incidents

    init {
        loadIncidents()
    }

    fun loadIncidents() = viewModelScope.launch {
        repo.getIncidents()
            .onSuccess { _incidents.value = it }
    }
}