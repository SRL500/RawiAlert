package com.rawialert

import com.rawialert.domain.model.AlertLevel
import com.rawialert.domain.usecase.TrackJourneyProgressUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackJourneyProgressTest {

    private val useCase = TrackJourneyProgressUseCase()

    @Test
    fun testHaversineDistanceAccuracy() {
        // Distance between CSMT (18.9402, 72.8356) and Dadar (19.0183, 72.8434)
        val dist = TrackJourneyProgressUseCase.calculateHaversineDistanceKm(
            18.9402, 72.8356,
            19.0183, 72.8434
        )
        // Straight line distance is roughly 8.7 km
        assertTrue("Distance should be approximately 8.7 km, was $dist", dist in 8.5..9.2)
    }

    @Test
    fun testPreDestinationAlertAtTwoKilometers() {
        // Station at Thane (19.1860, 72.9754)
        val destLat = 19.1860
        val destLon = 72.9754

        // Train at Mulund (~1.8 km away)
        val currentLat = 19.1726
        val currentLon = 72.9563

        val progress = useCase.evaluateProgress(
            journeyId = "TEST_01",
            originCode = "CSMT",
            destinationCode = "TNA",
            destinationName = "Thane",
            destLat = destLat,
            destLon = destLon,
            currentLat = currentLat,
            currentLon = currentLon,
            speedMps = 15.0f
        )

        assertEquals(AlertLevel.PRE_DESTINATION_APPROACHING, progress.alertLevel)
        assertTrue(progress.distanceRemainingKm in 1.5..2.5)
    }

    @Test
    fun testDestinationArrivalAlertWithinEightHundredMeters() {
        val destLat = 19.1860
        val destLon = 72.9754

        // Approaching platform within 400m
        val currentLat = 19.1830
        val currentLon = 72.9740

        val progress = useCase.evaluateProgress(
            journeyId = "TEST_02",
            originCode = "CSMT",
            destinationCode = "TNA",
            destinationName = "Thane",
            destLat = destLat,
            destLon = destLon,
            currentLat = currentLat,
            currentLon = currentLon,
            speedMps = 5.0f
        )

        assertEquals(AlertLevel.DESTINATION_ARRIVED, progress.alertLevel)
        assertTrue(progress.isCompleted)
    }
}
