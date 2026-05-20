package com.tunifix.app.data.model

data class TunifixUser(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: UserRole = UserRole.CITIZEN,
    val points: Int = 0,
    val reportCount: Int = 0,
    val watchedAreas: List<String> = emptyList(),
    val fcmToken: String = ""
)

enum class UserRole {
    CITIZEN, AUTHORITY, ADMIN
}