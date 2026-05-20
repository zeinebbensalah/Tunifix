package com.tunifix.app.data.repository

import android.net.Uri
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import com.tunifix.app.data.model.Comment
import com.tunifix.app.data.model.Incident
import com.tunifix.app.data.model.IncidentStatus
import com.tunifix.app.util.Constants
import kotlinx.coroutines.tasks.await

class IncidentRepository {

    private val db = Firebase.firestore
    private val storage = Firebase.storage

    suspend fun uploadReport(incident: Incident, photoUri: Uri): Result<String> =
        runCatching {
            val docId = db.collection(Constants.INCIDENTS_COLLECTION).document().id
            val photoRef = storage.reference
                .child("${Constants.STORAGE_INCIDENTS_PATH}/$docId/photo.jpg")
            photoRef.putFile(photoUri).await()
            val photoUrl = photoRef.downloadUrl.await().toString()
            val doc = incident.copy(id = docId, photoUrl = photoUrl)
            db.collection(Constants.INCIDENTS_COLLECTION)
                .document(docId).set(doc).await()
            docId
        }

    suspend fun getIncidents(): Result<List<Incident>> =
        runCatching {
            db.collection(Constants.INCIDENTS_COLLECTION)
                .limit(50)
                .get().await()
                .toObjects(Incident::class.java)
        }

    suspend fun updateStatus(incidentId: String, status: IncidentStatus): Result<Unit> =
        runCatching {
            db.collection(Constants.INCIDENTS_COLLECTION)
                .document(incidentId)
                .update("status", status.name).await()
        }

    suspend fun upvoteIncident(incidentId: String, userId: String): Result<Unit> =
        runCatching {
            db.collection(Constants.INCIDENTS_COLLECTION)
                .document(incidentId)
                .update(
                    "upvotes", com.google.firebase.firestore.FieldValue.increment(1),
                    "upvotedBy", com.google.firebase.firestore.FieldValue.arrayUnion(userId)
                ).await()
        }

    suspend fun addComment(incidentId: String, comment: Comment): Result<Unit> =
        runCatching {
            db.collection(Constants.INCIDENTS_COLLECTION)
                .document(incidentId)
                .collection(Constants.COMMENTS_COLLECTION)
                .add(comment).await()
            Unit
        }

    suspend fun deleteIncident(incidentId: String): Result<Unit> =
        runCatching {
            db.collection(Constants.INCIDENTS_COLLECTION)
                .document(incidentId)
                .delete().await()
        }
}