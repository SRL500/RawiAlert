package com.rawialert.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val stationCode: String,
    val nameEn: String,
    val nameHi: String,
    val nameMr: String,
    val latitude: Double,
    val longitude: Double,
    val platformCount: Int,
    val isJunction: Boolean,
    val interchangeLinesJson: String,
    val zone: String
)

@Entity(tableName = "corridors")
data class CorridorEntity(
    @PrimaryKey val corridorId: String,
    val name: String,
    val zone: String,
    val originCode: String,
    val destinationCode: String,
    val totalLengthKm: Double
)

@Entity(tableName = "corridor_stations")
data class CorridorStationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val corridorId: String,
    val stationCode: String,
    val sequence: Int,
    val distanceKm: Double
)

@Entity(tableName = "stopping_patterns")
data class StoppingPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serviceCode: String,
    val serviceName: String,
    val corridorId: String,
    val serviceType: String, // SLOW, FAST, SEMI_FAST
    val direction: String,   // UP, DOWN
    val stationCode: String,
    val isStopping: Boolean
)

/** Projection for DISTINCT service listing without station-level fields. */
data class ServiceSummary(
    val serviceCode: String,
    val serviceName: String,
    val corridorId: String,
    val serviceType: String,
    val direction: String
)

@Entity(tableName = "active_journeys")
data class ActiveJourneyEntity(
    @PrimaryKey val journeyId: String,
    val originCode: String,
    val destinationCode: String,
    val serviceCode: String,
    val startTime: Long,
    val status: String, // IN_PROGRESS, COMPLETED, CANCELLED, MISSED_STOP
    val lastKnownLat: Double?,
    val lastKnownLon: Double?,
    val distanceRemainingKm: Double?
)

@Entity(tableName = "disruptions")
data class DisruptionEntity(
    @PrimaryKey val incidentId: String,
    val corridorId: String,
    val fromStationCode: String,
    val toStationCode: String,
    val incidentType: String,
    val trackAffected: String,
    val severity: String,
    val status: String,
    val description: String,
    val sourceAttribution: String,
    val isTrackBlocked: Boolean,
    val estimatedDelayMin: Int,
    val timestamp: Long
)
