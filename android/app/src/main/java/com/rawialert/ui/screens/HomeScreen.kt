package com.rawialert.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawialert.ui.theme.*

@Composable
fun HomeScreen(
    onNavigateToBoarding: () -> Unit,
    onNavigateToJourney: () -> Unit,
    onNavigateToDisruptions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Hero Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Navy800),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DirectionsTransit,
                        contentDescription = "Train Icon",
                        tint = RailAmber,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "RawiAlert",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextHigh
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mumbai Local Passenger Assistant",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = RailAmber
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Intelligent Mumbai Local Commuter Guardian",
                    fontSize = 14.sp,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(16.dp))
                // Offline Badge
                Surface(
                    color = SafeGreen.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = "Offline Ready",
                            tint = SafeGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "100% Offline-First Guardian Active",
                            color = SafeGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "ESSENTIAL PASSENGER GUARDIAN",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Module 1 Card: Smart Boarding
        QuickActionCard(
            title = "Smart Boarding Intelligence",
            subtitle = "Verify if train stops at your station. Never board the wrong fast train.",
            icon = Icons.Default.DirectionsTransit,
            accentColor = RailAmber,
            onClick = onNavigateToBoarding
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Module 2 Card: Journey Guardian
        QuickActionCard(
            title = "Offline Journey Guardian",
            subtitle = "GPS proximity alarms, pre-destination buzz, and missed stop detection.",
            icon = Icons.Default.Security,
            accentColor = SafeGreen,
            onClick = onNavigateToJourney
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Module 3 Card: Network Disruptions
        QuickActionCard(
            title = "Network Disruption Intelligence",
            subtitle = "Signal failures, OHE breakage, bunching alerts, and Metro/Road rerouting.",
            icon = Icons.Default.Warning,
            accentColor = CautionYellow,
            onClick = onNavigateToDisruptions
        )
    }
}

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = accentColor)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextHigh)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = subtitle, fontSize = 13.sp, color = TextMuted, lineHeight = 18.sp)
            }
        }
    }
}
