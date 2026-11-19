package com.rawialert.data.repository

import android.content.Context
import com.rawialert.data.local.RawiAlertDatabase
import com.rawialert.data.local.entity.ActiveJourneyEntity
import com.rawialert.data.local.entity.CorridorEntity
import com.rawialert.data.local.entity.CorridorStationEntity
import com.rawialert.data.local.entity.DisruptionEntity
import com.rawialert.data.local.entity.StationEntity
import com.rawialert.data.local.entity.StoppingPatternEntity
import com.rawialert.data.remote.AlternativeRouteRequestDto
import com.rawialert.data.remote.AlternativeRouteResponseDto
import com.rawialert.data.remote.BoardingVerificationRequestDto
import com.rawialert.data.remote.BoardingVerificationResponseDto
import com.rawialert.data.remote.DisruptionDto
import com.rawialert.data.remote.PassengerReportRequestDto
import com.rawialert.data.remote.PassengerReportResponseDto
import com.rawialert.data.remote.RawiAlertApiService
import com.rawialert.data.remote.ReportFeedResponseDto
import com.rawialert.data.remote.SimulationResultResponseDto
import com.rawialert.data.remote.SimulationRunRequestDto
import com.rawialert.data.remote.SimulationScenarioDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class RailwayRepository(
    private val database: RawiAlertDatabase,
    private val context: Context
) {
    private val api: RawiAlertApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(com.rawialert.BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RawiAlertApiService::class.java)
    }

    val allStations: Flow<List<StationEntity>> = database.stationDao().getAllStations()
    val allCorridors: Flow<List<CorridorEntity>> = database.corridorDao().getAllCorridors()
    val activeJourney: Flow<ActiveJourneyEntity?> = database.journeyDao().getActiveJourney()
    val allDisruptions: Flow<List<DisruptionEntity>> = database.disruptionDao().getAllDisruptions()

    suspend fun ensureDataPopulated() = withContext(Dispatchers.IO) {
        val count = database.stationDao().getCount()
        if (count == 0) {
            // First try remote bootstrap sync, fallback to internal defaults
            try {
                val resp = api.getBootstrapPackage()
                if (resp.isSuccessful && resp.body() != null) {
                    val pkg = resp.body()!!
                    val stations = pkg.stations.map {
                        StationEntity(
                            stationCode = it.stationCode,
                            nameEn = it.nameEn,
                            nameHi = it.nameHi,
                            nameMr = it.nameMr,
                            latitude = it.latitude,
                            longitude = it.longitude,
                            platformCount = it.platformCount,
                            isJunction = it.isJunction,
                            interchangeLinesJson = it.interchangeLines.joinToString(","),
                            zone = it.zone
                        )
                    }
                    database.stationDao().insertStations(stations)

                    val corridors = pkg.corridors.map {
                        CorridorEntity(
                            corridorId = it.corridorId,
                            name = it.name,
                            zone = it.zone,
                            originCode = it.originCode,
                            destinationCode = it.destinationCode,
                            totalLengthKm = it.totalLengthKm
                        )
                    }
                    database.corridorDao().insertCorridors(corridors)

                    val corridorStations = mutableListOf<CorridorStationEntity>()
                    pkg.corridors.forEach { corr ->
                        corr.stations.forEach { stn ->
                            corridorStations.add(
                                CorridorStationEntity(
                                    corridorId = corr.corridorId,
                                    stationCode = stn.stationCode,
                                    sequence = stn.sequence,
                                    distanceKm = stn.distanceKm
                                )
                            )
                        }
                    }
                    database.corridorDao().insertCorridorStations(corridorStations)

                    val patterns = mutableListOf<StoppingPatternEntity>()
                    pkg.stoppingPatterns.forEach { p ->
                        p.stops.forEach { s ->
                            patterns.add(
                                StoppingPatternEntity(
                                    serviceCode = p.serviceCode,
                                    serviceName = p.name,
                                    corridorId = p.corridorId,
                                    serviceType = p.serviceType,
                                    direction = p.direction,
                                    stationCode = s.stationCode,
                                    isStopping = s.isStopping
                                )
                            )
                        }
                    }
                    database.stoppingPatternDao().insertPatterns(patterns)
                    return@withContext
                } else {
                    // HTTP error (4xx/5xx) — server reachable but responded with error
                    seedOfflineDefaults()
                }
            } catch (e: Exception) {
                // Network unavailable during initial launch - insert essential offline station pack
                seedOfflineDefaults()
            }
        }
    }

    private suspend fun seedOfflineDefaults() {
        // Essential core offline stations for CR & WR
        val defaults = listOf(
            StationEntity("CSMT", "Chhatrapati Shivaji Maharaj Terminus", "छत्रपति शिवाजी महाराज टर्मिनस", "छत्रपती शिवाजी महाराज टर्मिनस", 18.9402, 72.8356, 18, true, "CR_MAIN,CR_HARBOUR", "CR"),
            StationEntity("BY", "Byculla", "भायखला", "भायखळा", 18.9754, 72.8335, 4, false, "CR_MAIN", "CR"),
            StationEntity("DR", "Dadar (CR)", "दादर (मध्य)", "दादर (मध्य)", 19.0183, 72.8434, 8, true, "CR_MAIN,WR_MAIN", "CR"),
            StationEntity("CLA", "Kurla", "कुर्ला", "कुर्ला", 19.0664, 72.8790, 8, true, "CR_MAIN,CR_HARBOUR", "CR"),
            StationEntity("GC", "Ghatkopar", "घाटकोपर", "घाटकोपर", 19.0864, 72.9081, 5, true, "CR_MAIN,METRO_1", "CR"),
            StationEntity("VK", "Vikhroli", "विक्रोली", "विक्रोळी", 19.1105, 72.9288, 4, false, "CR_MAIN", "CR"),
            StationEntity("KJRD", "Kanjurmarg", "कांजुरमार्ग", "कांजूरमार्ग", 19.1264, 72.9365, 4, false, "CR_MAIN", "CR"),
            StationEntity("BND", "Bhandup", "भांडुप", "भांडुप", 19.1418, 72.9372, 4, false, "CR_MAIN", "CR"),
            StationEntity("NHU", "Nahur", "नाहूर", "नाहूर", 19.1578, 72.9427, 2, false, "CR_MAIN", "CR"),
            StationEntity("MLND", "Mulund", "मुलुंड", "मुलुंड", 19.1726, 72.9563, 4, false, "CR_MAIN", "CR"),
            StationEntity("TNA", "Thane", "ठाणे", "ठाणे", 19.1860, 72.9754, 10, true, "CR_MAIN", "CR"),
            StationEntity("DI", "Dombivli", "डोंबिवली", "डोंबिवली", 19.2184, 73.0867, 5, false, "CR_MAIN", "CR"),
            StationEntity("KYN", "Kalyan Junction", "कल्याण जंक्शन", "कल्याण जंक्शन", 19.2364, 73.1306, 8, true, "CR_MAIN", "CR"),
            StationEntity("CCG", "Churchgate", "चर्चगेट", "चर्चगेट", 18.9322, 72.8264, 4, true, "WR_MAIN", "WR"),
            StationEntity("MMCT", "Mumbai Central", "मुंबई सेंट्रल", "मुंबई सेंट्रल", 18.9696, 72.8194, 5, true, "WR_MAIN", "WR"),
            StationEntity("DDR", "Dadar (WR)", "दादर (पश्चिम)", "दादर (पश्चिम)", 19.0178, 72.8427, 7, true, "WR_MAIN,CR_MAIN", "WR"),
            StationEntity("BA", "Bandra", "बांद्रा", "वांद्रे", 19.0544, 72.8406, 7, true, "WR_MAIN", "WR"),
            StationEntity("ADH", "Andheri", "अंधेरी", "अंधेरी", 19.1197, 72.8464, 9, true, "WR_MAIN,METRO_1", "WR"),
            StationEntity("BVI", "Borivali", "बोरीवली", "बोरिवली", 19.2291, 72.8573, 10, true, "WR_MAIN", "WR"),
            StationEntity("VR", "Virar", "विरार", "विरार", 19.4533, 72.8114, 8, true, "WR_MAIN", "WR")
        )
        database.stationDao().insertStations(defaults)

        val corridors = listOf(
            CorridorEntity("CR_MAIN", "Central Railway Main Line", "CR", "CSMT", "KYN", 53.8),
            CorridorEntity("WR_MAIN", "Western Railway Main Line", "WR", "CCG", "VR", 59.9)
        )
        database.corridorDao().insertCorridors(corridors)

        // Seed stopping patterns for offline reliability
        val crStations = listOf("CSMT", "BY", "DR", "CLA", "GC", "VK", "KJRD", "BND", "NHU", "MLND", "TNA", "DI", "KYN")
        val crFastStops = setOf("CSMT", "BY", "DR", "CLA", "GC", "MLND", "TNA", "DI", "KYN")
        val patterns = mutableListOf<StoppingPatternEntity>()

        // CR Slow Down & Up
        crStations.forEach { code ->
            patterns.add(StoppingPatternEntity(serviceCode = "CR_SLOW_DOWN", serviceName = "CSMT-Kalyan Slow", corridorId = "CR_MAIN", serviceType = "SLOW", direction = "DOWN", stationCode = code, isStopping = true))
            patterns.add(StoppingPatternEntity(serviceCode = "CR_SLOW_UP", serviceName = "Kalyan-CSMT Slow", corridorId = "CR_MAIN", serviceType = "SLOW", direction = "UP", stationCode = code, isStopping = true))
            patterns.add(StoppingPatternEntity(serviceCode = "CR_FAST_DOWN", serviceName = "CSMT-Kalyan Fast", corridorId = "CR_MAIN", serviceType = "FAST", direction = "DOWN", stationCode = code, isStopping = code in crFastStops))
            patterns.add(StoppingPatternEntity(serviceCode = "CR_FAST_UP", serviceName = "Kalyan-CSMT Fast", corridorId = "CR_MAIN", serviceType = "FAST", direction = "UP", stationCode = code, isStopping = code in crFastStops))
        }

        val wrStations = listOf("CCG", "MMCT", "DDR", "BA", "ADH", "BVI", "VR")
        val wrFastStops = setOf("CCG", "MMCT", "DDR", "BA", "ADH", "BVI", "VR")
        wrStations.forEach { code ->
            patterns.add(StoppingPatternEntity(serviceCode = "WR_SLOW_DOWN", serviceName = "Churchgate-Virar Slow", corridorId = "WR_MAIN", serviceType = "SLOW", direction = "DOWN", stationCode = code, isStopping = true))
            patterns.add(StoppingPatternEntity(serviceCode = "WR_SLOW_UP", serviceName = "Virar-Churchgate Slow", corridorId = "WR_MAIN", serviceType = "SLOW", direction = "UP", stationCode = code, isStopping = true))
            patterns.add(StoppingPatternEntity(serviceCode = "WR_FAST_DOWN", serviceName = "Churchgate-Virar Fast", corridorId = "WR_MAIN", serviceType = "FAST", direction = "DOWN", stationCode = code, isStopping = code in wrFastStops))
            patterns.add(StoppingPatternEntity(serviceCode = "WR_FAST_UP", serviceName = "Virar-Churchgate Fast", corridorId = "WR_MAIN", serviceType = "FAST", direction = "UP", stationCode = code, isStopping = code in wrFastStops))
        }
        database.stoppingPatternDao().insertPatterns(patterns)
    }

    suspend fun getStation(code: String): StationEntity? = withContext(Dispatchers.IO) {
        database.stationDao().getStationByCode(code)
    }

    suspend fun getStoppingPattern(serviceCode: String): List<StoppingPatternEntity> = withContext(Dispatchers.IO) {
        database.stoppingPatternDao().getPatternForService(serviceCode)
    }

    suspend fun startJourney(journey: ActiveJourneyEntity) = withContext(Dispatchers.IO) {
        database.journeyDao().insertJourney(journey)
    }

    suspend fun updateJourneyStatus(journeyId: String, status: String) = withContext(Dispatchers.IO) {
        database.journeyDao().updateStatus(journeyId, status)
    }

    // =========================================================================
    // MODULE 3: NETWORK DISRUPTION INTELLIGENCE & ALTERNATIVE ROUTING
    // =========================================================================

    suspend fun refreshDisruptions(): Result<List<DisruptionDto>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getDisruptions()
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!
                // Cache into Room database
                val entities = list.map {
                    DisruptionEntity(
                        incidentId = it.incidentId,
                        corridorId = it.corridorId,
                        fromStationCode = it.fromStationCode,
                        toStationCode = it.toStationCode,
                        incidentType = it.incidentType,
                        trackAffected = it.trackAffected,
                        severity = it.severity,
                        status = it.status,
                        description = it.description,
                        sourceAttribution = it.sourceAttribution,
                        isTrackBlocked = it.isTrackBlocked,
                        estimatedDelayMin = it.estimatedDelayMin,
                        timestamp = System.currentTimeMillis()
                    )
                }
                database.disruptionDao().insertDisruptions(entities)
                Result.success(list)
            } else {
                Result.failure(Exception("API returned code ${response.code()}: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAlternativeRoutes(origin: String, destination: String): Result<AlternativeRouteResponseDto> = withContext(Dispatchers.IO) {
        try {
            val response = api.getAlternativeRoutes(AlternativeRouteRequestDto(origin, destination))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to calculate routes: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =========================================================================
    // MODULE 4: PASSENGER INTELLIGENCE LAYER
    // =========================================================================

    suspend fun submitPassengerReport(
        stationCode: String,
        corridorId: String,
        category: String,
        description: String,
        latitude: Double? = null,
        longitude: Double? = null,
        clientId: String? = null
    ): Result<PassengerReportResponseDto> = withContext(Dispatchers.IO) {
        try {
            val req = PassengerReportRequestDto(
                stationCode = stationCode,
                corridorId = corridorId,
                incidentCategory = category,
                userDescription = description,
                userLatitude = latitude,
                userLongitude = longitude,
                clientId = clientId
            )
            val resp = api.submitPassengerReport(req)
            if (resp.isSuccessful && resp.body() != null) {
                Result.success(resp.body()!!)
            } else {
                Result.failure(Exception("Report rejected by server: ${resp.code()} ${resp.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPassengerReportsFeed(): Result<ReportFeedResponseDto> = withContext(Dispatchers.IO) {
        try {
            val resp = api.getPassengerReportsFeed()
            if (resp.isSuccessful && resp.body() != null) {
                Result.success(resp.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch report feed: ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =========================================================================
    // MODULE 5: RAILWAY NETWORK SIMULATION
    // =========================================================================

    suspend fun getSimulationScenarios(): Result<List<SimulationScenarioDto>> = withContext(Dispatchers.IO) {
        try {
            val resp = api.getSimulationScenarios()
            if (resp.isSuccessful && resp.body() != null) {
                Result.success(resp.body()!!)
            } else {
                Result.failure(Exception("Failed to load scenarios: ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun runSimulationScenario(scenarioId: String): Result<SimulationResultResponseDto> = withContext(Dispatchers.IO) {
        try {
            val resp = api.runSimulationScenario(SimulationRunRequestDto(scenarioId = scenarioId))
            if (resp.isSuccessful && resp.body() != null) {
                Result.success(resp.body()!!)
            } else {
                Result.failure(Exception("Simulation execution failed: ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetSimulation(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val resp = api.resetSimulation()
            if (resp.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Simulation reset failed: ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
