package com.rawialert.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rawialert.RawiAlertApplication
import com.rawialert.data.local.entity.DisruptionEntity
import com.rawialert.data.local.entity.StationEntity
import com.rawialert.data.remote.AlternativeRouteResponseDto
import com.rawialert.data.remote.DisruptionDto
import com.rawialert.data.remote.PassengerReportResponseDto
import com.rawialert.data.remote.SimulationResultResponseDto
import com.rawialert.data.remote.SimulationScenarioDto
import com.rawialert.domain.model.BoardingResult
import com.rawialert.domain.usecase.VerifyBoardingUseCase
import com.rawialert.service.JourneyGuardianForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class RailwayViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as RawiAlertApplication).repository
    private val verifyBoardingUseCase = VerifyBoardingUseCase(repository)

    // Stations list (backed by Room Flow)
    val stations: StateFlow<List<StationEntity>> = repository.allStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Journey Tracking Flow
    val activeProgress = JourneyGuardianForegroundService.activeProgressFlow

    // Boarding verification result
    private val _boardingResult = MutableStateFlow<BoardingResult?>(null)
    val boardingResult: StateFlow<BoardingResult?> = _boardingResult.asStateFlow()

    private val _isLoadingBoarding = MutableStateFlow(false)
    val isLoadingBoarding: StateFlow<Boolean> = _isLoadingBoarding.asStateFlow()

    private val _isJourneyActive = MutableStateFlow(false)
    val isJourneyActive: StateFlow<Boolean> = _isJourneyActive.asStateFlow()

    // --- Module 3: Disruptions & Alternative Routing ---
    val localDisruptions: StateFlow<List<DisruptionEntity>> = repository.allDisruptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _liveDisruptions = MutableStateFlow<List<DisruptionDto>>(emptyList())
    val liveDisruptions: StateFlow<List<DisruptionDto>> = _liveDisruptions.asStateFlow()

    private val _isLoadingDisruptions = MutableStateFlow(false)
    val isLoadingDisruptions: StateFlow<Boolean> = _isLoadingDisruptions.asStateFlow()

    private val _alternativeRoutes = MutableStateFlow<AlternativeRouteResponseDto?>(null)
    val alternativeRoutes: StateFlow<AlternativeRouteResponseDto?> = _alternativeRoutes.asStateFlow()

    private val _isLoadingRoutes = MutableStateFlow(false)
    val isLoadingRoutes: StateFlow<Boolean> = _isLoadingRoutes.asStateFlow()

    // --- Module 4: Passenger Intelligence Layer ---
    private val _reportFeed = MutableStateFlow<List<PassengerReportResponseDto>>(emptyList())
    val reportFeed: StateFlow<List<PassengerReportResponseDto>> = _reportFeed.asStateFlow()

    private val _isLoadingReports = MutableStateFlow(false)
    val isLoadingReports: StateFlow<Boolean> = _isLoadingReports.asStateFlow()

    private val _isSubmittingReport = MutableStateFlow(false)
    val isSubmittingReport: StateFlow<Boolean> = _isSubmittingReport.asStateFlow()

    private val _reportSubmissionStatus = MutableStateFlow<String?>(null)
    val reportSubmissionStatus: StateFlow<String?> = _reportSubmissionStatus.asStateFlow()

    // --- Module 5: Railway Simulation Engine ---
    private val _simulationScenarios = MutableStateFlow<List<SimulationScenarioDto>>(emptyList())
    val simulationScenarios: StateFlow<List<SimulationScenarioDto>> = _simulationScenarios.asStateFlow()

    private val _simulationResult = MutableStateFlow<SimulationResultResponseDto?>(null)
    val simulationResult: StateFlow<SimulationResultResponseDto?> = _simulationResult.asStateFlow()

    private val _isSimulationRunning = MutableStateFlow(false)
    val isSimulationRunning: StateFlow<Boolean> = _isSimulationRunning.asStateFlow()

    // Global Error Notification
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDataPopulated()
            loadDisruptions()
            loadReportFeed()
            loadSimulationScenarios()
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    // --- Smart Boarding ---
    fun verifyBoarding(serviceCode: String, originCode: String, destinationCode: String) {
        viewModelScope.launch {
            _isLoadingBoarding.value = true
            val result = verifyBoardingUseCase(serviceCode, originCode, destinationCode)
            _boardingResult.value = result
            _isLoadingBoarding.value = false
        }
    }

    fun clearBoardingResult() {
        _boardingResult.value = null
    }

    // --- Journey Guardian ---
    fun startJourneyGuardian(originCode: String, destinationCode: String, destinationName: String, lat: Double, lon: Double) {
        val app = getApplication<Application>()
        val journeyId = "JRN_${UUID.randomUUID().toString().take(8)}"
        val intent = Intent(app, JourneyGuardianForegroundService::class.java).apply {
            action = JourneyGuardianForegroundService.ACTION_START
            putExtra(JourneyGuardianForegroundService.EXTRA_JOURNEY_ID, journeyId)
            putExtra(JourneyGuardianForegroundService.EXTRA_ORIGIN_CODE, originCode)
            putExtra(JourneyGuardianForegroundService.EXTRA_DEST_CODE, destinationCode)
            putExtra(JourneyGuardianForegroundService.EXTRA_DEST_NAME, destinationName)
            putExtra(JourneyGuardianForegroundService.EXTRA_DEST_LAT, lat)
            putExtra(JourneyGuardianForegroundService.EXTRA_DEST_LON, lon)
        }
        app.startService(intent)
        _isJourneyActive.value = true
    }

    fun stopJourneyGuardian() {
        val app = getApplication<Application>()
        val intent = Intent(app, JourneyGuardianForegroundService::class.java).apply {
            action = JourneyGuardianForegroundService.ACTION_STOP
        }
        app.startService(intent)
        _isJourneyActive.value = false
    }

    // --- Disruptions & Routing ---
    fun loadDisruptions() {
        viewModelScope.launch {
            _isLoadingDisruptions.value = true
            val res = repository.refreshDisruptions()
            res.onSuccess {
                _liveDisruptions.value = it
            }.onFailure {
                // If remote fails, fallback to local Room cache without crashing
                _errorMessage.value = "Offline: Showing cached disruption data"
            }
            _isLoadingDisruptions.value = false
        }
    }

    fun calculateAlternativeRoutes(origin: String, destination: String) {
        if (origin.isBlank() || destination.isBlank() || origin == destination) {
            _errorMessage.value = "Please select distinct origin and destination stations."
            return
        }
        viewModelScope.launch {
            _isLoadingRoutes.value = true
            val res = repository.getAlternativeRoutes(origin, destination)
            res.onSuccess {
                _alternativeRoutes.value = it
            }.onFailure { err ->
                _errorMessage.value = "Routing calculation failed: ${err.message}"
            }
            _isLoadingRoutes.value = false
        }
    }

    // --- Passenger Reports ---
    fun submitPassengerReport(
        stationCode: String,
        corridorId: String,
        category: String,
        description: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        if (description.isBlank()) {
            _reportSubmissionStatus.value = "Please enter an incident description."
            return
        }
        viewModelScope.launch {
            _isSubmittingReport.value = true
            val pseudoClientId = "device_${UUID.randomUUID().toString().take(8)}"
            val res = repository.submitPassengerReport(
                stationCode = stationCode,
                corridorId = corridorId,
                category = category,
                description = description,
                latitude = latitude,
                longitude = longitude,
                clientId = pseudoClientId
            )
            res.onSuccess { report ->
                _reportSubmissionStatus.value = "Report #${report.reportId.take(6)} submitted! Status: ${report.status} (${report.corroborationCount} corroborations)"
                loadReportFeed()
            }.onFailure { err ->
                _reportSubmissionStatus.value = "Submission failed: ${err.message}"
            }
            _isSubmittingReport.value = false
        }
    }

    fun loadReportFeed() {
        viewModelScope.launch {
            _isLoadingReports.value = true
            val res = repository.getPassengerReportsFeed()
            res.onSuccess {
                _reportFeed.value = it.reports
            }.onFailure {
                // Offline — report feed unavailable, keep existing cached list
                if (_reportFeed.value.isEmpty()) {
                    _errorMessage.value = "Community reports unavailable offline"
                }
            }
            _isLoadingReports.value = false
        }
    }

    // --- Simulation Engine ---
    fun loadSimulationScenarios() {
        viewModelScope.launch {
            val res = repository.getSimulationScenarios()
            res.onSuccess {
                _simulationScenarios.value = it
            }
        }
    }

    fun runSimulation(scenarioId: String) {
        viewModelScope.launch {
            _isSimulationRunning.value = true
            val res = repository.runSimulationScenario(scenarioId)
            res.onSuccess {
                _simulationResult.value = it
                loadDisruptions() // Refresh active disruptions from simulation
            }.onFailure { err ->
                _errorMessage.value = "Simulation failed: ${err.message}"
            }
            _isSimulationRunning.value = false
        }
    }

    fun resetSimulation() {
        viewModelScope.launch {
            _isSimulationRunning.value = true
            val res = repository.resetSimulation()
            res.onSuccess {
                _simulationResult.value = null
                loadDisruptions()
            }.onFailure { err ->
                _errorMessage.value = "Reset failed: ${err.message}"
            }
            _isSimulationRunning.value = false
        }
    }
}
