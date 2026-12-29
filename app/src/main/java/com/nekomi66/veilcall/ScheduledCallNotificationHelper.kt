package com.nekomi66.veilcall

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScheduledCallNotificationHelper {
    const val CHANNEL_ID = "veilcall_scheduled_countdown"
    private const val CHANNEL_NAME = "预约来电提醒"
    private const val NOTIFICATION_ID = 3101
    private const val REQUEST_CODE_OPEN_APP = 3102
    private const val REQUEST_CODE_CANCEL_ACTION = 3103

    fun showScheduledNotification(
        context: Context,
        @Suppress("UNUSED_PARAMETER") callerLabel: String,
        triggerAtMillis: Long
    ) {
        runCatching {
            val appContext = context.applicationContext
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            ensureChannel(appContext)

            val formattedTime = SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(Date(triggerAtMillis))

            val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                appContext,
                REQUEST_CODE_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cancelIntent = Intent(appContext, CancelScheduledCallReceiver::class.java).apply {
                action = CancelScheduledCallReceiver.ACTION_CANCEL_SCHEDULED
            }
            val cancelPendingIntent = PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE_CANCEL_ACTION,
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_quick_trigger_phone)
                .setContentTitle("隐铃 · 待机提醒")
                .setContentText("将在 $formattedTime 触发提醒 · 点击下方可取消")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setSilent(true)
                .setOngoing(true)
                .setAutoCancel(false)
                .setShowWhen(false)
                .setContentIntent(openAppPendingIntent)
                .addAction(0, "取消预约", cancelPendingIntent)
                .build()

            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancelNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }
}
