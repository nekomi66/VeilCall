package com.nekomi66.veilcall.scenarios

enum class ScenarioCategory(val label: String) {
    WORK("职场脱身"),
    LIFE("日常应急"),
    FAMILY("家人朋友"),
    CUSTOM("自定义")
}

data class CallScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ScenarioCategory,
    val callerName: String,
    val callerNumber: String,
    val delaySeconds: Int,
    val ttsScript: String,
    val repeatTts: Boolean = false,
    val speakerDefault: Boolean = false,
    val isBuiltIn: Boolean = false
)
