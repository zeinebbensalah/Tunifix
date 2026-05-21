package com.tunifix.app

// ── FIXED: Added OSMDroid global configuration init ──────────────────────────
// OSMDroid requires Configuration.getInstance().load() to be called in
// Application.onCreate() (or before any MapView is created).
// Without this call the map tiles fail to cache and may throw an exception.
// ──────────────────────────────────────────────────────────────────────────────

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.preference.PreferenceManager
import com.tunifix.app.util.Constants
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import org.osmdroid.config.Configuration

class TunifixApp : Application() {

    lateinit var analytics: FirebaseAnalytics

    override fun onCreate() {
        super.onCreate()

        // Firebase
        analytics = Firebase.analytics

        // OSMDroid — must be called before any MapView is inflated
        Configuration.getInstance().apply {
            load(this@TunifixApp, PreferenceManager.getDefaultSharedPreferences(this@TunifixApp))
            userAgentValue = packageName // OSM tile servers require a valid User-Agent
        }

        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                Constants.CHANNEL_ID,
                Constants.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Tunifix incident alerts"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}