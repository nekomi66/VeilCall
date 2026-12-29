package com.nekomi66.veilcall

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlin.math.sqrt

class ShakeTriggerService : Service(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var isSensorRegistered = false

    private var peakCount = 0
    private var lastPeakTimestampMs = 0L
    private var lastTriggerTimestampMs = 0L

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat(buildNotification())

        if (!ShakeTriggerSettings.isEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        registerAccelerometer()
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterAccelerometer()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent?) {
        val sensorEvent = event ?: return
        if (sensorEvent.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (!ShakeTriggerSettings.isEnabled(this)) {
            stopSelf()
            return
        }

        val now = SystemClock.elapsedRealtime()
        val cooldownMs = ShakeTriggerSettings.getCooldownSeconds(this) * 1_000L
        if (lastTriggerTimestampMs > 0L && now - lastTriggerTimestampMs < cooldownMs) {
            return
        }

        val x = sensorEvent.values[0]
        val y = sensorEvent.values[1]
        val z = sensorEvent.values[2]
        val gForce = sqrt((x * x + y * y + z * z).toDouble()).toFloat() / SensorManager.GRAVITY_EARTH
        val threshold = ShakeTriggerSettings.getSensitivity(this).gThreshold

        if (gForce < threshold) return

        if (lastPeakTimestampMs == 0L || now - lastPeakTimestampMs > SHAKE_WINDOW_MS) {
            lastPeakTimestampMs = now
            peakCount = 1
        } else if (now - lastPeakTimestampMs >= MIN_PEAK_INTERVAL_MS) {
            lastPeakTimestampMs = now
            peakCount += 1
            if (peakCount >= REQUIRED_PEAKS) {
                peakCount = 0
                lastPeakTimestampMs = 0L
                lastTriggerTimestampMs = now
                handleShakeTriggered()
            }
        }
    }

    private fun handleShakeTriggered() {
        performGentleHaptic()

        val defaultSlot = QuickTriggerManager.loadDefaultPresetSlot(this)
        val preset = defaultSlot?.let { QuickTriggerManager.getPresetBySlot(this, it) }
        val defaults = QuickTriggerManager.loadDefaults(this)
        val callerName = preset?.callerName ?: defaults.callerName
        val callerNumber = preset?.callerNumber ?: defaults.callerNumber
        val delaySeconds = preset?.delaySeconds ?: defaults.delaySeconds

        val execution = QuickTriggerManager.executeFromDefaults(this)
        if (execution != QuickTriggerExecution.FAILED) {
            CallHistoryRepository.recordCall(
                context = this,
                callerName = callerName,
                callerNumber = callerNumber,
                delaySeconds = delaySeconds,
                sourceLabel = SOURCE_LABEL_SHAKE
            )
        }
    }

    private fun performGentleHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        HAPTIC_DURATION_MS,
                        VibrationEffect.DEFAULT_AMPLITUDE
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(HAPTIC_DURATION_MS)
            }
        }
    }

    private fun registerAccelerometer() {
        if (isSensorRegistered) return
        val manager = sensorManager ?: return
        val sensor = accelerometer ?: return
        isSensorRegistered = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    private fun unregisterAccelerometer() {
        if (!isSensorRegistered) return
        sensorManager?.unregisterListener(this)
        isSensorRegistered = false
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        createChannelIfNeeded()
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_quick_trigger_phone)
            .setContentTitle(NOTIFICATION_TITLE)
            .setContentText(NOTIFICATION_TEXT)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "veilcall_shake_trigger"
        private const val CHANNEL_NAME = "摇一摇触发"
        private const val NOTIFICATION_TITLE = "摇一摇触发已开启"
        private const val NOTIFICATION_TEXT = "连续摇晃手机可快速触发来电"
        private const val NOTIFICATION_ID = 202
        private const val SOURCE_LABEL_SHAKE = "摇一摇触发"

        private const val REQUIRED_PEAKS = 2
        private const val SHAKE_WINDOW_MS = 700L
        private const val MIN_PEAK_INTERVAL_MS = 120L
        private const val HAPTIC_DURATION_MS = 60L
    }
}
