package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: String,
)

@Serializable
data class ChatRequest(
    val message: String,
    @SerialName("crop_type") val cropType: String? = null,
    @SerialName("crop_stage") val cropStage: String? = null,
    @SerialName("current_condition") val currentCondition: String? = null,
    val location: String? = null,
    val language: String = "en",
    val history: List<ChatMessageDto> = emptyList(),
)

@Serializable
data class ActionStep(
    @SerialName("step_number") val stepNumber: Int = 1,
    val title: String = "",
    val instruction: String = "",
    @SerialName("dosage_or_metric") val dosageOrMetric: String? = null,
    @SerialName("timing_window") val timingWindow: String? = null,
    @SerialName("safety_precaution") val safetyPrecaution: String? = null,
    val source: String? = null,
)

@Serializable
data class ClarifyingQuestion(
    val field: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
)

@Serializable
data class ChatResponse(
    val reply: String = "",
    val language: String = "en",
    @SerialName("audio_readout_text") val audioReadoutText: String? = null,
    @SerialName("quick_suggestions") val quickSuggestions: List<String> = emptyList(),
    val actions: List<ActionStep> = emptyList(),
    @SerialName("clarifying_question") val clarifyingQuestion: ClarifyingQuestion? = null,
    @SerialName("source_attribution") val sourceAttribution: String? = null,
)
