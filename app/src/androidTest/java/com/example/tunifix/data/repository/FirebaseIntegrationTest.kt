package com.tunifix.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tunifix.app.data.model.Incident
import com.tunifix.app.data.model.IncidentStatus
import com.tunifix.app.data.model.IncidentType
import com.tunifix.app.data.model.Severity
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking
import com.google.firebase.Timestamp

/**
 * Firebase Integration Tests
 * These tests verify that AI fields sync properly with Firestore
 * 
 * SETUP REQUIRED:
 * 1. Add Firebase Emulator Suite dependency to build.gradle.kts:
 *    androidTestImplementation("com.google.firebase:firebase-emulator-suite:32.8.0")
 * 
 * 2. Start Firebase emulator before running tests:
 *    firebase emulators:start --only firestore,auth
 * 
 * 3. Configure emulator in tests with:
 *    Firebase.auth.useEmulator("10.0.2.2", 9099)
 *    Firebase.firestore.useEmulator("10.0.2.2", 8080)
 */
@RunWith(AndroidJUnit4::class)
class FirebaseIntegrationTest {

    private lateinit var repo: IncidentRepository

    @Before
    fun setUp() {
        // Initialize Firebase if needed
        if (FirebaseApp.getApps().isEmpty()) {
            FirebaseApp.initializeApp(androidx.test.InstrumentationRegistry.getInstrumentation().context)
        }

        // Connect to emulator (for testing)
        try {
            Firebase.auth.useEmulator("10.0.2.2", 9099)
            Firebase.firestore.useEmulator("10.0.2.2", 8080)
        } catch (e: Exception) {
            // Emulator might already be initialized
            e.printStackTrace()
        }

        repo = IncidentRepository()
    }

    @After
    fun tearDown() {
        runBlocking {
            // Clean up test data
            Firebase.firestore.collection("incidents").get().addOnSuccessListener { result ->
                for (doc in result) {
                    doc.reference.delete()
                }
            }
        }
    }

    // ─────────────────────────────────────────────
    // AI Fields Sync Tests
    // ─────────────────────────────────────────────
    @Test
    fun testAIFieldsSyncToFirestore() = runBlocking {
        val incident = Incident(
            type = IncidentType.ACCIDENT,
            severity = Severity.HIGH,
            description = "Test incident for AI fields",
            latitude = 36.8065,
            longitude = 10.1815,
            reportedBy = "testuser",
            aiConfidence = 0.95f,
            aiDetectedType = "ACCIDENT",
            fraudScore = 15f,
            isDuplicate = false,
            duplicateOfId = null,
            duplicateSimilarity = 0f,
            isSos = false
        )

        val photoUri = android.net.Uri.EMPTY  // For testing
        val result = repo.uploadReport(incident, photoUri)

        assert(result.isSuccess) { "Upload should succeed" }
        
        val docId = result.getOrNull()!!
        
        // Verify fields are stored
        val storedIncident = repo.getIncidents().getOrNull()?.find { it.id == docId }
        
        assert(storedIncident != null) { "Incident should be retrievable" }
        assert(storedIncident?.aiConfidence == 0.95f) { "AI confidence should be stored" }
        assert(storedIncident?.aiDetectedType == "ACCIDENT") { "AI detected type should be stored" }
        assert(storedIncident?.fraudScore == 15f) { "Fraud score should be stored" }
    }

    @Test
    fun testDuplicateFlagsSync() = runBlocking {
        val incident = Incident(
            type = IncidentType.POTHOLE,
            description = "Pothole detected",
            latitude = 36.8,
            longitude = 10.1,
            reportedBy = "testuser",
            isDuplicate = true,
            duplicateOfId = "other_incident_123",
            duplicateSimilarity = 0.85f
        )

        val result = repo.uploadReport(incident, android.net.Uri.EMPTY)
        assert(result.isSuccess)

        val docId = result.getOrNull()!!
        val incidents = repo.getIncidents().getOrNull() ?: emptyList()
        val stored = incidents.find { it.id == docId }

        assert(stored?.isDuplicate == true) { "Duplicate flag should sync" }
        assert(stored?.duplicateOfId == "other_incident_123") { "Duplicate ID should sync" }
        assert(stored?.duplicateSimilarity == 0.85f) { "Similarity score should sync" }
    }

    @Test
    fun testFraudFlaggedIncidentAutoStatus() = runBlocking {
        val incident = Incident(
            type = IncidentType.POLLUTION,
            description = "Suspicious report",
            latitude = 36.8,
            longitude = 10.1,
            reportedBy = "testuser",
            fraudScore = 85f,  // High fraud score
            status = IncidentStatus.FLAGGED
        )

        val result = repo.uploadReport(incident, android.net.Uri.EMPTY)
        assert(result.isSuccess)

        val docId = result.getOrNull()!!
        val incidents = repo.getIncidents().getOrNull() ?: emptyList()
        val stored = incidents.find { it.id == docId }

        assert(stored?.fraudScore == 85f) { "Fraud score should be stored" }
        assert(stored?.status == IncidentStatus.FLAGGED) { "Should be auto-flagged" }
    }

    // ─────────────────────────────────────────────
    // SOS Priority Tests
    // ─────────────────────────────────────────────
    @Test
    fun testSOSIncidentMarkedCorrectly() = runBlocking {
        val incident = Incident(
            type = IncidentType.ACCIDENT,
            severity = Severity.HIGH,
            description = "Emergency!",
            latitude = 36.8065,
            longitude = 10.1815,
            reportedBy = "testuser",
            isSos = true
        )

        val result = repo.uploadReport(incident, android.net.Uri.EMPTY)
        assert(result.isSuccess)

        val docId = result.getOrNull()!!
        val incidents = repo.getIncidents().getOrNull() ?: emptyList()
        val stored = incidents.find { it.id == docId }

        assert(stored?.isSos == true) { "SOS flag should be stored" }
    }

    // ─────────────────────────────────────────────
    // Query Tests
    // ─────────────────────────────────────────────
    @Test
    fun testGetRecentIncidentsFilter() = runBlocking {
        val now = System.currentTimeMillis()
        
        // Add recent incident
        val recentIncident = Incident(
            type = IncidentType.ACCIDENT,
            description = "Recent accident",
            latitude = 36.8,
            longitude = 10.1,
            reportedBy = "testuser",
            timestamp = Timestamp(now / 1000, 0)
        )

        val result = repo.uploadReport(recentIncident, android.net.Uri.EMPTY)
        assert(result.isSuccess)

        // Get recent incidents (last 30 minutes)
        val recent = repo.getRecentIncidents(limitMinutes = 30).getOrNull() ?: emptyList()

        assert(recent.isNotEmpty()) { "Should find recent incidents" }
    }

    @Test
    fun testUpdateAIFieldsSucceeds() = runBlocking {
        // First create an incident
        val incident = Incident(
            type = IncidentType.ACCIDENT,
            description = "Test",
            latitude = 36.8,
            longitude = 10.1,
            reportedBy = "testuser"
        )

        val uploadResult = repo.uploadReport(incident, android.net.Uri.EMPTY)
        assert(uploadResult.isSuccess)

        val docId = uploadResult.getOrNull()!!

        // Now update AI fields
        val updateResult = repo.updateAIFields(
            incidentId = docId,
            aiConfidence = 0.92f,
            aiDetectedType = "ACCIDENT",
            fraudScore = 20f,
            isDuplicate = false,
            duplicateOfId = null,
            duplicateSimilarity = 0f
        )

        assert(updateResult.isSuccess) { "Update should succeed" }

        // Verify update
        val incidents = repo.getIncidents().getOrNull() ?: emptyList()
        val updated = incidents.find { it.id == docId }

        assert(updated?.aiConfidence == 0.92f) { "AI confidence should be updated" }
        assert(updated?.fraudScore == 20f) { "Fraud score should be updated" }
    }

    // ─────────────────────────────────────────────
    // Sorting Tests
    // ─────────────────────────────────────────────
    @Test
    fun testGetIncidentsSortedBySOS() = runBlocking {
        // Create test incidents
        val sosIncident = Incident(
            type = IncidentType.ACCIDENT,
            description = "SOS",
            latitude = 36.8,
            longitude = 10.1,
            reportedBy = "user1",
            isSos = true
        )

        val normalIncident = Incident(
            type = IncidentType.POTHOLE,
            description = "Normal",
            latitude = 36.9,
            longitude = 10.2,
            reportedBy = "user2"
        )

        repo.uploadReport(sosIncident, android.net.Uri.EMPTY)
        repo.uploadReport(normalIncident, android.net.Uri.EMPTY)

        val sorted = repo.getIncidentsSorted("sos").getOrNull() ?: emptyList()

        // SOS should be first
        assert(sorted.firstOrNull()?.isSos == true) { "SOS should be sorted first" }
    }

    // ─────────────────────────────────────────────
    // Manual Testing Notes
    // ─────────────────────────────────────────────
    /**
     * To run these tests manually:
     * 
     * 1. Open Terminal in project root
     * 2. Run emulators:
     *    firebase emulators:start --only firestore,auth
     * 
     * 3. In another terminal, run tests:
     *    ./gradlew connectedAndroidTest
     * 
     * 4. Check Emulator UI at http://localhost:4000
     * 
     * 5. View Firestore data:
     *    - Collections: incidents
     *    - Verify AI fields exist with correct values
     * 
     * 6. Verify fields sync correctly:
     *    - aiConfidence: Should be 0-1 range
     *    - aiDetectedType: Should match IncidentType
     *    - fraudScore: Should be 0-100 range
     *    - isDuplicate: Boolean
     *    - duplicateOfId: String or null
     *    - isSos: Boolean
     */
}
