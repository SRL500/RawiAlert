package com.rawialert.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.material3.MenuAnchorType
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
fun CommunityReportScreen(viewModel: RailwayViewModel) {
    val stations by viewModel.stations.collectAsState()
    val reportFeed by viewModel.reportFeed.collectAsState()
    val isSubmitting by viewModel.isSubmittingReport.collectAsState()
    val isLoadingReports by viewModel.isLoadingReports.collectAsState()
    val submissionStatus by viewModel.reportSubmissionStatus.collectAsState()

    var selectedStationCode by remember { mutableStateOf("DR") }
    var stationDropdownExpanded by remember { mutableStateOf(false) }
    var selectedCorridorId by remember { mutableStateOf("CR_MAIN") }
    var reportCategory by remember { mutableStateOf("OVERCROWDING") }
    var descriptionText by remember { mutableStateOf("") }

    val categories = listOf(
        "OVERCROWDING" to "Crowd",
        "DELAY" to "Delay",
        "UNANNOUNCED_HALT" to "Halt",
        "TRACK_HAZARD" to "Hazard"
    )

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
                    text = "Passenger Intelligence Layer",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextHigh
                )
                Text(
                    text = "Crowdsourced incident reports with Bayesian corroboration.",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
            IconButton(onClick = { viewModel.loadReportFeed() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh Feed",
                    tint = RailAmber
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Submission Card
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "CONTRIBUTE INCIDENT REPORT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = RailAmber,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Station Selection Dropdown
                Text(text = "Incident Station", fontSize = 12.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                ExposedDropdownMenuBox(
                    expanded = stationDropdownExpanded,
                    onExpandedChange = { stationDropdownExpanded = !stationDropdownExpanded }
                ) {
                    val stnObj = stations.find { it.stationCode == selectedStationCode }
                    val stnLabel = if (stnObj != null) "${stnObj.nameEn} (${stnObj.stationCode})" else selectedStationCode

                    OutlinedTextField(
                        value = stnLabel,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stationDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextHigh,
                            unfocusedTextColor = TextHigh,
                            focusedBorderColor = RailAmber,
                            unfocusedBorderColor = Navy700
                        )
                    )

                    ExposedDropdownMenu(
                        expanded = stationDropdownExpanded,
                        onDismissRequest = { stationDropdownExpanded = false }
                    ) {
                        stations.forEach { stn ->
                            DropdownMenuItem(
                                text = { Text("${stn.nameEn} (${stn.stationCode})") },
                                onClick = {
                                    selectedStationCode = stn.stationCode
                                    selectedCorridorId = if (stn.zone == "WR") "WR_MAIN" else "CR_MAIN"
                                    stationDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Category Chips
                Text(text = "Category", fontSize = 12.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { (cat, label) ->
                        FilterChip(
                            selected = reportCategory == cat,
                            onClick = { reportCategory = cat },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RailAmber,
                                selectedLabelColor = Navy900
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Description Field
                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    label = { Text("Describe observation (e.g., train stopped between stations)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextHigh,
                        unfocusedTextColor = TextHigh,
                        focusedBorderColor = RailAmber,
                        unfocusedBorderColor = Navy700
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Submit Button
                Button(
                    onClick = {
                        val stnObj = stations.find { it.stationCode == selectedStationCode }
                        viewModel.submitPassengerReport(
                            stationCode = selectedStationCode,
                            corridorId = selectedCorridorId,
                            category = reportCategory,
                            description = descriptionText,
                            latitude = stnObj?.latitude,
                            longitude = stnObj?.longitude
                        )
                        descriptionText = ""
                    },
                    enabled = !isSubmitting && descriptionText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = RailAmber),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Navy900,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Submitting...", color = Navy900, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Navy900)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Submit Report", color = Navy900, fontWeight = FontWeight.Bold)
                    }
                }

                if (!submissionStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = submissionStatus!!,
                        color = if (submissionStatus!!.contains("failed", ignoreCase = true)) AlertRed else SafeGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "LIVE ACTIVE COMMUTER FEED (${reportFeed.size} REPORTS)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (isLoadingReports) {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RailAmber)
            }
        } else if (reportFeed.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No active passenger incidents reported. Network operating normally.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                reportFeed.forEach { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val isCorroborated = item.status == "CORROBORATED"
                                Surface(
                                    color = if (isCorroborated) SafeGreen.copy(alpha = 0.2f) else CautionYellow.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = if (isCorroborated) "CORROBORATED (${item.corroborationCount} COMMUTERS)" else "PENDING CORROBORATION",
                                        color = if (isCorroborated) SafeGreen else CautionYellow,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${item.stationCode} • Reliability: ${(item.reliabilityScore * 100).toInt()}%",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "[${item.incidentCategory}] ${item.userDescription}",
                                color = TextHigh,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
