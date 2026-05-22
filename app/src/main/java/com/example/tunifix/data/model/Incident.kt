package com.tunifix.app.data.model

import com.google.firebase.Timestamp

data class Incident(

    var id: String = "",

    var type: IncidentType = IncidentType.OTHER,

    var severity: Severity = Severity.MEDIUM,

    var description: String = "",

    var photoUrl: String = "",

    var videoUrl: String? = null,

    var latitude: Double = 0.0,

    var longitude: Double = 0.0,

    var reportedBy: String = "",

    // ✔ safer default (avoids null crashes in UI sorting / mapping)
    var timestamp: Timestamp = Timestamp.now(),

    var status: IncidentStatus = IncidentStatus.PENDING,

    var upvotes: Int = 0,

    var isFake: Boolean = false,

    // ✔ NEVER nullable for Firestore arrays (prevents runtime mapping issues)
    var upvotedBy: List<String> = emptyList(),

    // ── AI Fields ───────────────────────────
    var aiConfidence: Float = 0f,

    var aiDetectedType: String? = null,

    var fraudScore: Float = 0f,

    var isDuplicate: Boolean = false,

    var duplicateOfId: String? = null,

    var duplicateSimilarity: Float = 0f,

    var isSos: Boolean = false
)

enum class IncidentType {
    ACCIDENT,
    POLLUTION,
    ROBBERY,
    FIRE,
    POTHOLE,
    OTHER
}

enum class Severity {
    LOW,
    MEDIUM,
    HIGH
}

enum class IncidentStatus {
    PENDING,
    VERIFIED,
    RESOLVED,
    FLAGGED
}