package com.nekomi66.veilcall.scenarios

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

object ScenarioRepository {

    private const val PREFS_NAME = "fake_call_prefs"
    private const val KEY_CUSTOM_SCENARIOS = "veilcall_custom_scenarios_v1"

    private const val FIELD_ID = "id"
    private const val FIELD_TITLE = "title"
    private const val FIELD_SUBTITLE = "subtitle"
    private const val FIELD_CATEGORY = "category"
    private const val FIELD_CALLER_NAME = "callerName"
    private const val FIELD_CALLER_NUMBER = "callerNumber"
    private const val FIELD_DELAY_SECONDS = "delaySeconds"
    private const val FIELD_TTS_SCRIPT = "ttsScript"
    private const val FIELD_REPEAT_TTS = "repeatTts"
    private const val FIELD_SPEAKER_DEFAULT = "speakerDefault"

    /**
     * Loads all scenarios with user custom scenarios listed first, followed by built-in scenarios.
     */
    fun loadAllScenarios(context: Context): List<CallScenario> {
        return loadCustomScenarios(context) + BuiltInScenarios.all
    }

    /**
     * Loads user-created custom scenarios persisted in SharedPreferences.
     */
    fun loadCustomScenarios(context: Context): List<CallScenario> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_CUSTOM_SCENARIOS, null) ?: return emptyList()
        if (rawJson.isBlank()) return emptyList()

        return try {
            val array = JSONArray(rawJson)
            val result = ArrayList<CallScenario>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                parseScenario(obj)?.let { result.add(it) }
            }
            result
        } catch (_: JSONException) {
            emptyList()
        }
    }

    /**
     * Saves (inserts at the front or updates in place by id) a custom scenario and returns
     * the updated full scenario list (custom first, then built-in).
     */
    fun saveCustomScenario(context: Context, scenario: CallScenario): List<CallScenario> {
        val normalized = scenario.copy(
            id = scenario.id.ifBlank { "custom_${UUID.randomUUID()}" },
            delaySeconds = scenario.delaySeconds.coerceAtLeast(0),
            isBuiltIn = false
        )
        val existing = loadCustomScenarios(context).toMutableList()
        val index = existing.indexOfFirst { it.id == normalized.id }
        if (index >= 0) {
            existing[index] = normalized
        } else {
            existing.add(0, normalized)
        }
        persistCustomScenarios(context, existing)
        return existing + BuiltInScenarios.all
    }

    /**
     * Deletes a custom scenario by its id and returns the updated full scenario list
     * (custom first, then built-in).
     */
    fun deleteCustomScenario(context: Context, scenarioId: String): List<CallScenario> {
        val updated = loadCustomScenarios(context).filterNot { it.id == scenarioId }
        persistCustomScenarios(context, updated)
        return updated + BuiltInScenarios.all
    }

    fun findScenarioById(context: Context, scenarioId: String): CallScenario? {
        return loadAllScenarios(context).firstOrNull { it.id == scenarioId }
    }

    private fun persistCustomScenarios(context: Context, scenarios: List<CallScenario>) {
        val array = JSONArray()
        for (scenario in scenarios) {
            array.put(toJsonObject(scenario))
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_SCENARIOS, array.toString())
            .apply()
    }

    private fun toJsonObject(scenario: CallScenario): JSONObject {
        return JSONObject().apply {
            put(FIELD_ID, scenario.id)
            put(FIELD_TITLE, scenario.title)
            put(FIELD_SUBTITLE, scenario.subtitle)
            put(FIELD_CATEGORY, scenario.category.name)
            put(FIELD_CALLER_NAME, scenario.callerName)
            put(FIELD_CALLER_NUMBER, scenario.callerNumber)
            put(FIELD_DELAY_SECONDS, scenario.delaySeconds)
            put(FIELD_TTS_SCRIPT, scenario.ttsScript)
            put(FIELD_REPEAT_TTS, scenario.repeatTts)
            put(FIELD_SPEAKER_DEFAULT, scenario.speakerDefault)
        }
    }

    private fun parseScenario(obj: JSONObject): CallScenario? {
        val id = obj.optString(FIELD_ID, "").trim()
        val title = obj.optString(FIELD_TITLE, "").trim()
        val callerName = obj.optString(FIELD_CALLER_NAME, "").trim()
        if (id.isEmpty() || (title.isEmpty() && callerName.isEmpty())) {
            return null
        }

        val categoryName = obj.optString(FIELD_CATEGORY, ScenarioCategory.CUSTOM.name)
        val category = ScenarioCategory.entries.firstOrNull { it.name == categoryName }
            ?: ScenarioCategory.CUSTOM

        return CallScenario(
            id = id,
            title = title.ifEmpty { callerName },
            subtitle = obj.optString(FIELD_SUBTITLE, ""),
            category = category,
            callerName = callerName.ifEmpty { title },
            callerNumber = obj.optString(FIELD_CALLER_NUMBER, ""),
            delaySeconds = obj.optInt(FIELD_DELAY_SECONDS, 5).coerceAtLeast(0),
            ttsScript = obj.optString(FIELD_TTS_SCRIPT, ""),
            repeatTts = obj.optBoolean(FIELD_REPEAT_TTS, false),
            speakerDefault = obj.optBoolean(FIELD_SPEAKER_DEFAULT, false),
            isBuiltIn = false
        )
    }
}
