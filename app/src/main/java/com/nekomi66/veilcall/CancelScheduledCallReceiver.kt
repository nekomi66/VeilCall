package com.nekomi66.veilcall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.nekomi66.veilcall.widget.VeilCallWidgetProvider

class CancelScheduledCallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_CANCEL_SCHEDULED) return

        FakeCallAlarmScheduler.cancel(context)

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TIMER_ENDS_AT)
            .putInt(KEY_ACTIVE_PRESET_SLOT, -1)
            .apply()

        ScheduledCallNotificationHelper.cancelNotification(context)
        QuickTriggerManager.refreshQuickSettingsTiles(context)
        VeilCallWidgetProvider.updateAllWidgets(context)

        Toast.makeText(context.applicationContext, "已取消预约来电", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val ACTION_CANCEL_SCHEDULED = "com.nekomi66.veilcall.action.CANCEL_SCHEDULED"

        private const val PREFS_NAME = "fake_call_prefs"
        private const val KEY_TIMER_ENDS_AT = "timer_ends_at"
        private const val KEY_ACTIVE_PRESET_SLOT = "quick_trigger_active_preset_slot"
    }
}
