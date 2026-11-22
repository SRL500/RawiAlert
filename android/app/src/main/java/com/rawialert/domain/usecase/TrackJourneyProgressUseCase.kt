package com.rawialert.domain.usecase

import com.rawialert.domain.model.AlertLevel
import com.rawialert.domain.model.JourneyProgress
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class TrackJourneyProgressUseCase {

    private var minDistanceRecordedKm: Double = Double.MAX_VALUE
    private var initialDistanceKm: Double = -1.0
    private var consecutiveOvershootReadings: Int = 0
    private var consecutiveDivergenceReadings: Int = 0
    private var hasLatchedArrival: Boolean = false

    fun reset() {
        minDistanceRecordedKm = Double.MAX_VALUE
        initialDistanceKm = -1.0
        consecutiveOvershootReadings = 0
        consecutiveDivergenceReadings = 0
        hasLatchedArrival = false
    }

    fun evaluateProgress(
        journeyId: String,
        originCode: String,
        destinationCode: String,
        destinationName: String,
        destLat: Double,
        destLon: Double,
        currentLat: Double,
        currentLon: Double,
        speedMps: Float,
        accuracyMeters: Float = 10.0f
    ): JourneyProgress {
        val distKm = calculateHaversineDistanceKm(currentLat, currentLon, destLat, destLon)
        val speedKmh = speedMps * 3.6f

        if (initialDistanceKm < 0) {
            initialDistanceKm = distKm
        }

        // 1. GPS Accuracy Filtering: Jitter > 50m is ignored for minimum distance tracking
        val isAccuracyAcceptable = accuracyMeters <= 50.0f

        if (isAccuracyAcceptable) {
            if (distKm < minDistanceRecordedKm) {
                minDistanceRecordedKm = distKm
                consecutiveOvershootReadings = 0
            } else if (distKm > minDistanceRecordedKm + 0.8 && minDistanceRecordedKm < 2.5) {
                consecutiveOvershootReadings++
            }

            // Route Divergence Check: If user moves further away from destination by > 1.5km
            if (distKm > initialDistanceKm + 1.5 && minDistanceRecordedKm > 3.0) {
                consecutiveDivergenceReadings++
            } else {
                consecutiveDivergenceReadings = 0
            }
        }

        // 2. Hysteresis & State Machine
        val (alertLevel, alertMsg, isCompleted) = when {
            // Already arrived and latched (prevents flickering when slowing down)
            hasLatchedArrival && distKm <= 1.2 -> {
                Triple(
                    AlertLevel.DESTINATION_ARRIVED,
                    "ARRIVED: You have reached $destinationName. Detrain safely.",
                    true
                )
            }
            // Missed stop detection (overshot after closest proximity)
            consecutiveOvershootReadings >= 3 -> {
                Triple(
                    AlertLevel.MISSED_STOP,
                    "CRITICAL: You have overshot $destinationName! Distance is now ${String.format("%.1f", distKm)} km and increasing.",
                    false
                )
            }
            // Route deviation / wrong direction detection
            consecutiveDivergenceReadings >= 4 -> {
                Triple(
                    AlertLevel.ROUTE_DEVIATION,
                    "WARNING: Distance to $destinationName is increasing (+${String.format("%.1f", distKm - initialDistanceKm)} km). Check if you boarded the wrong train.",
                    false
                )
            }
            // Arrival threshold (800m) — requires acceptable GPS accuracy to prevent
            // false arrival from GPS jumps in tunnels or under bridges
            isAccuracyAcceptable && distKm <= 0.8 -> {
                hasLatchedArrival = true
                Triple(
                    AlertLevel.DESTINATION_ARRIVED,
                    "ARRIVED: You have reached $destinationName! Prepare to detrain.",
                    true
                )
            }
            // Pre-destination threshold (2.0km)
            distKm <= 2.0 -> {
                Triple(
                    AlertLevel.PRE_DESTINATION_APPROACHING,
                    "APPROACHING: ${String.format("%.1f", distKm)} km to $destinationName. Gather your belongings.",
                    false
                )
            }
            // Low accuracy warning
            !isAccuracyAcceptable -> {
                Triple(
                    AlertLevel.SEARCHING_GPS,
                    "Low GPS accuracy (+/- ${accuracyMeters.toInt()}m). Waiting for clear satellite signal...",
                    false
                )
            }
            else -> {
                Triple(
                    AlertLevel.NORMAL_PROGRESS,
                    "En route to $destinationName. ${String.format("%.1f", distKm)} km remaining.",
                    false
                )
            }
        }

        return JourneyProgress(
            journeyId = journeyId,
            originCode = originCode,
            destinationCode = destinationCode,
            destinationName = destinationName,
            currentLat = currentLat,
            currentLon = currentLon,
            distanceRemainingKm = distKm,
            speedKmh = speedKmh,
            alertLevel = alertLevel,
            alertMessage = alertMsg,
            isCompleted = isCompleted
        )
    }

    companion object {
        fun calculateHaversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371.0 // Earth radius in kilometers
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                    sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }
    }
}
