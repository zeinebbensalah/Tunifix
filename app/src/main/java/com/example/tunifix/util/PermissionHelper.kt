package com.tunifix.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

object PermissionHelper {

    val CAMERA_PERMISSIONS = arrayOf(
        Manifest.permission.CAMERA
    )

    val LOCATION_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    val ALL_PERMISSIONS = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.RECORD_AUDIO
    )

    fun hasPermission(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            context, permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAllPermissions(context: Context, permissions: Array<String>): Boolean {
        return permissions.all { hasPermission(context, it) }
    }

    fun hasCameraPermission(context: Context) =
        hasPermission(context, Manifest.permission.CAMERA)

    fun hasLocationPermission(context: Context) =
        hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
        hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun getMissingPermissions(context: Context, permissions: Array<String>): Array<String> {
        return permissions.filter { !hasPermission(context, it) }.toTypedArray()
    }

    fun getMissingCameraPermissions(context: Context): Array<String> =
        getMissingPermissions(context, CAMERA_PERMISSIONS)

    fun getMissingLocationPermissions(context: Context): Array<String> =
        getMissingPermissions(context, LOCATION_PERMISSIONS)
}