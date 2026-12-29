package com.nekomi66.veilcall.audio

import android.content.Context

enum class AmbientSoundPreset(
    val key: String,
    val label: String,
    val description: String
) {
    OFF("off", "关闭", "安静通话环境"),
    OFFICE("office", "办公室", "柔和空调底噪与隐约键盘声"),
    TRAFFIC("traffic", "城市街道", "低频车流与户外风声"),
    CAFE("cafe", "咖啡厅", "轻柔室内人声与白噪氛围"),
    RAIN("rain", "雨声", "绵密自然的窗外雨声"),
    WEAK_SIGNAL("weak_signal", "信号干扰", "模拟信号微弱与沙沙电流断续声");

    companion object {
        fun fromKey(key: String?): AmbientSoundPreset {
            return entries.firstOrNull { it.key == key } ?: OFF
        }
    }
}

object AmbientSoundSettings {
    private const val PREFS_NAME = "fake_call_prefs"
    private const val KEY_AMBIENT_PRESET = "ambient_sound_preset"
    private const val KEY_AMBIENT_VOLUME = "ambient_sound_volume"

    const val MIN_VOLUME = 0.1f
    const val MAX_VOLUME = 1.0f
    const val DEFAULT_VOLUME = 0.35f

    fun getPreset(context: Context): AmbientSoundPreset {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = prefs.getString(KEY_AMBIENT_PRESET, AmbientSoundPreset.OFF.key)
        return AmbientSoundPreset.fromKey(key)
    }

    fun setPreset(context: Context, preset: AmbientSoundPreset) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AMBIENT_PRESET, preset.key)
            .apply()
    }

    fun getVolume(context: Context): Float {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_AMBIENT_VOLUME, DEFAULT_VOLUME)
            .coerceIn(MIN_VOLUME, MAX_VOLUME)
    }

    fun setVolume(context: Context, volume: Float) {
        val clamped = volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_AMBIENT_VOLUME, clamped)
            .apply()
    }
}
