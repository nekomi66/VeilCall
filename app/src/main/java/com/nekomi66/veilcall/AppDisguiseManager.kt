package com.nekomi66.veilcall

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class AppDisguiseMode(
    val key: String,
    val label: String,
    val subtitle: String,
    val aliasClassName: String
) {
    DEFAULT(
        key = "default",
        label = "隐铃（默认）",
        subtitle = "显示原版隐铃图标与名称",
        aliasClassName = "com.nekomi66.veilcall.MainActivityAliasDefault"
    ),
    CALCULATOR(
        key = "calculator",
        label = "计算器",
        subtitle = "桌面伪装为系统计算器",
        aliasClassName = "com.nekomi66.veilcall.MainActivityAliasCalculator"
    ),
    NOTES(
        key = "notes",
        label = "便签",
        subtitle = "桌面伪装为日常便签应用",
        aliasClassName = "com.nekomi66.veilcall.MainActivityAliasNotes"
    ),
    CALENDAR(
        key = "calendar",
        label = "日历",
        subtitle = "桌面伪装为简约日历",
        aliasClassName = "com.nekomi66.veilcall.MainActivityAliasCalendar"
    );

    companion object {
        fun fromKey(key: String?): AppDisguiseMode {
            return entries.firstOrNull { it.key == key } ?: DEFAULT
        }
    }
}

object AppDisguiseManager {
    private const val PREFS_NAME = "fake_call_prefs"
    private const val KEY_APP_DISGUISE_MODE = "app_disguise_mode"

    fun getCurrentMode(context: Context): AppDisguiseMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedKey = prefs.getString(KEY_APP_DISGUISE_MODE, AppDisguiseMode.DEFAULT.key)
        return AppDisguiseMode.fromKey(savedKey)
    }

    fun applyMode(context: Context, mode: AppDisguiseMode): Boolean {
        val appContext = context.applicationContext ?: context
        val packageManager = appContext.packageManager
        val packageName = appContext.packageName
        return runCatching {
            val targetComponent = ComponentName(packageName, mode.aliasClassName)
            packageManager.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            AppDisguiseMode.entries
                .filter { it != mode }
                .forEach { other ->
                    val component = ComponentName(packageName, other.aliasClassName)
                    packageManager.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_APP_DISGUISE_MODE, mode.key)
                .apply()
        }.isSuccess
    }
}
