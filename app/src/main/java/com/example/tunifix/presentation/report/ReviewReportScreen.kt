package com.tunifix.app.presentation.report

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tunifix.app.data.model.IncidentType
import com.tunifix.app.data.model.Severity

@Composable
fun ReviewReportScreen(
    reviewData: ReviewReportData,
    onSubmit: (type: IncidentType, severity: Severity, description: String) -> Unit,
    onEdit: () -> Unit,
    isLoading: Boolean = false
) {
    var editedType by remember { mutableStateOf(reviewData.detectedType) }
    var editedSeverity by remember { mutableStateOf(reviewData.suggestedSeverity) }
    var editedDescription by remember { mutableStateOf(reviewData.suggestedDescription) }
    var isEditing by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 88.dp) // Leave room for bottom buttons
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Text(
                "Review Report",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Photo Preview
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = reviewData.photoUri,
                        contentDescription = "Captured incident photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        onError = { error ->
                            android.util.Log.e("ReviewReportScreen", "AsyncImage error: ${error.result.throwable?.message}", error.result.throwable)
                        },
                        onLoading = {
                            android.util.Log.d("ReviewReportScreen", "Loading image: ${reviewData.photoUri}")
                        },
                        onSuccess = {
                            android.util.Log.d("ReviewReportScreen", "Image loaded successfully")
                        }
                    )
                }
            }

            // AI Analysis Summary
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4FF))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "AI Analysis",
                            tint = Color(0xFF2196F3),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "AI Analysis (${(reviewData.aiConfidence * 100).toInt()}% confident)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        "Category: ${editedType.name}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Urgency: ${editedSeverity.name}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Location & Timestamp Info
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Location & Time",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    
                    Text(
                        "Latitude: ${String.format("%.6f", reviewData.latitude)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Longitude: ${String.format("%.6f", reviewData.longitude)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Time: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(reviewData.timestamp))}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Description Section
            if (!isEditing) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Description",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = { isEditing = true }) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        
                        Text(
                            editedDescription,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                // Edit Mode
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Edit Details",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Type Selection
                        Text("Category", style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            IncidentType.values().forEach { type ->
                                FilterChip(
                                    selected = editedType == type,
                                    onClick = { editedType = type },
                                    label = { Text(type.name, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        // Severity Selection
                        Text("Urgency", style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Severity.values().forEach { severity ->
                                FilterChip(
                                    selected = editedSeverity == severity,
                                    onClick = { editedSeverity = severity },
                                    label = { Text(severity.name, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        // Description Text Field
                        Text("Description", style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = editedDescription,
                            onValueChange = { editedDescription = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp),
                            minLines = 4,
                            label = { Text("Add more details...") }
                        )

                        // Save Changes Button
                        Button(
                            onClick = { isEditing = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Changes")
                        }
                    }
                }
            }
        }

        // Pinned Action Buttons
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = !isLoading
                ) {
                    Text("Take New Photo")
                }

                Button(
                    onClick = {
                        onSubmit(editedType, editedSeverity, editedDescription)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = !isLoading && editedDescription.isNotBlank()
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White
                        )
                    } else {
                        Text("Submit Report")
                    }
                }
            }
        }
    }
}
