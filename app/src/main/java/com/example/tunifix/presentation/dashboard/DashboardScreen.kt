package com.tunifix.app.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tunifix.app.data.model.IncidentStatus
import com.tunifix.app.data.model.IncidentType

@Composable
fun DashboardScreen(viewModel: DashboardViewModel = viewModel()) {
    var selectedType by remember { mutableStateOf<IncidentType?>(null) }
    var selectedStatus by remember { mutableStateOf<IncidentStatus?>(null) }
    var sortBy by remember { mutableStateOf("sos") }
    
    val filtered = viewModel.filteredIncidents(selectedType, selectedStatus)
    val sorted = when(sortBy) {
        "sos" -> viewModel.sortedIncidents("sos")
        "fraud" -> viewModel.sortedIncidents("fraud")
        "confidence" -> viewModel.sortedIncidents("confidence")
        else -> viewModel.sortedIncidents("newest")
    }.let { incidents ->
        incidents.filter { incident ->
            (selectedType == null || incident.type == selectedType) &&
                    (selectedStatus == null || incident.status == selectedStatus)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            "Authority Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )

        // ── Sorting Options ──
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(listOf("SOS Priority" to "sos", "High Fraud" to "fraud", "AI Confidence" to "confidence", "Newest" to "newest")) { (label, value) ->
                FilterChip(
                    selected = sortBy == value,
                    onClick = { sortBy = value },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ── Type Filters ──
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(IncidentType.values()) { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = if (selectedType == type) null else type },
                    label = { Text(type.name) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        // ── Status Filters ──
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(IncidentStatus.values()) { status ->
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = if (selectedStatus == status) null else status },
                    label = { Text(status.name) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        // ── Incident List ──
        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            items(sorted, key = { it.id }) { incident ->
                IncidentCard(incident, viewModel)
            }
        }
    }
}

@Composable
fun IncidentCard(incident: com.tunifix.app.data.model.Incident, viewModel: DashboardViewModel) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                incident.isSos -> Color(0xFFFFEBEE)
                incident.fraudScore > 70 -> Color(0xFFFFF3E0)
                incident.isDuplicate -> Color(0xFFF3E5F5)
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            // ── Header with Icons ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(incident.type.name, style = MaterialTheme.typography.titleMedium)
                        
                        // SOS Badge
                        if (incident.isSos) {
                            Spacer(Modifier.width(8.dp))
                            AssistChip(
                                onClick = { },
                                label = { Text("🚨 SOS", style = MaterialTheme.typography.labelSmall) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xFFD32F2F),
                                    labelColor = Color.White
                                ),
                                border = null
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(incident.description, style = MaterialTheme.typography.bodyMedium)

            // ── AI Insights ──
            if (incident.aiConfidence > 0) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        )
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "AI Detected: ${incident.aiDetectedType}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Confidence: ${(incident.aiConfidence * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (incident.aiConfidence > 0.7) Color(0xFF4CAF50) else Color(0xFFFFA726)
                        )
                    }

                    // Fraud Score
                    if (incident.fraudScore > 0) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Fraud Score: ${incident.fraudScore.toInt()}/100",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (incident.fraudScore > 70) {
                                Text(
                                    "⚠️ FLAGGED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD32F2F)
                                )
                            }
                        }
                    }

                    // Duplicate Warning
                    if (incident.isDuplicate && incident.duplicateOfId != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "📋 Possible duplicate (${(incident.duplicateSimilarity * 100).toInt()}% match)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9C27B0)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Status: ${incident.status.name}", style = MaterialTheme.typography.bodySmall)

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.updateStatus(incident.id, IncidentStatus.VERIFIED) },
                    modifier = Modifier.weight(1f)
                ) { Text("Verify") }
                Button(
                    onClick = { viewModel.updateStatus(incident.id, IncidentStatus.RESOLVED) },
                    modifier = Modifier.weight(1f)
                ) { Text("Resolve") }
            }
        }
    }
}
