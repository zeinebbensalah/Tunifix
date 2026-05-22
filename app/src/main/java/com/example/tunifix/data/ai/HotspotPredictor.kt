package com.tunifix.app.data.ai

import kotlin.math.*

data class HotspotPrediction(
    val latitude: Double,
    val longitude: Double,
    val riskScore: Float,
    val incidentCount: Int,
    val lastIncidentTime: Long,
    val predominantType: String,
    val radius: Double = 0.5  // km
)

data class IncidentStats(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val type: String,
    val severity: String
)

/**
 * HotspotPredictor uses historical incident data to:
 * 1. Identify high-risk geographic areas
 * 2. Predict future incident hotspots
 * 3. Recommend resource deployment for authorities
 */
class HotspotPredictor {

    /**
     * Predict hotspots from historical incidents
     * Algorithm:
     * - Cluster incidents by proximity (0.5km radius)
     * - Score each cluster by frequency and recency
     * - Return top hotspots with risk assessment
     */
    fun predictHotspots(
        incidents: List<IncidentStats>,
        clusterRadiusKm: Double = 0.5,
        topN: Int = 10,
        hoursWindow: Int = 72  // Only consider incidents in last 3 days
    ): List<HotspotPrediction> {

        if (incidents.isEmpty()) return emptyList()

        // Filter recent incidents
        val cutoffTime = System.currentTimeMillis() - (hoursWindow * 60 * 60 * 1000)
        val recentIncidents = incidents.filter { it.timestamp > cutoffTime }

        if (recentIncidents.isEmpty()) return emptyList()

        // Cluster incidents by proximity
        val clusters = clusterIncidents(recentIncidents, clusterRadiusKm)

        // Score and sort clusters
        val hotspots = clusters
            .map { cluster ->
                scoreCluster(
                    cluster = cluster,
                    allIncidents = recentIncidents,
                    currentTime = System.currentTimeMillis()
                )
            }
            .sortedByDescending { it.riskScore }
            .take(topN)

        return hotspots
    }

    /**
     * Cluster incidents by geographic proximity
     */
    private fun clusterIncidents(
        incidents: List<IncidentStats>,
        radiusKm: Double
    ): List<List<IncidentStats>> {

        val clusters = mutableListOf<List<IncidentStats>>()
        val processed = mutableSetOf<String>()

        for (incident in incidents) {
            if (incident.id in processed) continue

            val cluster = mutableListOf(incident)
            processed.add(incident.id)

            // Find all incidents within radius
            for (other in incidents) {
                if (other.id in processed) continue

                val distance = calculateDistance(
                    incident.latitude, incident.longitude,
                    other.latitude, other.longitude
                )

                if (distance <= radiusKm) {
                    cluster.add(other)
                    processed.add(other.id)
                }
            }

            clusters.add(cluster)
        }

        return clusters
    }

    /**
     * Score a cluster based on:
     * - Frequency (more incidents = higher score)
     * - Recency (recent incidents = higher score)
     * - Severity (high severity = higher score)
     */
    private fun scoreCluster(
        cluster: List<IncidentStats>,
        allIncidents: List<IncidentStats>,
        currentTime: Long
    ): HotspotPrediction {

        val centerLat = cluster.map { it.latitude }.average()
        val centerLon = cluster.map { it.longitude }.average()
        val incidentCount = cluster.size

        // Frequency score: 0-30 points
        val frequencyScore = minOf(incidentCount.toFloat() * 3f, 30f)

        // Recency score: 0-30 points
        val avgAge = cluster.map { currentTime - it.timestamp }.average()
        val hoursOld = avgAge / (1000 * 60 * 60)
        val recencyScore = maxOf(30f - (hoursOld / 2.4f).toFloat(), 0f)  // Decays over 3 days

        // Severity score: 0-20 points
        val severityScore = cluster.count { it.severity.uppercase() == "HIGH" }.toFloat() * 5f

        // Incident type concentration: 0-20 points
        val typeDistribution = cluster.groupingBy { it.type }.eachCount()
        val dominantTypeCount = typeDistribution.maxOf { it.value }
        val typeConcentration = (dominantTypeCount.toFloat() / cluster.size) * 20f

        val totalScore = frequencyScore + recencyScore + severityScore + typeConcentration
        val normalizedScore = minOf(totalScore / 100f, 1.0f)

        val lastIncidentTime = cluster.maxOf { it.timestamp }
        val predominantType = typeDistribution.maxByOrNull { it.value }?.key ?: "OTHER"

        return HotspotPrediction(
            latitude = centerLat,
            longitude = centerLon,
            riskScore = normalizedScore,
            incidentCount = incidentCount,
            lastIncidentTime = lastIncidentTime,
            predominantType = predominantType,
            radius = 0.5
        )
    }

    /**
     * Predict incidents for next N hours based on historical patterns
     */
    fun predictNextIncidents(
        incidents: List<IncidentStats>,
        hoursAhead: Int = 24,
        minClusterSize: Int = 3
    ): List<HotspotPrediction> {

        // Get hotspots from last 30 days
        val cutoffTime = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000)
        val monthlyIncidents = incidents.filter { it.timestamp > cutoffTime }

        if (monthlyIncidents.isEmpty()) return emptyList()

        val clusters = clusterIncidents(monthlyIncidents, 0.5)
        
        // Filter clusters with minimum size for reliable prediction
        val reliableClusters = clusters.filter { it.size >= minClusterSize }

        // Score based on recurrence pattern
        val predictions = reliableClusters
            .map { cluster ->
                val centerLat = cluster.map { it.latitude }.average()
                val centerLon = cluster.map { it.longitude }.average()

                // Calculate recurrence frequency
                val recurrenceDays = calculateRecurrenceFrequency(cluster)
                val daysUntilNextExpected = recurrenceDays.coerceIn(1, 7)

                // If expected within prediction window, return as prediction
                if (daysUntilNextExpected <= hoursAhead / 24.0) {
                    HotspotPrediction(
                        latitude = centerLat,
                        longitude = centerLon,
                        riskScore = (recurrenceDays / 7f).coerceIn(0f, 1f),
                        incidentCount = cluster.size,
                        lastIncidentTime = cluster.maxOf { it.timestamp },
                        predominantType = cluster.groupingBy { it.type }
                            .eachCount()
                            .maxByOrNull { it.value }?.key ?: "OTHER"
                    )
                } else {
                    null
                }
            }
            .filterNotNull()
            .sortedByDescending { it.riskScore }

        return predictions
    }

    /**
     * Calculate average recurrence frequency (in days)
     * Looks at time gaps between incidents
     */
    private fun calculateRecurrenceFrequency(incidents: List<IncidentStats>): Int {
        if (incidents.size < 2) return 7  // Default to weekly

        val sortedByTime = incidents.sortedByDescending { it.timestamp }
        val timeDiffs = mutableListOf<Long>()

        for (i in 0 until sortedByTime.size - 1) {
            val diff = sortedByTime[i].timestamp - sortedByTime[i + 1].timestamp
            timeDiffs.add(diff)
        }

        val avgDiffMs = timeDiffs.average()
        val avgDays = (avgDiffMs / (1000 * 60 * 60 * 24)).toInt()

        return avgDays.coerceIn(1, 30)
    }

    /**
     * Recommend resource deployment for authorities
     * Based on hotspot predictions
     */
    fun recommendResourceDeployment(
        hotspots: List<HotspotPrediction>,
        availableResources: Int = 10
    ): List<ResourceRecommendation> {

        return hotspots
            .take(availableResources)
            .mapIndexed { index, hotspot ->
                ResourceRecommendation(
                    priority = index + 1,
                    latitude = hotspot.latitude,
                    longitude = hotspot.longitude,
                    riskLevel = when {
                        hotspot.riskScore > 0.8f -> "CRITICAL"
                        hotspot.riskScore > 0.6f -> "HIGH"
                        hotspot.riskScore > 0.4f -> "MEDIUM"
                        else -> "LOW"
                    },
                    resourceCount = when {
                        hotspot.riskScore > 0.8f -> 3
                        hotspot.riskScore > 0.6f -> 2
                        else -> 1
                    },
                    estimatedIncidentsPerDay = (hotspot.incidentCount.toFloat() / 3f).toInt(),
                    recommendedIncidentTypes = listOf(hotspot.predominantType)
                )
            }
    }

    /**
     * Calculate distance between two coordinates in kilometers
     */
    private fun calculateDistance(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val R = 6371 // Earth's radius in kilometers
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return R * c
    }
}

data class ResourceRecommendation(
    val priority: Int,
    val latitude: Double,
    val longitude: Double,
    val riskLevel: String,
    val resourceCount: Int,
    val estimatedIncidentsPerDay: Int,
    val recommendedIncidentTypes: List<String>
)
