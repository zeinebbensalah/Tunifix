package com.tunifix.app.data.model

// ── FIXED ──────────────────────────────────────────────────────────────────────
// PROBLEM: The original data class used `val` fields with no no-arg constructor.
// Firestore's toObject()/toObjects() uses reflection and requires:
//   1. A no-argument constructor (all fields must have defaults — already there).
//   2. Fields must be `var`, not `val`, so Firestore can set them after construction.
//
// With `val` fields Firestore throws:
//   "Could not deserialize object. Class … does not define a no-argument constructor"
//   OR silently returns an object with all default (empty) values.
//
// FIX: Changed val → var on all Firestore-mapped fields.
//      The data class keyword is kept so copy() / equals() / hashCode() still work.
// ──────────────────────────────────────────────────────────────────────────────

data class TunifixUser(
    var uid: String = "",
    var displayName: String = "",
    var email: String = "",
    var role: UserRole = UserRole.CITIZEN,
    var points: Int = 0,
    var reportCount: Int = 0,
    var watchedAreas: List<String> = emptyList(),
    var fcmToken: String = ""
)

enum class UserRole {
    CITIZEN, AUTHORITY, ADMIN
}