package com.tunifix.app.data.repository

import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tunifix.app.data.model.TunifixUser
import com.tunifix.app.data.model.UserRole
import kotlinx.coroutines.tasks.await

class AuthRepository {

    private val auth = Firebase.auth
    private val firestore = Firebase.firestore

    // ─────────────────────────────────────────────
    // LOGIN EMAIL
    // ─────────────────────────────────────────────
    suspend fun loginEmail(email: String, password: String): Result<Unit> {
        return try {
            auth.signInWithEmailAndPassword(email, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────
    // REGISTER EMAIL (FIXED → RETURNS UID)
    // ─────────────────────────────────────────────
    suspend fun registerEmail(email: String, password: String): Result<String> {
        return try {

            val result = auth.createUserWithEmailAndPassword(email, password).await()

            val firebaseUser = result.user
                ?: return Result.failure(Exception("User is null"))

            val uid = firebaseUser.uid   // ✅ IMPORTANT FIX

            // Create Firestore user
            val user = TunifixUser(
                uid = uid,
                displayName = email.substringBefore("@"),
                email = email,
                role = UserRole.CITIZEN,
                points = 0,
                reportCount = 0,
                watchedAreas = emptyList(),
                fcmToken = ""
            )

            firestore.collection("users")
                .document(uid)
                .set(user)
                .await()

            Result.success(uid)   // ✅ RETURN UID (FIX)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────
    // GOOGLE LOGIN
    // ─────────────────────────────────────────────
    suspend fun loginGoogle(idToken: String): Result<Unit> {
        return try {

            val credential = GoogleAuthProvider.getCredential(idToken, null)

            auth.signInWithCredential(credential).await()

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────
    // ANONYMOUS LOGIN
    // ─────────────────────────────────────────────
    suspend fun loginAnonymous(): Result<Unit> {
        return try {
            auth.signInAnonymously().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────
    // RESET PASSWORD
    // ─────────────────────────────────────────────
    suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }
}