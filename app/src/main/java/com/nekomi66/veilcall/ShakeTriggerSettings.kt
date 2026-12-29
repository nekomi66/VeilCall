package com.nekomi66.veilcall

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

enum class ShakeSensitivity(val key: String, val gThreshold: Float) {
    LOW("low", 2.9f),
    MEDIUM("medium", 2.35f),
    HIGH("high", 1.85f);

    companion object {
        fun fromKey(key: String?): ShakeSensitivity {
            return entries.firstOrNull { it.key == key } ?: MEDIUM
        }
    }
}

object ShakeTriggerSettings {
    private const val PREFS_NAME = "fake_call_prefs"
    private const val KEY_SHAKE_ENABLED = "shake_trigger_enabled"
    private const val KEY_SHAKE_SENSITIVITY = "shake_trigger_sensitivity"
    private const val KEY_SHAKE_COOLDOWN_SECONDS = "shake_trigger_cooldown_seconds"

    const val DEFAULT_COOLDOWN_SECONDS = 15
    const val MIN_COOLDOWN_SECONDS = 5
    const val MAX_COOLDOWN_SECONDS = 120

    fun isEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SHAKE_ENABLED, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHAKE_ENABLED, enabled)
            .apply()
    }

    fun getSensitivity(context: Context): ShakeSensitivity {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = prefs.getString(KEY_SHAKE_SENSITIVITY, ShakeSensitivity.MEDIUM.key)
        return ShakeSensitivity.fromKey(key)
    }

    fun setSensitivity(context: Context, sensitivity: ShakeSensitivity) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SHAKE_SENSITIVITY, sensitivity.key)
            .apply()
    }

    fun getCooldownSeconds(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_SHAKE_COOLDOWN_SECONDS, DEFAULT_COOLDOWN_SECONDS)
            .coerceIn(MIN_COOLDOWN_SECONDS, MAX_COOLDOWN_SECONDS)
    }

    fun setCooldownSeconds(context: Context, seconds: Int) {
        val clamped = seconds.coerceIn(MIN_COOLDOWN_SECONDS, MAX_COOLDOWN_SECONDS)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SHAKE_COOLDOWN_SECONDS, clamped)
            .apply()
    }

    fun syncServiceState(context: Context) {
        val appContext = context.applicationContext
        val intent = Intent(appContext, ShakeTriggerService::class.java)
        runCatching {
            if (isEnabled(appContext)) {
                ContextCompat.startForegroundService(appContext, intent)
            } else {
                appContext.stopService(intent)
            }
        }
    }
}
