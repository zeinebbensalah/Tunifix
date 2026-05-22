package com.tunifix.app.data.ai

import android.graphics.Bitmap
import kotlin.math.abs

data class DuplicateCheckResult(
    val isDuplicate: Boolean,
    val duplicateId: String? = null,
    val similarity: Float = 0f
)

class DuplicateDetector {

    /**
     * Check if a new incident is a duplicate based on:
     * - Location proximity (within 100m)
     * - Time proximity (within 15 minutes)
     * - Image hash similarity
     */
    fun checkDuplicate(
        newLatitude: Double,
        newLongitude: Double,
        newTimestamp: Long,
        newImageHash: String,
        recentIncidents: List<DuplicateCheckData>
    ): DuplicateCheckResult {

        for (incident in recentIncidents) {
            val locationDistance = calculateDistance(
                newLatitude, newLongitude,
                incident.latitude, incident.longitude
            )

            // Within 100 meters
            if (locationDistance > 0.1) continue

            // Within 15 minutes
            val timeDiff = abs(newTimestamp - incident.timestamp)
            if (timeDiff > 15 * 60 * 1000) continue

            // Calculate image similarity
            val imageSimilarity = calculateImageSimilarity(newImageHash, incident.imageHash)

            // If similarity > 70% and location/time match = DUPLICATE
            if (imageSimilarity > 0.7f) {
                return DuplicateCheckResult(
                    isDuplicate = true,
                    duplicateId = incident.id,
                    similarity = imageSimilarity
                )
            }
        }

        return DuplicateCheckResult(isDuplicate = false)
    }

    /**
     * Calculate distance between two coordinates in kilometers
     * Using Haversine formula
     */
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

    /**
     * Calculate image hash similarity using perceptual hashing
     * Returns similarity score 0.0 - 1.0
     */
    private fun calculateImageSimilarity(hash1: String, hash2: String): Float {
        if (hash1.isEmpty() || hash2.isEmpty()) return 0f

        var matches = 0
        val minLen = minOf(hash1.length, hash2.length)

        for (i in 0 until minLen) {
            if (hash1[i] == hash2[i]) matches++
        }

        return matches.toFloat() / maxOf(hash1.length, hash2.length)
    }

    /**
     * Generate perceptual hash of image (simplified)
     * In production, use proper image hashing library
     */
    fun generateImageHash(bitmap: Bitmap?): String {
        if (bitmap == null) return ""

        // Resize to 8x8
        val small = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
        val pixels = IntArray(64)
        small.getPixels(pixels, 0, 8, 0, 0, 8, 8)

        // Calculate average color
        val avgColor = pixels.map { it and 0xFF }.average()

        // Generate hash
        return pixels.map { color ->
            if ((color and 0xFF) > avgColor) "1" else "0"
        }.joinToString("")
    }
}

data class DuplicateCheckData(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val imageHash: String
)
