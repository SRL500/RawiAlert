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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawialert.domain.model.AlertLevel
import com.rawialert.ui.theme.*
import com.rawialert.ui.viewmodel.RailwayViewModel

@Composable
fun JourneyGuardianScreen(viewModel: RailwayViewModel) {
    val progress by viewModel.activeProgress.collectAsState()
    val isJourneyActive by viewModel.isJourneyActive.collectAsState()
    val stations by viewModel.stations.collectAsState()

    var targetDestCode by remember { mutableStateOf("TNA") }
    val destStation = stations.find { it.stationCode == targetDestCode }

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
            fontSize = 13.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(20.dp))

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

                Spacer(modifier = Modifier.height(24.dp))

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

                Spacer(modifier = Modifier.height(20.dp))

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
                Text(text = "DESTINATION STATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RailAmber)
                Spacer(modifier = Modifier.height(8.dp))
                StationDropdown(
                    label = "Target Destination",
                    currentSelection = targetDestCode,
                    stations = stations.map { it.stationCode to "${it.nameEn} (${it.stationCode})" },
                    onSelect = { targetDestCode = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (!isJourneyActive) {
                    Button(
                        onClick = {
                            val stn = destStation ?: return@Button
                            viewModel.startJourneyGuardian("CSMT", stn.stationCode, stn.nameEn, stn.latitude, stn.longitude)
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
