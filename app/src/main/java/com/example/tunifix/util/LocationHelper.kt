package com.tunifix.app.util

import android.content.Context
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LocationHelper(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    suspend fun getCurrentLocation(): Location? = suspendCancellableCoroutine { cont ->
        // Check permission before requesting location
        if (!PermissionHelper.hasLocationPermission(context)) {
            android.util.Log.w("LocationHelper", "Location permission not granted")
            cont.resume(null)
            return@suspendCancellableCoroutine
        }

        val cts = CancellationTokenSource()
        cont.invokeOnCancellation {
            cts.cancel()
        }

        val safeResume = { loc: Location? ->
            if (cont.isActive) {
                cont.resume(loc)
            }
        }

        try {
            val hasFine = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            val hasCoarse = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (hasFine || hasCoarse) {
                val priority = if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
                fusedClient.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            safeResume(loc)
                        } else {
                            // Fallback to lastLocation
                            fusedClient.lastLocation
                                .addOnSuccessListener { lastLoc -> safeResume(lastLoc) }
                                .addOnFailureListener { safeResume(null) }
                        }
                    }
                    .addOnFailureListener {
                        // Fallback to lastLocation on failure
                        fusedClient.lastLocation
                            .addOnSuccessListener { lastLoc -> safeResume(lastLoc) }
                            .addOnFailureListener { safeResume(null) }
                    }
            } else {
                safeResume(null)
            }
        } catch (e: SecurityException) {
            android.util.Log.e("LocationHelper", "SecurityException: ${e.message}")
            safeResume(null)
        } catch (e: Exception) {
            android.util.Log.e("LocationHelper", "Error getting location: ${e.message}")
            safeResume(null)
        }
    }
}