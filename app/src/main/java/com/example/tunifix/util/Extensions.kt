package com.tunifix.app.util

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

fun Context.showToast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun Double.toRadians(): Double = Math.toRadians(this)

fun haversineDistance(
    lat1: Double, lng1: Double,
    lat2: Double, lng2: Double
): Double {
    val r = 6371.0
    val dLat = (lat2 - lat1).toRadians()
    val dLng = (lng2 - lng1).toRadians()
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(lat1.toRadians()) * Math.cos(lat2.toRadians()) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return r * c
}