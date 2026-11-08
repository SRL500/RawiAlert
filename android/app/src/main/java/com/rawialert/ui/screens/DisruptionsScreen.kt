package com.rawialert.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawialert.ui.theme.*

@Composable
fun DisruptionsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Disruption Intelligence",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextHigh
        )
        Text(
            text = "Verified signal failures, power cuts, and graph-calculated alternative routes.",
            fontSize = 13.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Sample Verified Incident Card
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
                    Surface(
                        color = CautionYellow.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "CENTRAL LINE - FAST TRACK",
                            color = CautionYellow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(text = "12 min ago", color = TextMuted, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Signal Aspect Automation Failure (Vikhroli - Bhandup)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextHigh
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Automatic failsafe active due to relay circuit disruption. Fast trains regulated and running via Slow line with +25 min delay.",
                    fontSize = 13.sp,
                    color = TextMuted,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = Navy700.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Source: Simulated Control Room Feed (Demonstration)",
                        color = RailAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "RECOMMENDED ALTERNATIVE ROUTE",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Alternative Route Recommendation Card
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.AltRoute, contentDescription = null, tint = RailAmber)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Ghatkopar Metro Line 1 Diversion",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextHigh
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "1. Detrain at Ghatkopar Station\n2. Transfer to Mumbai Metro Line 1 towards Versova\n3. Alight at Andheri Station and board Western Line train",
                    fontSize = 13.sp,
                    color = TextMuted,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Estimated Time: 42 mins (Avoids 60 min rail blockage)",
                    color = SafeGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
