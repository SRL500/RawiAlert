package com.rawialert.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawialert.ui.theme.*
import com.rawialert.ui.viewmodel.RailwayViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisruptionsScreen(viewModel: RailwayViewModel) {
    val liveDisruptions by viewModel.liveDisruptions.collectAsState()
    val localDisruptions by viewModel.localDisruptions.collectAsState()
    val isLoadingDisruptions by viewModel.isLoadingDisruptions.collectAsState()
    val stations by viewModel.stations.collectAsState()
    val altRoutesResponse by viewModel.alternativeRoutes.collectAsState()
    val isLoadingRoutes by viewModel.isLoadingRoutes.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    var originCode by remember { mutableStateOf("GC") }
    var destCode by remember { mutableStateOf("TNA") }
    var originExpanded by remember { mutableStateOf(false) }
    var destExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Disruption Intelligence",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextHigh
                )
                Text(
                    text = "Source-attributed railway incidents & alternative multi-modal routing.",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
            IconButton(onClick = { viewModel.loadDisruptions() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh Disruptions",
                    tint = RailAmber
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoadingDisruptions) {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RailAmber)
            }
        } else if (liveDisruptions.isEmpty() && localDisruptions.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "All suburban corridors operating on schedule. No active blockages.",
                        color = SafeGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            val displayDisruptions = if (liveDisruptions.isNotEmpty()) liveDisruptions else null

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (displayDisruptions != null) {
                    displayDisruptions.forEach { inc ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isBlocked = inc.isTrackBlocked
                                    Surface(
                                        color = if (isBlocked) AlertRed.copy(alpha = 0.2f) else CautionYellow.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${inc.corridorId} - ${inc.trackAffected}",
                                            color = if (isBlocked) AlertRed else CautionYellow,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "+${inc.estimatedDelayMin} min delay",
                                        color = RailAmber,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "${inc.incidentType} (${inc.fromStationCode} - ${inc.toStationCode})",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextHigh
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = inc.description,
                                    fontSize = 13.sp,
                                    color = TextMuted,
                                    lineHeight = 18.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Source category badge
                                    val categoryLabel = when (inc.sourceCategory) {
                                        "OFFICIAL" -> "Official"
                                        "VERIFIED_FEED" -> "Verified Feed"
                                        "PASSENGER_REPORT" -> "Passenger Report"
                                        "HISTORICAL_SIMULATION" -> "Simulated"
                                        else -> inc.sourceCategory
                                    }
                                    val categoryColor = when (inc.sourceCategory) {
                                        "OFFICIAL" -> SafeGreen
                                        "VERIFIED_FEED" -> RailAmber
                                        "PASSENGER_REPORT" -> CautionYellow
                                        "HISTORICAL_SIMULATION" -> TextMuted
                                        else -> TextMuted
                                    }
                                    Surface(
                                        color = categoryColor.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = categoryLabel,
                                            color = categoryColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        color = Navy700.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Source: ${inc.sourceAttribution}",
                                            color = RailAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Render local cached disruptions from Room
                    if (localDisruptions.isNotEmpty()) {
                        val latestTimestamp = localDisruptions.maxOf { it.timestamp }
                        val minutesAgo = ((System.currentTimeMillis() - latestTimestamp) / 60000).coerceAtLeast(0)
                        val freshnessText = when {
                            minutesAgo < 1 -> "just now"
                            minutesAgo < 60 -> "$minutesAgo min ago"
                            minutesAgo < 1440 -> "${minutesAgo / 60}h ${minutesAgo % 60}m ago"
                            else -> "${minutesAgo / 1440}d ago"
                        }
                        Text(
                            text = "⏱ Last updated: $freshnessText (offline cache)",
                            color = CautionYellow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    localDisruptions.forEach { inc ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "[CACHED] ${inc.corridorId} - ${inc.incidentType}",
                                    fontWeight = FontWeight.Bold,
                                    color = CautionYellow,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = inc.description, color = TextMuted, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = "Source: ${inc.sourceAttribution}", color = RailAmber, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Alternative Route Calculator Card
        Text(
            text = "CALCULATE DISRUPTION-AWARE ALTERNATIVE ROUTE",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Origin
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Origin", fontSize = 11.sp, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        ExposedDropdownMenuBox(
                            expanded = originExpanded,
                            onExpandedChange = { originExpanded = !originExpanded }
                        ) {
                            OutlinedTextField(
                                value = originCode,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = originExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextHigh,
                                    unfocusedTextColor = TextHigh,
                                    focusedBorderColor = RailAmber,
                                    unfocusedBorderColor = Navy700
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = originExpanded,
                                onDismissRequest = { originExpanded = false }
                            ) {
                                stations.forEach { stn ->
                                    DropdownMenuItem(
                                        text = { Text("${stn.stationCode} - ${stn.nameEn}") },
                                        onClick = {
                                            originCode = stn.stationCode
                                            originExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Destination
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Destination", fontSize = 11.sp, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        ExposedDropdownMenuBox(
                            expanded = destExpanded,
                            onExpandedChange = { destExpanded = !destExpanded }
                        ) {
                            OutlinedTextField(
                                value = destCode,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = destExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextHigh,
                                    unfocusedTextColor = TextHigh,
                                    focusedBorderColor = RailAmber,
                                    unfocusedBorderColor = Navy700
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = destExpanded,
                                onDismissRequest = { destExpanded = false }
                            ) {
                                stations.forEach { stn ->
                                    DropdownMenuItem(
                                        text = { Text("${stn.stationCode} - ${stn.nameEn}") },
                                        onClick = {
                                            destCode = stn.stationCode
                                            destExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { viewModel.calculateAlternativeRoutes(originCode, destCode) },
                    enabled = !isLoadingRoutes,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = RailAmber),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isLoadingRoutes) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Navy900, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(imageVector = Icons.AutoMirrored.Filled.AltRoute, contentDescription = null, tint = Navy900)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(text = "Compute Disruption Bypass Routes", color = Navy900, fontWeight = FontWeight.Bold)
                }

                if (!errorMsg.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = errorMsg!!, color = AlertRed, fontSize = 12.sp)
                }
            }
        }

        // Display Calculated Routes
        if (altRoutesResponse != null) {
            Spacer(modifier = Modifier.height(16.dp))
            val res = altRoutesResponse!!

            if (res.impactSummary != null) {
                Surface(
                    color = CautionYellow.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Impact: ${res.impactSummary}",
                        color = CautionYellow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            res.recommendedRoutes.forEach { route ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = route.title, fontWeight = FontWeight.Bold, color = TextHigh, fontSize = 15.sp)
                            Text(text = "${route.totalTravelTimeMin} min", fontWeight = FontWeight.Bold, color = SafeGreen, fontSize = 14.sp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Distance: ${route.totalDistanceKm} km • Transfers: ${route.transfersCount} • Risk: ${route.riskLevel}",
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Itinerary Steps:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RailAmber)
                        Spacer(modifier = Modifier.height(4.dp))
                        route.steps.forEach { step ->
                            Text(
                                text = "${step.stepSequence}. [${step.mode}] ${step.instruction} (${step.estimatedTimeMin} min)",
                                color = TextHigh,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
