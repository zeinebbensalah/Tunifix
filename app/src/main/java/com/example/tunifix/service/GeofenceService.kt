package com.tunifix.app.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.tunifix.app.util.PermissionHelper

class GeofenceService(private val context: Context) {

    private val client = LocationServices.getGeofencingClient(context)

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    fun addGeofence(lat: Double, lng: Double, radiusM: Float, reqId: String) {
        // Check permission before adding geofence
        if (!PermissionHelper.hasLocationPermission(context)) {
            android.util.Log.w("GeofenceService", "Location permission not granted, cannot add geofence")
            return
        }

        val geofence = Geofence.Builder()
            .setRequestId(reqId)
            .setCircularRegion(lat, lng, radiusM)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        try {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                client.addGeofences(request, geofencePendingIntent)
            }
        } catch (e: SecurityException) {
            android.util.Log.e("GeofenceService", "SecurityException adding geofence: ${e.message}")
        } catch (e: Exception) {
            android.util.Log.e("GeofenceService", "Error adding geofence: ${e.message}")
        }
    }

    fun removeGeofence(reqId: String) {
        try {
            client.removeGeofences(listOf(reqId))
        } catch (e: SecurityException) {
            android.util.Log.e("GeofenceService", "SecurityException removing geofence: ${e.message}")
        } catch (e: Exception) {
            android.util.Log.e("GeofenceService", "Error removing geofence: ${e.message}")
        }
    }
}