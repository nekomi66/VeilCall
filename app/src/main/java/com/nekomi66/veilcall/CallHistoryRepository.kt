package com.nekomi66.veilcall

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CallHistoryEntry(
    val id: String,
    val callerName: String,
    val callerNumber: String,
    val timestampMillis: Long,
    val delaySeconds: Int,
    val sourceLabel: String
)

object CallHistoryRepository {
    private const val PREFS_NAME = "fake_call_prefs"
    private const val KEY_CALL_HISTORY = "veilcall_call_history_v1"
    const val MAX_ENTRIES = 20

    fun loadHistory(context: Context): List<CallHistoryEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CALL_HISTORY, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id").orEmpty()
                    if (id.isBlank()) continue
                    add(
                        CallHistoryEntry(
                            id = id,
                            callerName = item.optString("callerName").orEmpty(),
                            callerNumber = item.optString("callerNumber").orEmpty(),
                            timestampMillis = item.optLong("timestampMillis", 0L),
                            delaySeconds = item.optInt("delaySeconds", 0).coerceAtLeast(0),
                            sourceLabel = item.optString("sourceLabel").orEmpty()
                        )
                    )
                }
            }.take(MAX_ENTRIES)
        }.getOrDefault(emptyList())
    }

    fun recordCall(
        context: Context,
        callerName: String,
        callerNumber: String,
        delaySeconds: Int,
        sourceLabel: String
    ): List<CallHistoryEntry> {
        val entry = CallHistoryEntry(
            id = UUID.randomUUID().toString(),
            callerName = callerName.trim(),
            callerNumber = callerNumber.trim(),
            timestampMillis = System.currentTimeMillis(),
            delaySeconds = delaySeconds.coerceAtLeast(0),
            sourceLabel = sourceLabel.trim()
        )
        val updated = (listOf(entry) + loadHistory(context)).take(MAX_ENTRIES)
        saveHistory(context, updated)
        return updated
    }

    fun deleteEntry(context: Context, id: String): List<CallHistoryEntry> {
        val updated = loadHistory(context).filterNot { it.id == id }
        saveHistory(context, updated)
        return updated
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_CALL_HISTORY)
            .apply()
    }

    private fun saveHistory(context: Context, entries: List<CallHistoryEntry>) {
        val array = JSONArray()
        entries.take(MAX_ENTRIES).forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("callerName", entry.callerName)
                    .put("callerNumber", entry.callerNumber)
                    .put("timestampMillis", entry.timestampMillis)
                    .put("delaySeconds", entry.delaySeconds)
                    .put("sourceLabel", entry.sourceLabel)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CALL_HISTORY, array.toString())
            .apply()
    }
}
