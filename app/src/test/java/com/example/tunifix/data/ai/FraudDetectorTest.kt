package com.tunifix.app.data.ai

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class FraudDetectorTest {

    private lateinit var fraudDetector: FraudDetector

    @Before
    fun setUp() {
        fraudDetector = FraudDetector()
    }

    // ─────────────────────────────────────────────
    // Empty Description Tests
    // ─────────────────────────────────────────────
    @Test
    fun testEmptyDescriptionHighFraud() {
        val result = fraudDetector.detectFraud(
            description = "",
            userHistoryCount = 0,
            minutesSinceLastReport = 60,
            userCreatedAgo = 86400000,
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Empty description should increase fraud score", result.fraudScore >= 25f)
        assertTrue("Reasons should contain empty description warning", 
            result.reasons.any { it.contains("empty") || it.contains("short") }
        )
    }

    @Test
    fun testTooShortDescriptionDetected() {
        val result = fraudDetector.detectFraud(
            description = "bad",
            userHistoryCount = 0,
            minutesSinceLastReport = 60,
            userCreatedAgo = 86400000,
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Short description should add to fraud score", result.fraudScore > 0)
    }

    // ─────────────────────────────────────────────
    // Spam Keyword Tests
    // ─────────────────────────────────────────────
    @Test
    fun testSpamKeywordsDetected() {
        val result = fraudDetector.detectFraud(
            description = "Buy now click here limited time offer!",
            userHistoryCount = 0,
            minutesSinceLastReport = 60,
            userCreatedAgo = 86400000,
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Spam keywords should trigger fraud flag", result.isFraud)
        assertTrue("Fraud score should be > 30", result.fraudScore >= 30f)
        assertTrue("Reasons should mention spam keywords", 
            result.reasons.any { it.contains("spam") }
        )
    }

    @Test
    fun testLegitDescriptionNoSpam() {
        val result = fraudDetector.detectFraud(
            description = "Pothole detected at intersection of Main and Oak streets",
            userHistoryCount = 0,
            minutesSinceLastReport = 60,
            userCreatedAgo = 86400000,
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Legitimate description should not flag spam", 
            !result.reasons.any { it.contains("spam") }
        )
    }

    // ─────────────────────────────────────────────
    // New User Tests
    // ─────────────────────────────────────────────
    @Test
    fun testNewUserHighRisk() {
        val oneDayAgo = 1000 * 60 * 60 * 24L  // 1 day in ms
        
        val result = fraudDetector.detectFraud(
            description = "Incident at location",
            userHistoryCount = 0,
            minutesSinceLastReport = 60,
            userCreatedAgo = 100,  // Created 100ms ago = very new
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Very new user should have fraud penalty", result.fraudScore >= 15f)
        assertTrue("Reasons should mention new account", 
            result.reasons.any { it.contains("New user") }
        )
    }

    @Test
    fun testOldUserLowerRisk() {
        val result = fraudDetector.detectFraud(
            description = "Incident at location",
            userHistoryCount = 0,
            minutesSinceLastReport = 60,
            userCreatedAgo = 1000 * 60 * 60 * 24 * 365,  // 1 year old
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Old user should not get new user penalty", 
            !result.reasons.any { it.contains("New user") }
        )
    }

    // ─────────────────────────────────────────────
    // Rapid Fire Reports Tests
    // ─────────────────────────────────────────────
    @Test
    fun testRapidFireReportsDetected() {
        val result = fraudDetector.detectFraud(
            description = "Incident 1",
            userHistoryCount = 5,
            minutesSinceLastReport = 2,  // Last report 2 minutes ago
            userCreatedAgo = 1000 * 60 * 60 * 24,
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Rapid fire reports should increase fraud score", result.fraudScore >= 20f)
        assertTrue("Reasons should mention rapid reports", 
            result.reasons.any { it.contains("short time") }
        )
    }

    @Test
    fun testExcessiveReportCount() {
        val result = fraudDetector.detectFraud(
            description = "Incident report",
            userHistoryCount = 50,  // User has 50 reports
            minutesSinceLastReport = 60,
            userCreatedAgo = 1000 * 60 * 60 * 24,
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Excessive reports should increase fraud score", result.fraudScore >= 10f)
        assertTrue("Reasons should mention excessive count", 
            result.reasons.any { it.contains("Excessive") }
        )
    }

    // ─────────────────────────────────────────────
    // Impossible Location Changes
    // ─────────────────────────────────────────────
    @Test
    fun testImpossibleLocationChange() {
        val tunis = 36.8065 to 10.1815
        val cairo = 30.0444 to 31.2357  // ~1000km away
        
        val result = fraudDetector.detectFraud(
            description = "Incident at location",
            userHistoryCount = 1,
            minutesSinceLastReport = 2,  // Only 2 minutes elapsed
            userCreatedAgo = 1000 * 60 * 60 * 24,
            latitude = cairo.first,
            longitude = cairo.second,
            previousLocations = listOf(tunis)
        )

        assertTrue("Impossible location change should be flagged", result.fraudScore >= 25f)
        assertTrue("Reasons should mention impossible location", 
            result.reasons.any { it.contains("impossible") || it.contains("Impossible") }
        )
    }

    @Test
    fun testReasonableLocationChange() {
        val location1 = 36.8065 to 10.1815
        val location2 = 36.8070 to 10.1820  // ~500 meters away
        
        val result = fraudDetector.detectFraud(
            description = "Incident at location",
            userHistoryCount = 1,
            minutesSinceLastReport = 5,
            userCreatedAgo = 1000 * 60 * 60 * 24,
            latitude = location2.first,
            longitude = location2.second,
            previousLocations = listOf(location1)
        )

        assertFalse("Reasonable location change should not flag impossible movement", 
            result.reasons.any { it.contains("impossible") || it.contains("Impossible") }
        )
    }

    // ─────────────────────────────────────────────
    // Fraud Score Capping
    // ─────────────────────────────────────────────
    @Test
    fun testFraudScoreCappedAt100() {
        val result = fraudDetector.detectFraud(
            description = "",  // Empty
            userHistoryCount = 50,
            minutesSinceLastReport = 1,  // Very fast
            userCreatedAgo = 1,  // Brand new
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = listOf(30.0 to 30.0)  // Far away
        )

        assertTrue("Fraud score should not exceed 100", result.fraudScore <= 100f)
        assertTrue("Should be flagged as fraud", result.isFraud)
    }

    @Test
    fun testThresholdFor70IsFraud() {
        val result = fraudDetector.detectFraud(
            description = "",
            userHistoryCount = 20,
            minutesSinceLastReport = 1,
            userCreatedAgo = 1,
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        if (result.fraudScore > 70f) {
            assertTrue("Should be marked as fraud when score > 70", result.isFraud)
        }
    }

    // ─────────────────────────────────────────────
    // Combined Scenarios
    // ─────────────────────────────────────────────
    @Test
    fun testGoodUserLegitReport() {
        val result = fraudDetector.detectFraud(
            description = "Traffic accident with injuries at intersection",
            userHistoryCount = 5,
            minutesSinceLastReport = 120,
            userCreatedAgo = 1000 * 60 * 60 * 24 * 30,  // 30 days old
            latitude = 36.8065,
            longitude = 10.1815,
            previousLocations = listOf(36.8060 to 10.1810)
        )

        assertFalse("Legitimate user report should not be flagged", result.isFraud)
        assertTrue("Should have low or no fraud score", result.fraudScore < 30f)
    }

    @Test
    fun testSuspiciousUserMultipleRedFlags() {
        val result = fraudDetector.detectFraud(
            description = "test",  // Too short
            userHistoryCount = 30,  // Many reports
            minutesSinceLastReport = 1,  // Very fast
            userCreatedAgo = 500,  // Very new
            latitude = 36.8,
            longitude = 10.1,
            previousLocations = emptyList()
        )

        assertTrue("Multiple red flags should trigger fraud", result.isFraud)
        assertTrue("Should have multiple reasons", result.reasons.size >= 3)
    }
}
