package com.rawialert.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawialert.ui.theme.*

@Composable
fun SimulationScreen() {
    var isSimRunning by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Science, contentDescription = null, tint = RailAmber)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Railway Network Simulator",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextHigh
            )
        }
        Text(
            text = "Digital twin disruption injection and historical replay engine.",
            fontSize = 13.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Scenario Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Navy800),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Surface(color = AlertRed.copy(alpha = 0.25f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "HISTORICAL CASE STUDY",
                        color = AlertRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Kanjurmarg-Bhandup Relay Fire & Thane OHE Failure (Oct 26, 2026)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextHigh
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Reconstruction: Relay room fire triggers automatic failsafe signal reds on Fast lines between Vikhroli-Bhandup, compounded by an OHE wire breakdown between Thane-Mulund.",
                    fontSize = 13.sp,
                    color = TextMuted,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { isSimRunning = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isSimRunning) SafeGreen else RailAmber),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Navy900)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = if (isSimRunning) "Injected" else "Run Simulation", color = Navy900, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { isSimRunning = false },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextHigh)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Reset")
                    }
                }
            }
        }

        if (isSimRunning) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "SIMULATION TOPOLOGY IMPACT",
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
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "• VK - BND (Fast Track): BLOCKED (Signal Relay Failure, +60 min delay)", color = AlertRed, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "• MLND - TNA (Slow Track): Speed restricted to 15 km/h (+35 min delay)", color = CautionYellow, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "• CLA - GC: Upstream train bunching detected (Headway 22 mins)", color = TextHigh, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(color = SafeGreen.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "Rerouting active: Diverting passengers via Ghatkopar Metro Line 1 & Western Railway",
                            color = SafeGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
