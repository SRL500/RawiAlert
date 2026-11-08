package com.rawialert.domain.usecase

import com.rawialert.domain.model.AlertLevel
import com.rawialert.domain.model.JourneyProgress
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class TrackJourneyProgressUseCase {

    private var minDistanceRecordedKm: Double = Double.MAX_VALUE
    private var consecutiveOvershootReadings: Int = 0

    fun evaluateProgress(
        journeyId: String,
        originCode: String,
        destinationCode: String,
        destinationName: String,
        destLat: Double,
        destLon: Double,
        currentLat: Double,
        currentLon: Double,
        speedMps: Float
    ): JourneyProgress {
        val distKm = calculateHaversineDistanceKm(currentLat, currentLon, destLat, destLon)
        val speedKmh = speedMps * 3.6f

        if (distKm < minDistanceRecordedKm) {
            minDistanceRecordedKm = distKm
            consecutiveOvershootReadings = 0
        } else if (distKm > minDistanceRecordedKm + 0.8 && minDistanceRecordedKm < 2.5) {
            // Distance is increasing by more than 800m after being within 2.5km of destination!
            consecutiveOvershootReadings++
        }

        val (alertLevel, alertMsg, isCompleted) = when {
            consecutiveOvershootReadings >= 3 -> {
                Triple(
                    AlertLevel.MISSED_STOP,
                    "CRITICAL: You have overshot $destinationName! Distance is now ${String.format("%.1f", distKm)} km and increasing.",
                    false
                )
            }
            distKm <= 0.8 -> {
                Triple(
                    AlertLevel.DESTINATION_ARRIVED,
                    "ARRIVED: You have reached $destinationName! Prepare to detrain.",
                    true
                )
            }
            distKm <= 2.0 -> {
                Triple(
                    AlertLevel.PRE_DESTINATION_APPROACHING,
                    "APPROACHING: ${String.format("%.1f", distKm)} km to $destinationName. Gather your belongings.",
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
