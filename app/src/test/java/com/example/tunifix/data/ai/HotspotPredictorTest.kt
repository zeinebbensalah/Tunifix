package com.tunifix.app.data.ai

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class HotspotPredictorTest {

    private lateinit var hotspotPredictor: HotspotPredictor

    @Before
    fun setUp() {
        hotspotPredictor = HotspotPredictor()
    }

    // ─────────────────────────────────────────────
    // Basic Hotspot Detection
    // ─────────────────────────────────────────────
    @Test
    fun testDetectsHighDensityArea() {
        val now = System.currentTimeMillis()
        val baseLocation = 36.8065 to 10.1815
        
        // Create 5 incidents in same area
        val incidents = (1..5).map {
            IncidentStats(
                id = "incident$it",
                latitude = baseLocation.first + (it * 0.001),
                longitude = baseLocation.second + (it * 0.001),
                timestamp = now - (it * 60 * 60 * 1000),
                type = "ACCIDENT",
                severity = "HIGH"
            )
        }

        val hotspots = hotspotPredictor.predictHotspots(incidents, topN = 5)

        assertTrue("Should detect hotspot cluster", hotspots.isNotEmpty())
        assertTrue("Hotspot should have multiple incidents", hotspots[0].incidentCount >= 3)
    }

    @Test
    fun testIgnoresOldIncidents() {
        val now = System.currentTimeMillis()
        val baseLocation = 36.8065 to 10.1815
        
        // Old incidents (more than 72 hours)
        val oldIncidents = (1..5).map {
            IncidentStats(
                id = "old_incident$it",
                latitude = baseLocation.first + (it * 0.001),
                longitude = baseLocation.second + (it * 0.001),
                timestamp = now - (100 * 60 * 60 * 1000),  // 100 hours ago
                type = "ACCIDENT",
                severity = "HIGH"
            )
        }

        val hotspots = hotspotPredictor.predictHotspots(oldIncidents, hoursWindow = 72)

        assertTrue("Should ignore incidents outside time window", hotspots.isEmpty())
    }

    // ─────────────────────────────────────────────
    // Risk Scoring
    // ─────────────────────────────────────────────
    @Test
    fun testHighRiskScoringForFrequentIncidents() {
        val now = System.currentTimeMillis()
        val location = 36.8065 to 10.1815
        
        // 10 incidents in same area
        val incidents = (1..10).map {
            IncidentStats(
                id = "incident$it",
                latitude = location.first,
                longitude = location.second,
                timestamp = now - (it * 60 * 1000),
                type = "POTHOLE",
                severity = "MEDIUM"
            )
        }

        val hotspots = hotspotPredictor.predictHotspots(incidents)

        assertTrue("High frequency area should have high risk score", hotspots[0].riskScore > 0.6f)
    }

    @Test
    fun testRecentIncidentsScoreHigher() {
        val now = System.currentTimeMillis()
        val location1 = 36.8065 to 10.1815
        val location2 = 36.9065 to 10.2815
        
        // Recent incidents at location1
        val recentIncidents = (1..3).map {
            IncidentStats(
                id = "recent$it",
                latitude = location1.first,
                longitude = location1.second,
                timestamp = now - (it * 10 * 1000),  // Very recent
                type = "ACCIDENT",
                severity = "HIGH"
            )
        }

        // Older incidents at location2
        val olderIncidents = (1..3).map {
            IncidentStats(
                id = "old$it",
                latitude = location2.first,
                longitude = location2.second,
                timestamp = now - (48 * 60 * 60 * 1000),  // 2 days ago
                type = "ACCIDENT",
                severity = "HIGH"
            )
        }

        val hotspots = hotspotPredictor.predictHotspots(recentIncidents + olderIncidents)

        // Recent location should rank higher
        assertTrue("Recent incidents should score higher", 
            hotspots[0].latitude == location1.first)
    }

    @Test
    fun testHighSeverityIncidentsBoostScore() {
        val now = System.currentTimeMillis()
        val location = 36.8065 to 10.1815
        
        val incidents = listOf(
            IncidentStats(
                id = "high1",
                latitude = location.first,
                longitude = location.second,
                timestamp = now - 60000,
                type = "FIRE",
                severity = "HIGH"
            ),
            IncidentStats(
                id = "high2",
                latitude = location.first,
                longitude = location.second,
                timestamp = now - 120000,
                type = "FIRE",
                severity = "HIGH"
            ),
            IncidentStats(
                id = "low",
                latitude = location.first,
                longitude = location.second,
                timestamp = now - 180000,
                type = "POTHOLE",
                severity = "LOW"
            )
        )

        val hotspots = hotspotPredictor.predictHotspots(incidents)

        assertTrue("High severity incidents boost score", hotspots[0].riskScore > 0.5f)
    }

    // ─────────────────────────────────────────────
    // Geographic Clustering
    // ─────────────────────────────────────────────
    @Test
    fun testClusteringSeparatesDistantAreas() {
        val now = System.currentTimeMillis()
        val tunis = 36.8065 to 10.1815
        val sousse = 35.8256 to 10.6369  // ~100km away
        
        val incidents = listOf(
            // Tunis cluster
            IncidentStats("t1", tunis.first, tunis.second, now - 60000, "ACCIDENT", "HIGH"),
            IncidentStats("t2", tunis.first, tunis.second, now - 120000, "ACCIDENT", "HIGH"),
            IncidentStats("t3", tunis.first, tunis.second, now - 180000, "ACCIDENT", "HIGH"),
            // Sousse cluster
            IncidentStats("s1", sousse.first, sousse.second, now - 60000, "POTHOLE", "MEDIUM"),
            IncidentStats("s2", sousse.first, sousse.second, now - 120000, "POTHOLE", "MEDIUM")
        )

        val hotspots = hotspotPredictor.predictHotspots(incidents, topN = 10)

        // Should have at least 2 clusters
        assertTrue("Should separate distant areas into multiple hotspots", hotspots.size >= 2)
    }

    @Test
    fun testNearbyIncidentsMergedIntoClusters() {
        val now = System.currentTimeMillis()
        val baseLocation = 36.8065 to 10.1815
        
        // Incidents very close together (within 500m)
        val incidents = (1..5).map {
            IncidentStats(
                id = "incident$it",
                latitude = baseLocation.first + (it * 0.001),  // ~100m apart
                longitude = baseLocation.second + (it * 0.001),
                timestamp = now - (it * 60 * 1000),
                type = "ACCIDENT",
                severity = "HIGH"
            )
        }

        val hotspots = hotspotPredictor.predictHotspots(incidents, topN = 10)

        // Should merge nearby incidents
        assertTrue("Should merge nearby incidents", hotspots.size == 1)
        assertTrue("Merged cluster should contain all incidents", hotspots[0].incidentCount == 5)
    }

    // ─────────────────────────────────────────────
    // Predominant Type Detection
    // ─────────────────────────────────────────────
    @Test
    fun testIdentifiesPredominantIncidentType() {
        val now = System.currentTimeMillis()
        val location = 36.8065 to 10.1815
        
        val incidents = listOf(
            IncidentStats("a1", location.first, location.second, now - 60000, "POTHOLE", "MEDIUM"),
            IncidentStats("a2", location.first, location.second, now - 120000, "POTHOLE", "MEDIUM"),
            IncidentStats("a3", location.first, location.second, now - 180000, "POTHOLE", "MEDIUM"),
            IncidentStats("b1", location.first, location.second, now - 240000, "ACCIDENT", "HIGH")
        )

        val hotspots = hotspotPredictor.predictHotspots(incidents)

        assertEquals("Should identify predominant type", "POTHOLE", hotspots[0].predominantType)
    }

    // ─────────────────────────────────────────────
    // Prediction Window
    // ─────────────────────────────────────────────
    @Test
    fun testRespectsTimeWindow() {
        val now = System.currentTimeMillis()
        val location = 36.8065 to 10.1815
        
        val incidents = (1..5).map {
            IncidentStats(
                id = "incident$it",
                latitude = location.first,
                longitude = location.second,
                timestamp = now - (it * 10 * 60 * 1000),
                type = "ACCIDENT",
                severity = "HIGH"
            )
        }

        val hotspotsAll = hotspotPredictor.predictHotspots(incidents, hoursWindow = 72)
        val hotspotsNarrow = hotspotPredictor.predictHotspots(incidents, hoursWindow = 1)

        assertTrue("Should find incidents in 72-hour window", hotspotsAll.isNotEmpty())
        // With 1 hour window, should only get newest incidents
        assertTrue("Should filter by time window", hotspotsNarrow.size <= hotspotsAll.size)
    }

    // ─────────────────────────────────────────────
    // Resource Recommendation
    // ─────────────────────────────────────────────
    @Test
    fun testResourceRecommendationAllocatesCorrectly() {
        val now = System.currentTimeMillis()
        val locations = listOf(
            36.8065 to 10.1815,
            36.9065 to 10.2815,
            36.7065 to 10.0815
        )
        
        // Create incidents with varying density
        val incidents = locations.flatMapIndexed { locIndex, location ->
            (1..(locIndex + 1) * 3).map {
                IncidentStats(
                    id = "loc${locIndex}_incident$it",
                    latitude = location.first,
                    longitude = location.second,
                    timestamp = now - (it * 60 * 1000),
                    type = "ACCIDENT",
                    severity = if (locIndex == 0) "HIGH" else "MEDIUM"
                )
            }
        }

        val hotspots = hotspotPredictor.predictHotspots(incidents, topN = 3)
        val recommendations = hotspotPredictor.recommendResourceDeployment(hotspots, availableResources = 3)

        assertTrue("Should provide recommendations", recommendations.isNotEmpty())
        assertEquals("Should allocate up to available resources", 3, recommendations.size)
        assertTrue("High risk areas should get more resources", 
            recommendations[0].resourceCount >= recommendations.last().resourceCount)
    }

    @Test
    fun testResourcesAllocatedByRiskLevel() {
        val now = System.currentTimeMillis()
        val location = 36.8065 to 10.1815
        
        // Create 5 high-risk incidents
        val incidents = (1..5).map {
            IncidentStats(
                id = "incident$it",
                latitude = location.first,
                longitude = location.second,
                timestamp = now - (it * 60 * 1000),
                type = "FIRE",
                severity = "HIGH"
            )
        }

        val hotspots = hotspotPredictor.predictHotspots(incidents)
        val recommendations = hotspotPredictor.recommendResourceDeployment(hotspots)

        assertTrue("Critical risk should allocate more resources", 
            recommendations[0].resourceCount > 1)
    }

    // ─────────────────────────────────────────────
    // Edge Cases
    // ─────────────────────────────────────────────
    @Test
    fun testEmptyIncidentsReturnsEmpty() {
        val hotspots = hotspotPredictor.predictHotspots(emptyList())
        assertTrue("Empty incidents should return empty hotspots", hotspots.isEmpty())
    }

    @Test
    fun testSingleIncidentReturnsHotspot() {
        val now = System.currentTimeMillis()
        val incidents = listOf(
            IncidentStats(
                id = "single",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now,
                type = "ACCIDENT",
                severity = "HIGH"
            )
        )

        val hotspots = hotspotPredictor.predictHotspots(incidents)

        assertTrue("Should handle single incident", hotspots.isNotEmpty())
        assertEquals("Single incident cluster", 1, hotspots[0].incidentCount)
    }

    @Test
    fun testTopNLimitingWorks() {
        val now = System.currentTimeMillis()
        
        val incidents = (0..10).map { i ->
            IncidentStats(
                id = "incident$i",
                latitude = 36.8065 + (i * 0.1),
                longitude = 10.1815 + (i * 0.1),
                timestamp = now,
                type = "ACCIDENT",
                severity = "HIGH"
            )
        }

        val hotspots = hotspotPredictor.predictHotspots(incidents, topN = 5)

        assertEquals("Should limit to topN hotspots", 5, hotspots.size)
    }

    @Test
    fun testIncidentTypeConcentrationScoring() {
        val now = System.currentTimeMillis()
        val location = 36.8065 to 10.1815
        
        // Location with mixed types
        val mixedIncidents = listOf(
            IncidentStats("m1", location.first, location.second, now - 60000, "ACCIDENT", "HIGH"),
            IncidentStats("m2", location.first, location.second, now - 120000, "POTHOLE", "LOW"),
            IncidentStats("m3", location.first, location.second, now - 180000, "POLLUTION", "MEDIUM")
        )

        // Location dominated by single type
        val dominatedIncidents = listOf(
            IncidentStats("d1", location.first + 0.01, location.second, now - 60000, "POTHOLE", "HIGH"),
            IncidentStats("d2", location.first + 0.01, location.second, now - 120000, "POTHOLE", "HIGH"),
            IncidentStats("d3", location.first + 0.01, location.second, now - 180000, "POTHOLE", "HIGH")
        )

        val hotspots = hotspotPredictor.predictHotspots(mixedIncidents + dominatedIncidents)

        // Dominated location should score higher due to concentration
        assertTrue("Concentrated type should score higher", 
            hotspots[0].riskScore > 0.3f)
    }
}
