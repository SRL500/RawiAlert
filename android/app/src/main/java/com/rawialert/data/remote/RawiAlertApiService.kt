package com.rawialert.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface RawiAlertApiService {

    @GET("stations")
    suspend fun getStations(
        @Query("corridor_id") corridorId: String? = null,
        @Query("q") query: String? = null
    ): Response<List<StationDto>>

    @GET("corridors")
    suspend fun getCorridors(): Response<List<CorridorDto>>

    @POST("services/verify-boarding")
    suspend fun verifyBoarding(
        @Body request: BoardingVerificationRequestDto
    ): Response<BoardingVerificationResponseDto>

    @GET("disruptions")
    suspend fun getDisruptions(): Response<List<DisruptionDto>>

    @POST("routes/alternatives")
    suspend fun getAlternativeRoutes(
        @Body request: AlternativeRouteRequestDto
    ): Response<AlternativeRouteResponseDto>

    @GET("sync/bootstrap")
    suspend fun getBootstrapPackage(): Response<BootstrapPackageDto>

    // --- Module 4: Passenger Intelligence Layer ---
    @POST("passenger-reports")
    suspend fun submitPassengerReport(
        @Body request: PassengerReportRequestDto
    ): Response<PassengerReportResponseDto>

    @GET("passenger-reports/feed")
    suspend fun getPassengerReportsFeed(): Response<ReportFeedResponseDto>

    // --- Module 5: Railway Simulation Engine ---
    @GET("simulation/scenarios")
    suspend fun getSimulationScenarios(): Response<List<SimulationScenarioDto>>

    @POST("simulation/scenarios/run")
    suspend fun runSimulationScenario(
        @Body request: SimulationRunRequestDto
    ): Response<SimulationResultResponseDto>

    @POST("simulation/reset")
    suspend fun resetSimulation(): Response<Map<String, Any>>
}

// =============================================================================
// DATA TRANSFER OBJECTS (DTOs)
// =============================================================================

data class StationDto(
    @SerializedName("station_code") val stationCode: String,
    @SerializedName("name_en") val nameEn: String,
    @SerializedName("name_hi") val nameHi: String,
    @SerializedName("name_mr") val nameMr: String,
    val latitude: Double,
    val longitude: Double,
    @SerializedName("platform_count") val platformCount: Int,
    @SerializedName("is_junction") val isJunction: Boolean,
    @SerializedName("interchange_lines") val interchangeLines: List<String>,
    val zone: String
)

data class CorridorDto(
    @SerializedName("corridor_id") val corridorId: String,
    val name: String,
    val zone: String,
    @SerializedName("origin_code") val originCode: String,
    @SerializedName("destination_code") val destinationCode: String,
    @SerializedName("total_length_km") val totalLengthKm: Double,
    val stations: List<CorridorStationDto>
)

data class CorridorStationDto(
    val sequence: Int,
    @SerializedName("station_code") val stationCode: String,
    @SerializedName("distance_km") val distanceKm: Double
)

data class BoardingVerificationRequestDto(
    @SerializedName("service_code") val serviceCode: String,
    @SerializedName("origin_code") val originCode: String,
    @SerializedName("destination_code") val destinationCode: String
)

data class BoardingVerificationResponseDto(
    @SerializedName("service_code") val serviceCode: String,
    @SerializedName("service_type") val serviceType: String,
    @SerializedName("origin_code") val originCode: String,
    @SerializedName("destination_code") val destinationCode: String,
    @SerializedName("is_valid_journey") val isValidJourney: Boolean,
    @SerializedName("stops_at_destination") val stopsAtDestination: Boolean,
    @SerializedName("warning_flag") val warningFlag: Boolean,
    @SerializedName("warning_message") val warningMessage: String?,
    @SerializedName("intermediate_stops_count") val intermediateStopsCount: Int,
    @SerializedName("intermediate_stops") val intermediateStops: List<StopDto>,
    @SerializedName("data_freshness_timestamp") val dataFreshnessTimestamp: String,
    @SerializedName("confidence_level") val confidenceLevel: String
)

data class StopDto(
    @SerializedName("station_code") val stationCode: String,
    @SerializedName("station_name") val stationName: String,
    val sequence: Int,
    @SerializedName("is_stopping") val isStopping: Boolean
)

data class DisruptionDto(
    @SerializedName("incident_id") val incidentId: String,
    @SerializedName("corridor_id") val corridorId: String,
    @SerializedName("from_station_code") val fromStationCode: String,
    @SerializedName("to_station_code") val toStationCode: String,
    @SerializedName("affected_stations") val affectedStations: List<String>,
    @SerializedName("incident_type") val incidentType: String,
    @SerializedName("track_affected") val trackAffected: String,
    val severity: String,
    val status: String,
    val description: String,
    @SerializedName("source_attribution") val sourceAttribution: String,
    @SerializedName("source_category") val sourceCategory: String = "OFFICIAL",
    @SerializedName("is_track_blocked") val isTrackBlocked: Boolean,
    @SerializedName("estimated_delay_min") val estimatedDelayMin: Int
)

data class AlternativeRouteRequestDto(
    @SerializedName("origin_code") val originCode: String,
    @SerializedName("destination_code") val destinationCode: String
)

data class AlternativeRouteResponseDto(
    @SerializedName("origin_code") val originCode: String,
    @SerializedName("destination_code") val destinationCode: String,
    @SerializedName("active_disruptions_detected") val activeDisruptionsDetected: Int,
    @SerializedName("direct_route_impacted") val directRouteImpacted: Boolean,
    @SerializedName("impact_summary") val impactSummary: String?,
    @SerializedName("recommended_routes") val recommendedRoutes: List<AlternativeRouteDto>
)

data class AlternativeRouteDto(
    @SerializedName("route_id") val routeId: String,
    val title: String,
    @SerializedName("total_travel_time_min") val totalTravelTimeMin: Int,
    @SerializedName("total_distance_km") val totalDistanceKm: Double,
    @SerializedName("transfers_count") val transfersCount: Int,
    val steps: List<RouteStepDto>,
    @SerializedName("risk_level") val riskLevel: String,
    @SerializedName("confidence_score") val confidenceScore: Double
)

data class RouteStepDto(
    @SerializedName("step_sequence") val stepSequence: Int,
    val instruction: String,
    val mode: String,
    @SerializedName("from_node") val fromNode: String,
    @SerializedName("to_node") val toNode: String,
    @SerializedName("estimated_time_min") val estimatedTimeMin: Int
)

data class BootstrapPackageDto(
    @SerializedName("dataset_version") val datasetVersion: String,
    @SerializedName("generated_at") val generatedAt: String,
    val stations: List<StationDto>,
    val corridors: List<CorridorDto>,
    @SerializedName("stopping_patterns") val stoppingPatterns: List<ServicePatternDto>
)

data class ServicePatternDto(
    @SerializedName("service_code") val serviceCode: String,
    val name: String,
    @SerializedName("corridor_id") val corridorId: String,
    val direction: String,
    @SerializedName("service_type") val serviceType: String,
    val stops: List<ServiceStopDto>
)

data class ServiceStopDto(
    @SerializedName("station_code") val stationCode: String,
    @SerializedName("is_stopping") val isStopping: Boolean
)

// --- Passenger Reports DTOs ---
data class PassengerReportRequestDto(
    @SerializedName("station_code") val stationCode: String,
    @SerializedName("corridor_id") val corridorId: String,
    @SerializedName("incident_category") val incidentCategory: String,
    @SerializedName("user_description") val userDescription: String,
    @SerializedName("user_latitude") val userLatitude: Double? = null,
    @SerializedName("user_longitude") val userLongitude: Double? = null,
    @SerializedName("client_id") val clientId: String? = null
)

data class PassengerReportResponseDto(
    @SerializedName("report_id") val reportId: String,
    @SerializedName("station_code") val stationCode: String,
    @SerializedName("corridor_id") val corridorId: String,
    @SerializedName("incident_category") val incidentCategory: String,
    @SerializedName("user_description") val userDescription: String,
    val status: String, // PENDING, CORROBORATED, REJECTED, EXPIRED
    @SerializedName("reliability_score") val reliabilityScore: Double,
    @SerializedName("corroboration_count") val corroborationCount: Int,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("expires_at") val expiresAt: String
)

data class ReportFeedResponseDto(
    @SerializedName("total_active_reports") val totalActiveReports: Int,
    @SerializedName("corroborated_count") val corroboratedCount: Int,
    val reports: List<PassengerReportResponseDto>
)

// --- Simulation Engine DTOs ---
data class SimulationScenarioDto(
    val id: String,
    val name: String,
    val date: String,
    val description: String,
    val corridor: String,
    val type: String
)

data class SimulationRunRequestDto(
    @SerializedName("scenario_id") val scenarioId: String,
    @SerializedName("inject_signal_failure") val injectSignalFailure: Boolean = true,
    @SerializedName("inject_ohe_failure") val injectOheFailure: Boolean = true
)

data class CascadingEffectDto(
    val zone: String,
    val impact: String
)

data class SimulationResultResponseDto(
    @SerializedName("scenario_id") val scenarioId: String,
    val name: String,
    val status: String,
    @SerializedName("affected_corridors") val affectedCorridors: List<String>,
    @SerializedName("blocked_tracks") val blockedTracks: List<String>,
    @SerializedName("delayed_sections") val delayedSections: List<String>,
    @SerializedName("cascading_effects") val cascadingEffects: List<CascadingEffectDto>,
    @SerializedName("active_incidents") val activeIncidents: List<DisruptionDto>,
    @SerializedName("verified_facts") val verifiedFacts: List<String> = emptyList(),
    @SerializedName("simulated_assumptions") val simulatedAssumptions: List<String> = emptyList(),
    @SerializedName("simulation_notes") val simulationNotes: String
)
