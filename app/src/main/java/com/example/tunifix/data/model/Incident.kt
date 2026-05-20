package com.tunifix.app.data.model

import com.google.firebase.Timestamp

data class Incident(
    val id: String = "",
    val type: IncidentType = IncidentType.OTHER,
    val severity: Severity = Severity.MEDIUM,
    val description: String = "",
    val photoUrl: String = "",
    val videoUrl: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val reportedBy: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val status: IncidentStatus = IncidentStatus.PENDING,
    val upvotes: Int = 0,
    val isFake: Boolean = false,
    val upvotedBy: List<String> = emptyList()
)

enum class IncidentType {
    ACCIDENT, POLLUTION, ROBBERY, FIRE, POTHOLE, OTHER
}

enum class Severity {
    LOW, MEDIUM, HIGH
}

enum class IncidentStatus {
    PENDING, VERIFIED, RESOLVED, FLAGGED
}