package com.nekomi66.veilcall

import android.content.Context

object FollowUpCallSettings {
    private const val PREFS_NAME = "fake_call_prefs"

    private const val KEY_FOLLOW_UP_ENABLED = "follow_up_call_enabled"
    private const val KEY_FOLLOW_UP_DELAY_SECONDS = "follow_up_call_delay_seconds"
    private const val KEY_FOLLOW_UP_MAX_COUNT = "follow_up_call_max_count"
    private const val KEY_FOLLOW_UP_REMAINING_COUNT = "follow_up_call_remaining_count"
    private const val KEY_AUTO_HANGUP_SECONDS = "auto_hangup_seconds"

    const val DEFAULT_FOLLOW_UP_DELAY_SECONDS = 20
    const val MIN_FOLLOW_UP_DELAY_SECONDS = 10
    const val MAX_FOLLOW_UP_DELAY_SECONDS = 120

    const val DEFAULT_FOLLOW_UP_MAX_COUNT = 2
    const val MIN_FOLLOW_UP_MAX_COUNT = 1
    const val MAX_FOLLOW_UP_MAX_COUNT = 3

    const val DEFAULT_AUTO_HANGUP_SECONDS = 0
    val AUTO_HANGUP_OPTIONS: List<Int> = listOf(0, 30, 60, 180, 300)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isFollowUpEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_FOLLOW_UP_ENABLED, false)
    }

    fun setFollowUpEnabled(context: Context, enabled: Boolean) {
        prefs(context)
            .edit()
            .putBoolean(KEY_FOLLOW_UP_ENABLED, enabled)
            .apply()
    }

    fun getFollowUpDelaySeconds(context: Context): Int {
        return prefs(context)
            .getInt(KEY_FOLLOW_UP_DELAY_SECONDS, DEFAULT_FOLLOW_UP_DELAY_SECONDS)
            .coerceIn(MIN_FOLLOW_UP_DELAY_SECONDS, MAX_FOLLOW_UP_DELAY_SECONDS)
    }

    fun setFollowUpDelaySeconds(context: Context, seconds: Int) {
        val clamped = seconds.coerceIn(MIN_FOLLOW_UP_DELAY_SECONDS, MAX_FOLLOW_UP_DELAY_SECONDS)
        prefs(context)
            .edit()
            .putInt(KEY_FOLLOW_UP_DELAY_SECONDS, clamped)
            .apply()
    }

    fun getFollowUpMaxCount(context: Context): Int {
        return prefs(context)
            .getInt(KEY_FOLLOW_UP_MAX_COUNT, DEFAULT_FOLLOW_UP_MAX_COUNT)
            .coerceIn(MIN_FOLLOW_UP_MAX_COUNT, MAX_FOLLOW_UP_MAX_COUNT)
    }

    fun setFollowUpMaxCount(context: Context, count: Int) {
        val clamped = count.coerceIn(MIN_FOLLOW_UP_MAX_COUNT, MAX_FOLLOW_UP_MAX_COUNT)
        prefs(context)
            .edit()
            .putInt(KEY_FOLLOW_UP_MAX_COUNT, clamped)
            .apply()
    }

    fun getRemainingFollowUps(context: Context): Int {
        return prefs(context)
            .getInt(KEY_FOLLOW_UP_REMAINING_COUNT, 0)
            .coerceIn(0, MAX_FOLLOW_UP_MAX_COUNT)
    }

    fun setRemainingFollowUps(context: Context, count: Int) {
        val clamped = count.coerceIn(0, MAX_FOLLOW_UP_MAX_COUNT)
        prefs(context)
            .edit()
            .putInt(KEY_FOLLOW_UP_REMAINING_COUNT, clamped)
            .apply()
    }

    fun resetFollowUpCounter(context: Context) {
        prefs(context)
            .edit()
            .putInt(KEY_FOLLOW_UP_REMAINING_COUNT, 0)
            .apply()
    }

    fun getAutoHangupSeconds(context: Context): Int {
        return prefs(context)
            .getInt(KEY_AUTO_HANGUP_SECONDS, DEFAULT_AUTO_HANGUP_SECONDS)
            .coerceAtLeast(0)
    }

    fun setAutoHangupSeconds(context: Context, seconds: Int) {
        prefs(context)
            .edit()
            .putInt(KEY_AUTO_HANGUP_SECONDS, seconds.coerceAtLeast(0))
            .apply()
    }
}
