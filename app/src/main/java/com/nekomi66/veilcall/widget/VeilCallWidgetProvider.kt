package com.nekomi66.veilcall.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.nekomi66.veilcall.MainActivity
import com.nekomi66.veilcall.QuickTriggerExecution
import com.nekomi66.veilcall.QuickTriggerManager
import com.nekomi66.veilcall.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VeilCallWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val views = buildRemoteViews(context)
        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TRIGGER_NOW -> handleTrigger(context, delaySeconds = 0)
            ACTION_TRIGGER_10S -> handleTrigger(context, delaySeconds = 10)
            ACTION_TRIGGER_30S -> handleTrigger(context, delaySeconds = 30)
        }
    }

    private fun handleTrigger(context: Context, delaySeconds: Int) {
        val result = QuickTriggerManager.executeFromInputs(
            context = context,
            callerName = null,
            callerNumber = null,
            delaySeconds = delaySeconds
        )
        val feedback = when (result) {
            QuickTriggerExecution.IMMEDIATE -> "正在立即触发虚拟来电…"
            QuickTriggerExecution.SCHEDULED -> "已预约 ${delaySeconds} 秒后虚拟来电"
            QuickTriggerExecution.FAILED -> "触发失败，请先在隐铃中配置号码与通话账号"
        }
        Toast.makeText(context.applicationContext, feedback, Toast.LENGTH_SHORT).show()
        updateAllWidgets(context)
    }

    companion object {
        const val ACTION_TRIGGER_NOW = "com.nekomi66.veilcall.widget.TRIGGER_NOW"
        const val ACTION_TRIGGER_10S = "com.nekomi66.veilcall.widget.TRIGGER_10S"
        const val ACTION_TRIGGER_30S = "com.nekomi66.veilcall.widget.TRIGGER_30S"

        private const val PREFS_NAME = "fake_call_prefs"
        private const val KEY_TIMER_ENDS_AT = "timer_ends_at"

        private const val REQUEST_CODE_OPEN_APP = 1000
        private const val REQUEST_CODE_TRIGGER_NOW = 1001
        private const val REQUEST_CODE_TRIGGER_10S = 1002
        private const val REQUEST_CODE_TRIGGER_30S = 1003

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, VeilCallWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isEmpty()) return
            val views = buildRemoteViews(context)
            appWidgetManager.updateAppWidget(appWidgetIds, views)
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_veilcall_quick)

            val defaults = QuickTriggerManager.loadDefaults(context)
            val callerSummary = when {
                defaults.callerName.isNotBlank() && defaults.callerNumber.isNotBlank() ->
                    "${defaults.callerName} · ${defaults.callerNumber}"
                defaults.callerName.isNotBlank() -> defaults.callerName
                defaults.callerNumber.isNotBlank() -> defaults.callerNumber
                else -> "未设置默认来电"
            }
            views.setTextViewText(R.id.widget_caller_summary, callerSummary)
            views.setTextViewText(R.id.widget_status_text, buildStatusText(context))

            views.setOnClickPendingIntent(
                R.id.widget_header_container,
                createOpenAppPendingIntent(context)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_now,
                createActionPendingIntent(context, ACTION_TRIGGER_NOW, REQUEST_CODE_TRIGGER_NOW)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_10s,
                createActionPendingIntent(context, ACTION_TRIGGER_10S, REQUEST_CODE_TRIGGER_10S)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_30s,
                createActionPendingIntent(context, ACTION_TRIGGER_30S, REQUEST_CODE_TRIGGER_30S)
            )

            return views
        }

        private fun buildStatusText(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val timerEndsAt = prefs.getLong(KEY_TIMER_ENDS_AT, 0L)
            val now = System.currentTimeMillis()
            if (timerEndsAt <= now) {
                return "点击下方按钮一键脱身"
            }
            val remainingSeconds = ((timerEndsAt - now + 999L) / 1000L).coerceAtLeast(1L)
            val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timerEndsAt))
            val remainingLabel = formatRemainingSeconds(remainingSeconds)
            return "已预约 $timeLabel 来电（约 $remainingLabel 后）"
        }

        private fun formatRemainingSeconds(totalSeconds: Long): String {
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return when {
                minutes <= 0L -> "${seconds}秒"
                seconds == 0L -> "${minutes}分钟"
                else -> "${minutes}分${seconds}秒"
            }
        }

        private fun createOpenAppPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_APP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun createActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, VeilCallWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
