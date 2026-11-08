package com.rawialert.domain.model

enum class AlertLevel {
    NONE,
    SEARCHING_GPS,
    NORMAL_PROGRESS,
    PRE_DESTINATION_APPROACHING, // Within 2.0 km
    DESTINATION_ARRIVED,         // Within 800 m
    MISSED_STOP,                 // Traveled beyond destination
    ROUTE_DEVIATION              // Distance from corridor > 1.5 km
}

data class JourneyProgress(
    val journeyId: String,
    val originCode: String,
    val destinationCode: String,
    val destinationName: String,
    val currentLat: Double,
    val currentLon: Double,
    val distanceRemainingKm: Double,
    val speedKmh: Float,
    val alertLevel: AlertLevel,
    val alertMessage: String,
    val isCompleted: Boolean = false
)

data class BoardingResult(
    val serviceCode: String,
    val serviceType: String,
    val originCode: String,
    val destinationCode: String,
    val stopsAtDestination: Boolean,
    val warningFlag: Boolean,
    val warningMessage: String?,
    val intermediateStops: List<String>
)
