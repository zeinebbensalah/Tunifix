package com.tunifix.app.data.ai

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import kotlin.math.abs

class DuplicateDetectorTest {

    private lateinit var duplicateDetector: DuplicateDetector

    @Before
    fun setUp() {
        duplicateDetector = DuplicateDetector()
    }

    // ─────────────────────────────────────────────
    // Exact Duplicate Detection
    // ─────────────────────────────────────────────
    @Test
    fun testExactDuplicateDetected() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - 60000,  // 1 minute ago
                imageHash = "1010101010101010"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "1010101010101010",  // Exact same hash
            recentIncidents = recentIncidents
        )

        assertTrue("Exact duplicate should be detected", result.isDuplicate)
        assertEquals("Should match incident1", "incident1", result.duplicateId)
        assertTrue("Similarity should be 1.0 for exact match", result.similarity >= 0.95f)
    }

    // ─────────────────────────────────────────────
    // Location Proximity Tests
    // ─────────────────────────────────────────────
    @Test
    fun testSameLocationNearbyTime() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - 300000,  // 5 minutes ago
                imageHash = "1010101010101010"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,  // Same location
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "1010101010101010",
            recentIncidents = recentIncidents
        )

        assertTrue("Same location within 15 min should be duplicate", result.isDuplicate)
    }

    @Test
    fun testTooFarAwayNotDuplicate() {
        val now = System.currentTimeMillis()
        val tunis = 36.8065 to 10.1815
        val sousse = 35.8256 to 10.6369  // ~100km away
        
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = tunis.first,
                longitude = tunis.second,
                timestamp = now - 60000,
                imageHash = "1010101010101010"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = sousse.first,
            newLongitude = sousse.second,
            newTimestamp = now,
            newImageHash = "1010101010101010",
            recentIncidents = recentIncidents
        )

        assertFalse("Too far away should not be duplicate", result.isDuplicate)
    }

    @Test
    fun testNearbyButNotSimilarImage() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - 60000,
                imageHash = "1010101010101010"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "0101010101010101",  // Completely different hash
            recentIncidents = recentIncidents
        )

        // Should not be duplicate due to low image similarity
        assertFalse("Different image hashes should not match", result.isDuplicate)
    }

    // ─────────────────────────────────────────────
    // Time Proximity Tests
    // ─────────────────────────────────────────────
    @Test
    fun testWithin15MinutesIsRelevant() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - (14 * 60 * 1000),  // 14 minutes ago
                imageHash = "1010101010101010"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "1010101010101010",
            recentIncidents = recentIncidents
        )

        assertTrue("Within 15 minutes should be checked", result.isDuplicate)
    }

    @Test
    fun testOutside15MinutesIgnored() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - (20 * 60 * 1000),  // 20 minutes ago
                imageHash = "1010101010101010"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "1010101010101010",
            recentIncidents = recentIncidents
        )

        assertFalse("Outside 15 minutes should not check", result.isDuplicate)
    }

    // ─────────────────────────────────────────────
    // Image Similarity Tests
    // ─────────────────────────────────────────────
    @Test
    fun testHighSimilarityMatches() {
        val now = System.currentTimeMillis()
        val hash1 = "1111111111111111"
        val hash2 = "1111111111111110"  // 15/16 match = 93.75%
        
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - 60000,
                imageHash = hash1
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = hash2,
            recentIncidents = recentIncidents
        )

        assertTrue("High similarity should match", result.similarity > 0.70f)
    }

    @Test
    fun testLowSimilarityNoMatch() {
        val now = System.currentTimeMillis()
        val hash1 = "1111111111111111"
        val hash2 = "0000000000000000"  // 0% match
        
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - 60000,
                imageHash = hash1
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = hash2,
            recentIncidents = recentIncidents
        )

        assertTrue("Low similarity should not match", result.similarity < 0.70f)
        assertFalse("Low similarity should not flag duplicate", result.isDuplicate)
    }

    // ─────────────────────────────────────────────
    // Multiple Incidents Tests
    // ─────────────────────────────────────────────
    @Test
    fun testFindsDuplicateInMultiple() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 35.0,
                longitude = 10.0,
                timestamp = now - 60000,
                imageHash = "0101010101010101"
            ),
            DuplicateCheckData(
                id = "incident2",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - 300000,  // 5 minutes ago
                imageHash = "1010101010101010"
            ),
            DuplicateCheckData(
                id = "incident3",
                latitude = 38.0,
                longitude = 11.0,
                timestamp = now - 60000,
                imageHash = "1111111111111111"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "1010101010101010",
            recentIncidents = recentIncidents
        )

        assertTrue("Should find duplicate in list", result.isDuplicate)
        assertEquals("Should match incident2", "incident2", result.duplicateId)
    }

    @Test
    fun testNoFalsePositives() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 35.0,
                longitude = 10.0,
                timestamp = now - 60000,
                imageHash = "0101010101010101"
            ),
            DuplicateCheckData(
                id = "incident2",
                latitude = 38.0,
                longitude = 11.0,
                timestamp = now - 1000000,  // > 15 min ago
                imageHash = "1111111111111111"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "1010101010101010",
            recentIncidents = recentIncidents
        )

        assertFalse("Should not find false positives", result.isDuplicate)
    }

    // ─────────────────────────────────────────────
    // Distance Calculation Tests
    // ─────────────────────────────────────────────
    @Test
    fun testDistanceCalculation() {
        // Test known distance: Tunis to La Goulette (coast ~15km)
        val tunis = 36.8065 to 10.1815
        val laGoulette = 36.8897 to 10.3070
        
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = tunis.first,
                longitude = tunis.second,
                timestamp = System.currentTimeMillis() - 60000,
                imageHash = "1010101010101010"
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = laGoulette.first,
            newLongitude = laGoulette.second,
            newTimestamp = System.currentTimeMillis(),
            newImageHash = "1010101010101010",
            recentIncidents = recentIncidents
        )

        // Should not be duplicate (> 100m away but < 15km)
        // Distance check looks for > 0.1km but this is ~17km away
        assertFalse("La Goulette is too far from Tunis center", result.isDuplicate)
    }

    // ─────────────────────────────────────────────
    // Edge Cases
    // ─────────────────────────────────────────────
    @Test
    fun testEmptyRecentIncidents() {
        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = System.currentTimeMillis(),
            newImageHash = "1010101010101010",
            recentIncidents = emptyList()
        )

        assertFalse("Empty list should return no duplicate", result.isDuplicate)
        assertNull("No duplicate ID", result.duplicateId)
    }

    @Test
    fun testEmptyImageHash() {
        val now = System.currentTimeMillis()
        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = now - 60000,
                imageHash = ""
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = now,
            newImageHash = "",
            recentIncidents = recentIncidents
        )

        assertFalse("Empty hash should not match", result.isDuplicate)
    }

    @Test
    fun testSimilarityCalculation() {
        // Test that similarity is properly calculated
        val hash1 = "11111111"
        val hash2 = "11111110"  // 7/8 = 87.5%

        val recentIncidents = listOf(
            DuplicateCheckData(
                id = "incident1",
                latitude = 36.8065,
                longitude = 10.1815,
                timestamp = System.currentTimeMillis() - 60000,
                imageHash = hash1
            )
        )

        val result = duplicateDetector.checkDuplicate(
            newLatitude = 36.8065,
            newLongitude = 10.1815,
            newTimestamp = System.currentTimeMillis(),
            newImageHash = hash2,
            recentIncidents = recentIncidents
        )

        assertTrue("Similarity should be calculated", result.similarity > 0.85f && result.similarity < 0.95f)
    }
}
