package com.rawialert.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawialert.ui.theme.*
import com.rawialert.ui.viewmodel.RailwayViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartBoardingScreen(viewModel: RailwayViewModel) {
    val stations by viewModel.stations.collectAsState()
    val boardingResult by viewModel.boardingResult.collectAsState()
    val isLoadingBoarding by viewModel.isLoadingBoarding.collectAsState()

    var selectedOrigin by remember { mutableStateOf("CSMT") }
    var selectedDest by remember { mutableStateOf("NHU") } // Default Nahur to demo Fast skip
    var selectedService by remember { mutableStateOf("CR_FAST_DOWN") }

    val serviceOptions = listOf(
        "CR_FAST_DOWN" to "Central Fast (Down: CSMT -> KYN)",
        "CR_SLOW_DOWN" to "Central Slow (Down: CSMT -> KYN)",
        "WR_FAST_DOWN" to "Western Fast (Down: CCG -> VR)",
        "WR_SLOW_DOWN" to "Western Slow (Down: CCG -> VR)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Smart Boarding Intelligence",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextHigh
        )
        Text(
            text = "Verify whether this train stops at your destination before boarding.",
            fontSize = 13.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Station Selection Card
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "1. ORIGIN STATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RailAmber)
                Spacer(modifier = Modifier.height(4.dp))
                StationDropdown(
                    label = "Origin",
                    currentSelection = selectedOrigin,
                    stations = stations.map { it.stationCode to "${it.nameEn} (${it.stationCode})" },
                    onSelect = { selectedOrigin = it }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "2. DESTINATION STATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RailAmber)
                Spacer(modifier = Modifier.height(4.dp))
                StationDropdown(
                    label = "Destination",
                    currentSelection = selectedDest,
                    stations = stations.map { it.stationCode to "${it.nameEn} (${it.stationCode})" },
                    onSelect = { selectedDest = it }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "3. TRAIN SERVICE TYPE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RailAmber)
                Spacer(modifier = Modifier.height(4.dp))
                StationDropdown(
                    label = "Service Type",
                    currentSelection = selectedService,
                    stations = serviceOptions,
                    onSelect = { selectedService = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        viewModel.verifyBoarding(selectedService, selectedOrigin, selectedDest)
                    },
                    enabled = !isLoadingBoarding,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = RailAmber),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isLoadingBoarding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Navy900,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(text = "Verify Boarding Decision", color = Navy900, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Verification Result Card
        boardingResult?.let { result ->
            if (result.warningFlag) {
                // Warning Card: SKIPS DESTINATION
                Card(
                    colors = CardDefaults.cardColors(containerColor = AlertRed.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Alert",
                            tint = AlertRed,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "DO NOT BOARD THIS TRAIN!",
                                color = AlertRed,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result.warningMessage ?: "This service skips your destination.",
                                color = TextHigh,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Recommendation: Wait for a SLOW local train on Platform 1/2.",
                                color = CautionYellow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                // Safe Card: STOPS AT DESTINATION
                Card(
                    colors = CardDefaults.cardColors(containerColor = SafeGreen.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Safe",
                            tint = SafeGreen,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "SAFE TO BOARD",
                                color = SafeGreen,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "This ${result.serviceType} service is scheduled to halt at ${result.destinationCode}.",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDropdown(
    label: String,
    currentSelection: String,
    stations: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val displayLabel = stations.find { it.first == currentSelection }?.second ?: currentSelection

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = displayLabel,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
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
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            stations.forEach { item ->
                DropdownMenuItem(
                    text = { Text(text = item.second) },
                    onClick = {
                        onSelect(item.first)
                        expanded = false
                    }
                )
            }
        }
    }
}
