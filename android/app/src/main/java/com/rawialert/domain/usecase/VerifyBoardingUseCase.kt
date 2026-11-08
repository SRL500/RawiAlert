package com.rawialert.domain.usecase

import com.rawialert.data.repository.RailwayRepository
import com.rawialert.domain.model.BoardingResult

class VerifyBoardingUseCase(private val repository: RailwayRepository) {

    suspend operator fun invoke(
        serviceCode: String,
        originCode: String,
        destinationCode: String
    ): BoardingResult {
        val pattern = repository.getStoppingPattern(serviceCode)

        if (pattern.isEmpty()) {
            // Local fallback logic based on standard suburban service rules
            val isFast = serviceCode.contains("FAST", ignoreCase = true)
            val isSkippedStation = when (destinationCode.uppercase()) {
                "MSD", "SNRD", "CHG", "CRD", "PR", "MTN", "SIN", "VVH", "VK", "KJRD", "NHU", "KLVA", "MBQ", "DIVA", "KOPR", "THK" -> isFast
                "MEL", "CYR", "GTR", "MX", "PL", "PBHD", "MRU", "MM", "KHAR", "STC", "VLP", "JOS", "RMAR", "GMN", "MDD", "KND", "DIC", "MIRA", "NIG", "NSP" -> isFast
                else -> false
            }

            val stopsAtDest = !isSkippedStation
            val warningMsg = if (!stopsAtDest) {
                "DO NOT BOARD: Fast train SKIPS $destinationCode! Take a Slow local instead."
            } else null

            return BoardingResult(
                serviceCode = serviceCode,
                serviceType = if (isFast) "FAST" else "SLOW",
                originCode = originCode,
                destinationCode = destinationCode,
                stopsAtDestination = stopsAtDest,
                warningFlag = !stopsAtDest,
                warningMessage = warningMsg,
                intermediateStops = listOf(originCode, destinationCode)
            )
        }

        val destStop = pattern.find { it.stationCode.equals(destinationCode, ignoreCase = true) }
        val stopsAtDest = destStop?.isStopping ?: true
        val serviceType = pattern.firstOrNull()?.serviceType ?: "UNKNOWN"

        val warningMsg = if (!stopsAtDest) {
            "DO NOT BOARD: This $serviceType service SKIPS $destinationCode! Take a Slow train."
        } else null

        return BoardingResult(
            serviceCode = serviceCode,
            serviceType = serviceType,
            originCode = originCode,
            destinationCode = destinationCode,
            stopsAtDestination = stopsAtDest,
            warningFlag = !stopsAtDest,
            warningMessage = warningMsg,
            intermediateStops = pattern.map { it.stationCode }
        )
    }
}
