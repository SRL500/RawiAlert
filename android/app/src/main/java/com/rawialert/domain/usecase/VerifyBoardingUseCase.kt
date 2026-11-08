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
            val isFast = serviceCode.contains("FAST", ignoreCase = true)
            val isOriginSkipped = when (originCode.uppercase()) {
                "MSD", "SNRD", "CHG", "CRD", "PR", "MTN", "SIN", "VVH", "VK", "KJRD", "NHU", "KLVA", "MBQ", "DIVA", "KOPR", "THK" -> isFast
                "MEL", "CYR", "GTR", "MX", "PL", "PBHD", "MRU", "MM", "KHAR", "STC", "VLP", "JOS", "RMAR", "GMN", "MDD", "KND", "KNDI", "DIC", "MIRA", "NIG", "NSP" -> isFast
                else -> false
            }

            if (isOriginSkipped) {
                return BoardingResult(
                    serviceCode = serviceCode,
                    serviceType = if (isFast) "FAST" else "SLOW",
                    originCode = originCode,
                    destinationCode = destinationCode,
                    stopsAtDestination = false,
                    warningFlag = true,
                    warningMessage = "CANNOT BOARD: This Fast service SKIPS your origin station ($originCode)! Board a Slow train instead.",
                    intermediateStops = emptyList()
                )
            }

            val isSkippedStation = when (destinationCode.uppercase()) {
                "MSD", "SNRD", "CHG", "CRD", "PR", "MTN", "SIN", "VVH", "VK", "KJRD", "NHU", "KLVA", "MBQ", "DIVA", "KOPR", "THK" -> isFast
                "MEL", "CYR", "GTR", "MX", "PL", "PBHD", "MRU", "MM", "KHAR", "STC", "VLP", "JOS", "RMAR", "GMN", "MDD", "KND", "KNDI", "DIC", "MIRA", "NIG", "NSP" -> isFast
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

        val origStop = pattern.find { it.stationCode.equals(originCode, ignoreCase = true) }
        val destStop = pattern.find { it.stationCode.equals(destinationCode, ignoreCase = true) }

        val serviceType = pattern.firstOrNull()?.serviceType ?: "UNKNOWN"

        if (origStop == null) {
            return BoardingResult(
                serviceCode = serviceCode,
                serviceType = serviceType,
                originCode = originCode,
                destinationCode = destinationCode,
                stopsAtDestination = false,
                warningFlag = true,
                warningMessage = "INVALID JOURNEY: Origin station $originCode is not on this service corridor.",
                intermediateStops = emptyList()
            )
        }

        if (destStop == null) {
            return BoardingResult(
                serviceCode = serviceCode,
                serviceType = serviceType,
                originCode = originCode,
                destinationCode = destinationCode,
                stopsAtDestination = false,
                warningFlag = true,
                warningMessage = "INVALID JOURNEY: Destination station $destinationCode is not on this service corridor.",
                intermediateStops = emptyList()
            )
        }

        val origIdx = pattern.indexOf(origStop)
        val destIdx = pattern.indexOf(destStop)

        if (origIdx >= destIdx) {
            return BoardingResult(
                serviceCode = serviceCode,
                serviceType = serviceType,
                originCode = originCode,
                destinationCode = destinationCode,
                stopsAtDestination = false,
                warningFlag = true,
                warningMessage = "OPPOSITE DIRECTION: Train travels in reverse direction. Destination precedes origin.",
                intermediateStops = emptyList()
            )
        }

        if (!origStop.isStopping) {
            return BoardingResult(
                serviceCode = serviceCode,
                serviceType = serviceType,
                originCode = originCode,
                destinationCode = destinationCode,
                stopsAtDestination = false,
                warningFlag = true,
                warningMessage = "CANNOT BOARD: This $serviceType service SKIPS your origin station ($originCode)! Board a Slow train.",
                intermediateStops = emptyList()
            )
        }

        val stopsAtDest = destStop.isStopping
        val warningMsg = if (!stopsAtDest) {
            "DO NOT BOARD: This $serviceType service SKIPS $destinationCode! Take a Slow train."
        } else null

        val intermediate = pattern.subList(origIdx, destIdx + 1).map { it.stationCode }

        return BoardingResult(
            serviceCode = serviceCode,
            serviceType = serviceType,
            originCode = originCode,
            destinationCode = destinationCode,
            stopsAtDestination = stopsAtDest,
            warningFlag = !stopsAtDest,
            warningMessage = warningMsg,
            intermediateStops = intermediate
        )
    }
}
