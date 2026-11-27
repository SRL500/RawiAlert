package com.rawialert.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.rawialert.RawiAlertApplication
import com.rawialert.domain.model.AlertLevel
import com.rawialert.domain.model.JourneyProgress
import com.rawialert.domain.usecase.TrackJourneyProgressUseCase
import com.rawialert.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class JourneyGuardianForegroundService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val progressUseCase = TrackJourneyProgressUseCase()
    private var wakeLock: PowerManager.WakeLock? = null

    private var journeyId: String = ""
    private var originCode: String = ""
    private var destinationCode: String = ""
    private var destinationName: String = ""
    private var destLat: Double = 0.0
    private var destLon: Double = 0.0

    private var lastTriggeredAlert: AlertLevel = AlertLevel.NONE

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        setupLocationCallback()

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RawiAlert::JourneyGuardianWakeLock")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                journeyId = intent.getStringExtra(EXTRA_JOURNEY_ID) ?: ""
                originCode = intent.getStringExtra(EXTRA_ORIGIN_CODE) ?: ""
                destinationCode = intent.getStringExtra(EXTRA_DEST_CODE) ?: ""
                destinationName = intent.getStringExtra(EXTRA_DEST_NAME) ?: destinationCode
                destLat = intent.getDoubleExtra(EXTRA_DEST_LAT, 0.0)
                destLon = intent.getDoubleExtra(EXTRA_DEST_LON, 0.0)

                progressUseCase.reset()
                wakeLock?.acquire(120 * 60 * 1000L) // 2 hour max safeguard

                val notification = buildNotification("Monitoring journey to $destinationName...")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                startLocationUpdates()
            }
            ACTION_STOP -> {
                stopLocationUpdates()
                if (wakeLock?.isHeld == true) {
                    wakeLock?.release()
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        // START_REDELIVER_INTENT ensures Android re-delivers the last intent
        // if the service is killed by the system (low memory, battery optimization).
        // This allows the Journey Guardian to automatically resume GPS tracking
        // after an app restart, using the same journey parameters.
        return START_REDELIVER_INTENT
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                handleNewLocation(loc)
            }
        }
    }

    private fun handleNewLocation(location: Location) {
        val progress = progressUseCase.evaluateProgress(
            journeyId = journeyId,
            originCode = originCode,
            destinationCode = destinationCode,
            destinationName = destinationName,
            destLat = destLat,
            destLon = destLon,
            currentLat = location.latitude,
            currentLon = location.longitude,
            speedMps = location.speed,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else 10.0f
        )

        _activeProgressFlow.value = progress

        // Check for alert state transitions
        if (progress.alertLevel != lastTriggeredAlert && progress.alertLevel != AlertLevel.NORMAL_PROGRESS && progress.alertLevel != AlertLevel.SEARCHING_GPS) {
            lastTriggeredAlert = progress.alertLevel
            triggerHapticFeedback(progress.alertLevel)
            updateNotification(progress.alertMessage)
        }
    }

    private fun triggerHapticFeedback(level: AlertLevel) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val pattern = when (level) {
            AlertLevel.PRE_DESTINATION_APPROACHING -> longArrayOf(0, 300, 200, 300)
            AlertLevel.DESTINATION_ARRIVED -> longArrayOf(0, 800, 400, 800, 400, 800)
            AlertLevel.MISSED_STOP -> longArrayOf(0, 200, 100, 200, 100, 200, 100, 200)
            AlertLevel.ROUTE_DEVIATION -> longArrayOf(0, 400, 200, 400, 200, 400)
            else -> null
        }

        pattern?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(it, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(it, -1)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(3000L)
            .setMinUpdateDistanceMeters(15f)
            .build()

        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun buildNotification(contentText: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, RawiAlertApplication.JOURNEY_CHANNEL_ID)
            .setContentTitle("RawiAlert: Journey Guardian")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    }

    private fun updateNotification(text: String) {
        val notification = buildNotification(text)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        stopLocationUpdates()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.rawialert.action.START_JOURNEY"
        const val ACTION_STOP = "com.rawialert.action.STOP_JOURNEY"

        const val EXTRA_JOURNEY_ID = "extra_journey_id"
        const val EXTRA_ORIGIN_CODE = "extra_origin_code"
        const val EXTRA_DEST_CODE = "extra_dest_code"
        const val EXTRA_DEST_NAME = "extra_dest_name"
        const val EXTRA_DEST_LAT = "extra_dest_lat"
        const val EXTRA_DEST_LON = "extra_dest_lon"

        private val _activeProgressFlow = MutableStateFlow<JourneyProgress?>(null)
        val activeProgressFlow: StateFlow<JourneyProgress?> = _activeProgressFlow.asStateFlow()
    }
}
