package com.tunifix.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val triggeringGeofences = event.triggeringGeofences ?: return
        triggeringGeofences.forEach { geofence ->
            android.util.Log.d("Geofence", "Entered geofence: ${geofence.requestId}")
        }
    }
}