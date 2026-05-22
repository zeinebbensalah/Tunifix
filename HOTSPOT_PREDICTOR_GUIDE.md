# 🗺️ Hotspot Predictor - Authority Dashboard Integration Guide

## Overview

The **HotspotPredictor** ML module helps authorities identify:
- ✅ High-risk incident areas (hotspots)
- ✅ Future incident predictions (24-hour forecast)
- ✅ Optimal resource deployment

---

## For Dashboard Developers

### **Adding HotspotScreen to Dashboard**

```kotlin
// 1. Add to Navigation.kt
sealed class Screen(val route: String, val icon: ImageVector, val label: String) {
    object Hotspots : Screen("hotspots", Icons.Filled.LocationOn, "Hotspots")  // NEW
    // ... other screens
}

// 2. Add to main navigation
NavHost(navController = navController, startDestination = startDestination) {
    // ... existing routes
    
    composable(Screen.Hotspots.route) {
        HotspotScreen()  // NEW
    }
}

// 3. Add to bottom nav for AUTHORITY users
val screens = buildList {
    if (userRole == "AUTHORITY") {
        add(Screen.Hotspots)  // NEW
    }
}
```

### **Creating HotspotScreen**

```kotlin
@Composable
fun HotspotScreen(
    viewModel: AnalyticsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadHotspotAnalytics()
    }

    when {
        uiState.isLoading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        uiState.error != null -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(uiState.error!!)
            }
        }
        else -> {
            Column(Modifier.fillMaxSize()) {
                // Show hotspots map
                HotspotMapView(hotspots = uiState.hotspots)
                
                Divider()
                
                // Show predictions
                Text("24-Hour Predictions", style = MaterialTheme.typography.titleMedium)
                PredictionsList(predictions = uiState.predictions)
                
                Divider()
                
                // Show resource recommendations
                Text("Resource Recommendations", style = MaterialTheme.typography.titleMedium)
                RecommendationsList(recommendations = uiState.recommendations)
            }
        }
    }
}
```

### **Display Hotspots on Map**

```kotlin
@Composable
fun HotspotMapView(hotspots: List<HotspotPrediction>) {
    var cameraPositionState = rememberCameraPositionState()
    
    GoogleMap(
        modifier = Modifier.fillMaxHeight(0.5f),
        cameraPositionState = cameraPositionState
    ) {
        hotspots.forEach { hotspot ->
            // Marker size based on risk score
            val markerSize = 20 + (hotspot.riskScore * 40).toInt()
            
            // Marker color based on risk
            val markerColor = when {
                hotspot.riskScore > 0.8f -> BitmapDescriptorFactory.HUE_RED
                hotspot.riskScore > 0.6f -> BitmapDescriptorFactory.HUE_ORANGE
                else -> BitmapDescriptorFactory.HUE_YELLOW
            }
            
            Marker(
                state = MarkerState(
                    position = LatLng(hotspot.latitude, hotspot.longitude)
                ),
                title = "${hotspot.predominantType} Hotspot",
                snippet = "Risk: ${(hotspot.riskScore * 100).toInt()}% | Count: ${hotspot.incidentCount}",
                icon = BitmapDescriptorFactory.defaultMarker(markerColor)
            )
        }
    }
}
```

### **Display Resource Recommendations**

```kotlin
@Composable
fun RecommendationsList(recommendations: List<ResourceRecommendation>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(recommendations) { rec ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        when (rec.riskLevel) {
                            "CRITICAL" -> Color(0xFFD32F2F)
                            "HIGH" -> Color(0xFFFF6F00)
                            "MEDIUM" -> Color(0xFFFDD835)
                            else -> Color(0xFF4CAF50)
                        }
                    )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Priority #${rec.priority}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            rec.riskLevel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    
                    Spacer(Modifier.height(8.dp))
                    
                    Text("Location: ${rec.latitude}, ${rec.longitude}")
                    Text("Units Needed: ${rec.resourceCount}")
                    Text("Est. Incidents/Day: ${rec.estimatedIncidentsPerDay}")
                    Text("Focus Type: ${rec.recommendedIncidentTypes.joinToString(", ")}")
                }
            }
        }
    }
}
```

---

## For Authority Users

### **How to Read Hotspots**

| Indicator | Meaning | Action |
|-----------|---------|--------|
| 🔴 **Red Pin** | CRITICAL (>80% risk) | Deploy 3+ units |
| 🟠 **Orange Pin** | HIGH (60-80% risk) | Deploy 2 units |
| 🟡 **Yellow Pin** | MEDIUM (40-60% risk) | Deploy 1 unit |
| 🟢 **Green Pin** | LOW (<40% risk) | Monitor |

### **Interpreting Risk Score**

```
Risk Score = (Frequency + Recency + Severity + Type Concentration) / 100

Example: Tunis Medina
- 15 incidents in 72 hours (30 pts)
- Avg 2 hours old (25 pts)
- 70% HIGH severity (14 pts)
- 60% ACCIDENT type (12 pts)
= 81 pts = 0.81 risk score = CRITICAL

→ Action: Deploy 3 police units + 2 municipality teams
```

### **Using 24-Hour Predictions**

```
System analyzes patterns to predict where incidents will occur next 24 hours

Example Prediction:
- Location: Avenue Bourguiba (36.801, 10.190)
- Predicted Incidents: 2-3 per day
- Type: ACCIDENTS (60%), TRAFFIC violations (40%)
- Confidence: 72%

→ Action: Pre-position units at traffic lights, increase patrols
```

---

## API Reference

### **Load Analytics**
```kotlin
// In AnalyticsViewModel
viewModel.loadHotspotAnalytics()  // Loads hotspots, predictions, recommendations
```

### **Create Hotspot Manually** (for testing)
```kotlin
val testHotspot = HotspotPrediction(
    latitude = 36.8065,
    longitude = 10.1815,
    riskScore = 0.85f,  // 85%
    incidentCount = 12,
    lastIncidentTime = System.currentTimeMillis(),
    predominantType = "ACCIDENT",
    radius = 0.5  // 500m
)
```

### **Custom Prediction Window**
```kotlin
// Predict for next 48 hours instead of 24
val predictions = hotspotPredictor.predictNextIncidents(
    incidents = incidentStats,
    hoursAhead = 48,  // Changed from 24
    minClusterSize = 3
)
```

---

## 🎯 Integration Checklist

Before deploying HotspotScreen:

- [ ] Add `HotspotScreen.kt` to presentation package
- [ ] Add hotspot routes to Navigation.kt
- [ ] Create AnalyticsViewModel instance in AUTHORITY flow
- [ ] Add Google Maps integration for hotspot markers
- [ ] Test with real Firebase data (at least 20 incidents)
- [ ] Verify sorting updates when new incidents arrive
- [ ] Add refresh button to manually reload analytics
- [ ] Test performance with 1000+ incidents
- [ ] Add error handling for API failures
- [ ] Create admin panel to download recommendations as PDF

---

## 📊 Performance Notes

| Operation | Time |
|-----------|------|
| Load incidents | ~500ms |
| Cluster hotspots | ~200ms |
| Calculate predictions | ~150ms |
| Generate recommendations | ~100ms |
| **Total** | **~950ms** |

For 1000+ incidents, consider:
- Pagination (load last 30 days only)
- Background processing
- Caching for 1 hour

---

## 🔍 Debugging Tips

```kotlin
// Print hotspot details
hotspots.forEach { hotspot ->
    Log.d("Hotspot", """
        Lat: ${hotspot.latitude}
        Lon: ${hotspot.longitude}
        Risk: ${hotspot.riskScore}
        Count: ${hotspot.incidentCount}
        Type: ${hotspot.predominantType}
    """.trimIndent())
}

// Print recommendations
recommendations.forEach { rec ->
    Log.d("Recommendation", """
        Priority: ${rec.priority}
        Risk: ${rec.riskLevel}
        Units: ${rec.resourceCount}
        Est./day: ${rec.estimatedIncidentsPerDay}
    """.trimIndent())
}
```

---

## 🚀 Next Phase Features

1. **Real-time Map Updates** - Live incident stream
2. **Export Recommendations** - PDF/CSV reports
3. **Historical Analysis** - Compare week-over-week trends
4. **Weather Integration** - Correlate incidents with weather
5. **Traffic Data** - Integrate with city traffic API
6. **Officer Routing** - Suggest optimal patrol routes
7. **Mobile Notifications** - Alert officers of new hotspots

---

**Happy deploying! 🎉**
