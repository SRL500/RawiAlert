package com.rawialert.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawialert.domain.model.AlertLevel
import com.rawialert.ui.theme.*
import com.rawialert.ui.viewmodel.RailwayViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyGuardianScreen(viewModel: RailwayViewModel) {
    val progress by viewModel.activeProgress.collectAsState()
    val isJourneyActive by viewModel.isJourneyActive.collectAsState()
    val stations by viewModel.stations.collectAsState()

    var originCode by remember { mutableStateOf("CSMT") }
    var targetDestCode by remember { mutableStateOf("TNA") }
    var originExpanded by remember { mutableStateOf(false) }
    var destExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val originStation = stations.find { it.stationCode == originCode }
    val destStation = stations.find { it.stationCode == targetDestCode }

    val corridorInfo = remember(originStation, destStation) {
        if (originStation == null || destStation == null) {
            "Select Origin & Destination"
        } else if (originStation.zone == destStation.zone) {
            if (originStation.zone == "CR") "Central Railway (Main Line)" else "Western Railway (Main Line)"
        } else {
            "Cross-Network Interchange (via Dadar Hub)"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Offline Journey Guardian",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextHigh
        )
        Text(
            text = "Autonomous GPS geofencing & destination alerts without mobile internet.",
            fontSize = 12.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Active Monitor Status Card
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pulse Indicator
                Surface(
                    color = if (isJourneyActive) SafeGreen.copy(alpha = 0.2f) else Navy700.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = if (isJourneyActive) SafeGreen else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isJourneyActive) "GUARDIAN ACTIVE (FOREGROUND)" else "STANDBY (READY)",
                            color = if (isJourneyActive) SafeGreen else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Distance Display
                Text(
                    text = if (progress != null) "${String.format("%.1f", progress!!.distanceRemainingKm)} km" else "-- km",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RailAmber
                )
                Text(
                    text = "Distance to Destination",
                    fontSize = 13.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Alert Level Pill
                val (badgeColor, badgeText) = when (progress?.alertLevel) {
                    AlertLevel.DESTINATION_ARRIVED -> SafeGreen to "ARRIVED AT DESTINATION"
                    AlertLevel.PRE_DESTINATION_APPROACHING -> CautionYellow to "PRE-DESTINATION ALERT (<= 2 KM)"
                    AlertLevel.MISSED_STOP -> AlertRed to "WARNING: DESTINATION MISSED"
                    AlertLevel.NORMAL_PROGRESS -> Navy700 to "EN ROUTE"
                    else -> Navy700 to "AWAITING GPS FIX"
                }

                Surface(
                    color = badgeColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                progress?.alertMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = msg,
                        fontSize = 13.sp,
                        color = TextHigh,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Controls Card
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "JOURNEY PARAMETERS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = RailAmber,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Origin Dropdown
                Text(text = "Origin Boarding Station", fontSize = 11.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                ExposedDropdownMenuBox(
                    expanded = originExpanded,
                    onExpandedChange = { if (!isJourneyActive) originExpanded = !originExpanded }
                ) {
                    val originLabel = originStation?.let { "${it.nameEn} (${it.stationCode})" } ?: originCode
                    OutlinedTextField(
                        value = originLabel,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !isJourneyActive,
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
                                text = { Text("${stn.nameEn} (${stn.stationCode}) - ${stn.zone}") },
                                onClick = {
                                    originCode = stn.stationCode
                                    originExpanded = false
                                    validationError = null
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Destination Dropdown
                Text(text = "Target Destination Station", fontSize = 11.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                ExposedDropdownMenuBox(
                    expanded = destExpanded,
                    onExpandedChange = { if (!isJourneyActive) destExpanded = !destExpanded }
                ) {
                    val destLabel = destStation?.let { "${it.nameEn} (${it.stationCode})" } ?: targetDestCode
                    OutlinedTextField(
                        value = destLabel,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !isJourneyActive,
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
                                text = { Text("${stn.nameEn} (${stn.stationCode}) - ${stn.zone}") },
                                onClick = {
                                    targetDestCode = stn.stationCode
                                    destExpanded = false
                                    validationError = null
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Corridor Badge
                Surface(
                    color = Navy700.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Corridor: $corridorInfo",
                        color = RailAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = validationError!!, color = AlertRed, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!isJourneyActive) {
                    Button(
                        onClick = {
                            if (originCode == targetDestCode) {
                                validationError = "Origin and destination cannot be identical."
                                return@Button
                            }
                            val stn = destStation
                            if (stn == null) {
                                validationError = "Destination station not found in offline database."
                                return@Button
                            }
                            validationError = null
                            viewModel.startJourneyGuardian(
                                originCode = originCode,
                                destinationCode = stn.stationCode,
                                destinationName = stn.nameEn,
                                lat = stn.latitude,
                                lon = stn.longitude
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Navy900)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Start Guardian Monitoring", color = Navy900, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { viewModel.stopJourneyGuardian() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Stop, contentDescription = null, tint = TextHigh)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Stop Guardian Service", color = TextHigh, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
