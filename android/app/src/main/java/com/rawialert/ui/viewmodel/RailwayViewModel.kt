package com.rawialert.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rawialert.RawiAlertApplication
import com.rawialert.data.local.entity.StationEntity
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

    val stations: StateFlow<List<StationEntity>> = repository.allStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProgress = JourneyGuardianForegroundService.activeProgressFlow

    private val _boardingResult = MutableStateFlow<BoardingResult?>(null)
    val boardingResult: StateFlow<BoardingResult?> = _boardingResult.asStateFlow()

    private val _isJourneyActive = MutableStateFlow(false)
    val isJourneyActive: StateFlow<Boolean> = _isJourneyActive.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDataPopulated()
        }
    }

    fun verifyBoarding(serviceCode: String, originCode: String, destinationCode: String) {
        viewModelScope.launch {
            val result = verifyBoardingUseCase(serviceCode, originCode, destinationCode)
            _boardingResult.value = result
        }
    }

    fun clearBoardingResult() {
        _boardingResult.value = null
    }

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
}
