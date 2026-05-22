package com.tunifix.app.data.ai

data class FraudDetectionResult(
    val fraudScore: Float,
    val isFraud: Boolean,
    val reasons: List<String>
)

class FraudDetector {

    /**
     * Detect fraudulent reports based on:
     * - Empty or suspiciously short descriptions
     * - Spam keywords
     * - User history (new user, many reports in short time)
     * - Location anomalies (reports in impossible locations)
     */
    fun detectFraud(
        description: String,
        userHistoryCount: Int,
        minutesSinceLastReport: Int,
        userCreatedAgo: Long,
        latitude: Double,
        longitude: Double,
        previousLocations: List<Pair<Double, Double>>
    ): FraudDetectionResult {

        var fraudScore = 0f
        val reasons = mutableListOf<String>()

        // ── Empty or too short descriptions ──
        if (description.isBlank() || description.length < 5) {
            fraudScore += 25f
            reasons.add("Suspicious: Very short or empty description")
        }

        // ── Spam keywords ──
        if (containsSpamKeywords(description)) {
            fraudScore += 30f
            reasons.add("Suspicious: Contains spam keywords")
        }

        // ── New user ──
        if (userCreatedAgo < 1000 * 60 * 60 * 24) { // Less than 1 day
            fraudScore += 15f
            reasons.add("New user account (< 1 day old)")
        }

        // ── Too many reports too fast ──
        if (minutesSinceLastReport < 5 && userHistoryCount > 0) {
            fraudScore += 20f
            reasons.add("Multiple reports in very short time")
        }

        // ── Suspicious user pattern ──
        if (userHistoryCount > 20) {
            fraudScore += 10f
            reasons.add("Excessive report count (possible automated submission)")
        }

        // ── Impossible location changes ──
        if (previousLocations.isNotEmpty()) {
            val lastLocation = previousLocations.last()
            val distance = calculateDistance(
                lastLocation.first, lastLocation.second,
                latitude, longitude
            )

            // More than 100km in less than 5 minutes = impossible
            if (distance > 100 && minutesSinceLastReport < 5) {
                fraudScore += 25f
                reasons.add("Impossible location change detected")
            }
        }

        // Cap fraud score at 100
        fraudScore = minOf(fraudScore, 100f)

        return FraudDetectionResult(
            fraudScore = fraudScore,
            isFraud = fraudScore > 70f,
            reasons = reasons
        )
    }

    private fun containsSpamKeywords(text: String): Boolean {
        val spamKeywords = listOf(
            "click here",
            "buy now",
            "limited time",
            "act now",
            "call now",
            "visit now",
            "test test",
            "spam",
            "advertisement",
            "viagra",
            "casino",
            "lottery"
        )

        val lowercaseText = text.lowercase()
        return spamKeywords.any { lowercaseText.contains(it) }
    }

    private fun calculateDistance(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val R = 6371 // Earth's radius in kilometers
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)

        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return R * c
    }
}
