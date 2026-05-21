package com.tunifix.app.presentation.map

import android.preference.PreferenceManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tunifix.app.util.Constants
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun MapScreen(
    viewModel: MapViewModel = viewModel()
) {
    val incidents by viewModel.incidents.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // ─────────────────────────────────────────────
    // INIT OSMDROID (ONLY ONCE)
    // ─────────────────────────────────────────────
    LaunchedEffect(Unit) {
        Configuration.getInstance().load(
            context,
            PreferenceManager.getDefaultSharedPreferences(context)
        )
        Configuration.getInstance().userAgentValue = context.packageName

        // 🔥 IMPORTANT FIX: load data
        viewModel.loadIncidents()
    }

    Box(modifier = Modifier.fillMaxSize()) {

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->

                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)

                    controller.setZoom(Constants.MAP_DEFAULT_ZOOM.toDouble())

                    controller.setCenter(
                        GeoPoint(
                            Constants.MAP_DEFAULT_LAT,
                            Constants.MAP_DEFAULT_LNG
                        )
                    )

                    setScrollableAreaLimitLatitude(37.5, 30.2, 0)
                    setScrollableAreaLimitLongitude(7.5, 11.6, 0)
                }
            },

            update = { mapView ->

                // ─────────────────────────────────────
                // SAFE MARKER CLEARING (FIX)
                // ─────────────────────────────────────
                mapView.overlays.clear()

                // ─────────────────────────────────────
                // ADD MARKERS
                // ─────────────────────────────────────
                incidents.forEach { incident ->

                    // 🔥 FIX: skip invalid coordinates
                    if (incident.latitude == 0.0 && incident.longitude == 0.0) return@forEach

                    val marker = Marker(mapView).apply {

                        position = GeoPoint(
                            incident.latitude,
                            incident.longitude
                        )

                        title = incident.type.name

                        snippet = "[${incident.severity}] ${incident.description}"

                        setAnchor(
                            Marker.ANCHOR_CENTER,
                            Marker.ANCHOR_BOTTOM
                        )
                    }

                    mapView.overlays.add(marker)
                }

                mapView.invalidate()
            }
        )

        // OSM attribution
        Text(
            text = "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
        )
    }
}