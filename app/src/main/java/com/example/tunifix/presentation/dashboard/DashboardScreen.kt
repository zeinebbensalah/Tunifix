package com.tunifix.app.presentation.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tunifix.app.data.model.IncidentStatus
import com.tunifix.app.data.model.IncidentType

@Composable
fun DashboardScreen(viewModel: DashboardViewModel = viewModel()) {
    var selectedType by remember { mutableStateOf<IncidentType?>(null) }
    var selectedStatus by remember { mutableStateOf<IncidentStatus?>(null) }
    val filtered = viewModel.filteredIncidents(selectedType, selectedStatus)

    Column(Modifier.fillMaxSize()) {
        Text(
            "Authority Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )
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
        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            items(filtered, key = { it.id }) { incident ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(incident.type.name, style = MaterialTheme.typography.titleMedium)
                        Text(incident.description, style = MaterialTheme.typography.bodyMedium)
                        Text("Status: ${incident.status.name}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.updateStatus(incident.id, IncidentStatus.VERIFIED) }
                            ) { Text("Verify") }
                            Button(
                                onClick = { viewModel.updateStatus(incident.id, IncidentStatus.RESOLVED) }
                            ) { Text("Resolve") }
                        }
                    }
                }
            }
        }
    }
}