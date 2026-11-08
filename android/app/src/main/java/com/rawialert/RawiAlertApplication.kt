package com.rawialert

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.rawialert.data.local.RawiAlertDatabase
import com.rawialert.data.repository.RailwayRepository

class RawiAlertApplication : Application() {

    lateinit var database: RawiAlertDatabase
        private set

    lateinit var repository: RailwayRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = RawiAlertDatabase.getInstance(this)
        repository = RailwayRepository(database, this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                JOURNEY_CHANNEL_ID,
                "Journey Guardian Service",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time alerts for destination arrival, pre-destination proximity, and missed stops."
                enableVibration(true)
                enableLights(true)
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val JOURNEY_CHANNEL_ID = "rawialert_journey_guardian_channel"
    }
}
