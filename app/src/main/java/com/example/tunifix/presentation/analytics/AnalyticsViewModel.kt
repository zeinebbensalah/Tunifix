package com.tunifix.app.presentation.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunifix.app.data.ai.HotspotPrediction
import com.tunifix.app.data.ai.HotspotPredictor
import com.tunifix.app.data.ai.IncidentStats
import com.tunifix.app.data.ai.ResourceRecommendation
import com.tunifix.app.data.repository.IncidentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AnalyticsUiState(
    val isLoading: Boolean = false,
    val hotspots: List<HotspotPrediction> = emptyList(),
    val predictions: List<HotspotPrediction> = emptyList(),
    val recommendations: List<ResourceRecommendation> = emptyList(),
    val error: String? = null
)

class AnalyticsViewModel(
    private val repo: IncidentRepository = IncidentRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState

    private val hotspotPredictor = HotspotPredictor()

    fun loadHotspotAnalytics() = viewModelScope.launch {
        try {
            _uiState.value = _uiState.value.copy(isLoading = true)

            // Get all incidents
            val incidents = repo.getIncidents().getOrNull() ?: emptyList()

            // Convert to IncidentStats for analysis
            val incidentStats = incidents.map { incident ->
                IncidentStats(
                    id = incident.id,
                    latitude = incident.latitude,
                    longitude = incident.longitude,
                    timestamp = incident.timestamp.toDate().time,
                    type = incident.type.name,
                    severity = incident.severity.name
                )
            }

            // Predict hotspots
            val hotspots = hotspotPredictor.predictHotspots(
                incidentStats,
                clusterRadiusKm = 0.5,
                topN = 10,
                hoursWindow = 72
            )

            // Predict future incidents
            val predictions = hotspotPredictor.predictNextIncidents(
                incidentStats,
                hoursAhead = 24,
                minClusterSize = 3
            )

            // Generate resource recommendations
            val recommendations = hotspotPredictor.recommendResourceDeployment(
                hotspots,
                availableResources = 10
            )

            _uiState.value = AnalyticsUiState(
                isLoading = false,
                hotspots = hotspots,
                predictions = predictions,
                recommendations = recommendations,
                error = null
            )

        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = e.message ?: "Failed to load analytics"
            )
        }
    }

    fun refreshHotspots() {
        loadHotspotAnalytics()
    }

    fun getHotspotDetails(hotspot: HotspotPrediction): String {
        return """
            Location: ${hotspot.latitude}, ${hotspot.longitude}
            Risk Score: ${(hotspot.riskScore * 100).toInt()}%
            Incident Count: ${hotspot.incidentCount}
            Predominant Type: ${hotspot.predominantType}
            Radius: ${hotspot.radius}km
        """.trimIndent()
    }
}
