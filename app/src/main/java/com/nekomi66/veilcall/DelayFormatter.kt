package com.nekomi66.veilcall

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.os.ConfigurationCompat
import java.util.Locale

object DelayFormatter {

    fun formatLong(context: Context, seconds: Int): String {
        return format(context, seconds, wide = true)
    }

    fun formatShort(context: Context, seconds: Int): String {
        return format(context, seconds, wide = false)
    }

    private fun format(context: Context, seconds: Int, wide: Boolean): String {
        val safeSeconds = seconds.coerceAtLeast(0)
        val locale = ConfigurationCompat.getLocales(context.resources.configuration)[0]
            ?: Locale.getDefault()
        val isChinese = locale.language.equals("zh", ignoreCase = true) ||
            Locale.getDefault().language.equals("zh", ignoreCase = true)

        if (isChinese) {
            return formatChinese(safeSeconds)
        }

        if (safeSeconds == 0) return context.getString(R.string.delay_now)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            IcuDelayFormatter.format(locale, safeSeconds, wide)
        } else {
            formatFallback(safeSeconds, wide)
        }
    }

    private fun formatChinese(seconds: Int): String {
        if (seconds <= 0) return "立即"
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remainingSeconds = seconds % 60
        val parts = buildList {
            if (hours > 0) add("$hours 小时")
            if (minutes > 0) add("$minutes 分")
            if (remainingSeconds > 0) add("$remainingSeconds 秒")
        }
        return parts.joinToString(" ")
    }

    // Android 6 (API 23): no android.icu, so use clean English formatting.
    private fun formatFallback(seconds: Int, wide: Boolean): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remainingSeconds = seconds % 60
        val parts = buildList {
            if (hours > 0) {
                add(if (wide) "$hours ${if (hours == 1) "hour" else "hours"}" else "$hours hr")
            }
            if (minutes > 0) {
                add(if (wide) "$minutes ${if (minutes == 1) "minute" else "minutes"}" else "$minutes min")
            }
            if (remainingSeconds > 0) {
                add(if (wide) "$remainingSeconds ${if (remainingSeconds == 1) "second" else "seconds"}" else "$remainingSeconds s")
            }
        }
        return parts.joinToString(" ")
    }
}

@RequiresApi(Build.VERSION_CODES.N)
private object IcuDelayFormatter {

    fun format(locale: Locale, safeSeconds: Int, wide: Boolean): String {
        val width = if (wide) MeasureFormat.FormatWidth.WIDE else MeasureFormat.FormatWidth.SHORT
        val formatter = MeasureFormat.getInstance(locale, width)
        val hours = safeSeconds / 3600
        val minutes = (safeSeconds % 3600) / 60
        val remainingSeconds = safeSeconds % 60

        val measures = buildList {
            if (hours > 0) add(Measure(hours.toLong(), MeasureUnit.HOUR))
            if (minutes > 0) add(Measure(minutes.toLong(), MeasureUnit.MINUTE))
            if (remainingSeconds > 0) add(Measure(remainingSeconds.toLong(), MeasureUnit.SECOND))
        }

        return if (measures.size == 1) {
            formatter.format(measures.first())
        } else {
            formatter.formatMeasures(*measures.toTypedArray())
        }
    }
}
