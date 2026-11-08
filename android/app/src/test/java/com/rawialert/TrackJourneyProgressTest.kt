package com.rawialert

import com.rawialert.domain.model.AlertLevel
import com.rawialert.domain.usecase.TrackJourneyProgressUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TrackJourneyProgressTest {

    private lateinit var useCase: TrackJourneyProgressUseCase

    @Before
    fun setUp() {
        useCase = TrackJourneyProgressUseCase()
    }

    @Test
    fun testHaversineDistanceAccuracy() {
        // Distance between CSMT (18.9402, 72.8356) and Dadar (19.0183, 72.8434)
        val dist = TrackJourneyProgressUseCase.calculateHaversineDistanceKm(
            18.9402, 72.8356,
            19.0183, 72.8434
        )
        // Straight line distance is approximately 8.7 km
        assertTrue("Distance should be between 8.5 and 9.2 km, was $dist", dist in 8.5..9.2)
    }

    @Test
    fun testGpsAccuracyFiltering() {
        val destLat = 19.1860
        val destLon = 72.9754

        // Reading with poor accuracy (85 meters jitter)
        val progress = useCase.evaluateProgress(
            journeyId = "TEST_GPS_JITTER",
            originCode = "CSMT",
            destinationCode = "TNA",
            destinationName = "Thane",
            destLat = destLat,
            destLon = destLon,
            currentLat = 19.1726,
            currentLon = 72.9563,
            speedMps = 12.0f,
            accuracyMeters = 85.0f
        )

        assertEquals(AlertLevel.SEARCHING_GPS, progress.alertLevel)
    }

    @Test
    fun testPreDestinationAlertAtTwoKilometers() {
        val destLat = 19.1860
        val destLon = 72.9754

        // Approaching Thane (~1.86 km away) with good accuracy
        val progress = useCase.evaluateProgress(
            journeyId = "TEST_01",
            originCode = "CSMT",
            destinationCode = "TNA",
            destinationName = "Thane",
            destLat = destLat,
            destLon = destLon,
            currentLat = 19.1750,
            currentLon = 72.9620,
            speedMps = 15.0f,
            accuracyMeters = 8.0f
        )

        assertEquals(AlertLevel.PRE_DESTINATION_APPROACHING, progress.alertLevel)
        assertTrue(progress.distanceRemainingKm in 1.5..2.0)
    }

    @Test
    fun testDestinationArrivalAlertAndHysteresis() {
        val destLat = 19.1860
        val destLon = 72.9754

        // Approaching platform within 400m
        val progress1 = useCase.evaluateProgress(
            journeyId = "TEST_02",
            originCode = "CSMT",
            destinationCode = "TNA",
            destinationName = "Thane",
            destLat = destLat,
            destLon = destLon,
            currentLat = 19.1830,
            currentLon = 72.9740,
            speedMps = 5.0f,
            accuracyMeters = 5.0f
        )

        assertEquals(AlertLevel.DESTINATION_ARRIVED, progress1.alertLevel)
        assertTrue(progress1.isCompleted)

        // Train halts at platform, small GPS drift to 850m
        val progress2 = useCase.evaluateProgress(
            journeyId = "TEST_02",
            originCode = "CSMT",
            destinationCode = "TNA",
            destinationName = "Thane",
            destLat = destLat,
            destLon = destLon,
            currentLat = 19.1810,
            currentLon = 72.9720,
            speedMps = 0.5f,
            accuracyMeters = 8.0f
        )

        // Hysteresis latches arrival!
        assertEquals(AlertLevel.DESTINATION_ARRIVED, progress2.alertLevel)
    }

    @Test
    fun testMissedStopOvershootDetection() {
        val destLat = 19.1860
        val destLon = 72.9754

        // 1. Train approaches Thane within 600m
        useCase.evaluateProgress("TEST_03", "CSMT", "TNA", "Thane", destLat, destLon, 19.1830, 72.9740, 10.0f, 5.0f)

        // 2. Train overshoots towards Kalva (+1.5km)
        useCase.evaluateProgress("TEST_03", "CSMT", "TNA", "Thane", destLat, destLon, 19.1950, 72.9850, 15.0f, 5.0f)
        useCase.evaluateProgress("TEST_03", "CSMT", "TNA", "Thane", destLat, destLon, 19.1980, 72.9900, 15.0f, 5.0f)
        val p3 = useCase.evaluateProgress("TEST_03", "CSMT", "TNA", "Thane", destLat, destLon, 19.2020, 72.9950, 15.0f, 5.0f)

        assertEquals(AlertLevel.MISSED_STOP, p3.alertLevel)
    }

    @Test
    fun testRouteDivergenceWrongDirection() {
        val destLat = 19.1860 // Thane
        val destLon = 72.9754

        // Passenger boards at Kurla (15km away), but travels south towards CSMT (distance increases!)
        useCase.evaluateProgress("TEST_04", "CLA", "TNA", "Thane", destLat, destLon, 19.0664, 72.8790, 10.0f, 5.0f)
        useCase.evaluateProgress("TEST_04", "CLA", "TNA", "Thane", destLat, destLon, 19.0396, 72.8617, 12.0f, 5.0f)
        useCase.evaluateProgress("TEST_04", "CLA", "TNA", "Thane", destLat, destLon, 19.0183, 72.8434, 14.0f, 5.0f)
        useCase.evaluateProgress("TEST_04", "CLA", "TNA", "Thane", destLat, destLon, 18.9754, 72.8335, 14.0f, 5.0f)
        val p4 = useCase.evaluateProgress("TEST_04", "CLA", "TNA", "Thane", destLat, destLon, 18.9402, 72.8356, 15.0f, 5.0f)

        assertEquals(AlertLevel.ROUTE_DEVIATION, p4.alertLevel)
    }
}
