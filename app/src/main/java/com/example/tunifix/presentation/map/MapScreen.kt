package com.tunifix.app.presentation.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.tunifix.app.data.model.Severity
import com.tunifix.app.util.Constants

@Composable
fun MapScreen(viewModel: MapViewModel = viewModel()) {
    val incidents by viewModel.incidents.collectAsState()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(Constants.MAP_DEFAULT_LAT, Constants.MAP_DEFAULT_LNG),
            Constants.MAP_DEFAULT_ZOOM
        )
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState
    ) {
        incidents.forEach { incident ->
            val hue = when (incident.severity) {
                Severity.HIGH -> BitmapDescriptorFactory.HUE_RED
                Severity.MEDIUM -> BitmapDescriptorFactory.HUE_ORANGE
                Severity.LOW -> BitmapDescriptorFactory.HUE_GREEN
            }
            Marker(
                state = MarkerState(
                    position = LatLng(incident.latitude, incident.longitude)
                ),
                title = incident.type.name,
                snippet = incident.description,
                icon = BitmapDescriptorFactory.defaultMarker(hue)
            )
        }
    }
}