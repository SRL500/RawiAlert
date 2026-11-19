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
import com.rawialert.ui.viewmodel.RailwayViewModel

@Composable
fun SimulationScreen(viewModel: RailwayViewModel) {
    val scenarios by viewModel.simulationScenarios.collectAsState()
    val simResult by viewModel.simulationResult.collectAsState()
    val isRunning by viewModel.isSimulationRunning.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    var selectedScenarioId by remember { mutableStateOf("HIST_2026_10_26_KANJURMARG_BHANDUP") }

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
            text = "Disruption injection sandbox & historical case study replay engine.",
            fontSize = 12.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Scenario Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Navy800),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Surface(color = AlertRed.copy(alpha = 0.25f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "HISTORICAL CASE STUDY (SIMULATED)",
                        color = AlertRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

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
                        onClick = { viewModel.runSimulation(selectedScenarioId) },
                        enabled = !isRunning,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = if (simResult != null) SafeGreen else RailAmber),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Navy900, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Navy900)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (simResult != null) "Injected" else "Run Simulation",
                            color = Navy900,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.resetSimulation() },
                        enabled = !isRunning,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = RailAmber)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Reset", color = TextHigh)
                    }
                }
            }
        }

        // Error message display
        if (errorMsg != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AlertRed.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = errorMsg ?: "",
                    color = AlertRed,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Live Simulation Results
        if (simResult != null) {
            Spacer(modifier = Modifier.height(20.dp))
            val result = simResult!!

            Text(
                text = "SIMULATION TELEMETRY & NETWORK IMPACT",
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
                    Text(
                        text = "Status: ${result.status} (Scenario: ${result.scenarioId})",
                        fontWeight = FontWeight.Bold,
                        color = RailAmber,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Blocked Tracks: ${result.blockedTracks.joinToString(", ")}", color = AlertRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Delayed Sections: ${result.delayedSections.joinToString(", ")}", color = CautionYellow, fontSize = 12.sp)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Cascading Effects:", fontWeight = FontWeight.Bold, color = TextHigh, fontSize = 12.sp)
                    result.cascadingEffects.forEach { eff ->
                        Text(text = "• [${eff.zone}] ${eff.impact}", color = TextMuted, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Verified Historical Facts:", fontWeight = FontWeight.Bold, color = SafeGreen, fontSize = 12.sp)
                    result.verifiedFacts.forEach { fact ->
                        Text(text = "✓ $fact", color = TextHigh, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Simulated Mathematical Assumptions:", fontWeight = FontWeight.Bold, color = RailAmber, fontSize = 12.sp)
                    result.simulatedAssumptions.forEach { asm ->
                        Text(text = "⚠ $asm", color = TextMuted, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = Navy700.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Safety Notice: ${result.simulationNotes}",
                            color = TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}
