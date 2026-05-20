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

    suspend fun loginEmail(
        email: String,
        password: String
    ): Result<Unit> {
        return try {

            auth.signInWithEmailAndPassword(email, password)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    suspend fun registerEmail(
        email: String,
        password: String
    ): Result<Unit> {

        return try {

            val result =
                auth.createUserWithEmailAndPassword(
                    email,
                    password
                ).await()

            val firebaseUser = result.user
                ?: return Result.failure(
                    Exception("User is null")
                )

            val user = TunifixUser(
                uid = firebaseUser.uid,
                displayName = email.substringBefore("@"),
                email = email,
                role = UserRole.CITIZEN,
                points = 0,
                reportCount = 0,
                watchedAreas = emptyList(),
                fcmToken = ""
            )

            firestore.collection("users")
                .document(firebaseUser.uid)
                .set(user)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    suspend fun loginGoogle(
        idToken: String
    ): Result<Unit> {

        return try {

            val credential =
                GoogleAuthProvider.getCredential(
                    idToken,
                    null
                )

            auth.signInWithCredential(credential)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    suspend fun loginAnonymous(): Result<Unit> {

        return try {

            auth.signInAnonymously().await()

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    suspend fun resetPassword(
        email: String
    ): Result<Unit> {

        return try {

            auth.sendPasswordResetEmail(email)
                .await()

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }
}