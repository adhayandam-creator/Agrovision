package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HealthCheckOut(
    val status: String = "",
    val platform: String = "AGROVISION",
    @SerialName("vision_ai_ready") val visionAiReady: Boolean = false,
    val classes: List<String> = emptyList(),
)

@Serializable
data class ImageScanOut(
    val id: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("original_filename") val originalFilename: String? = null,
)

@Serializable
data class DifferentialCandidateOut(
    val condition: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("confidence_percent") val confidencePercent: Double = 0.0,
)

@Serializable
data class PredictionOut(
    @SerialName("primary_condition") val primaryCondition: String = "",
    @SerialName("condition_display_name") val conditionDisplayName: String = "",
    @SerialName("confidence_percent") val confidencePercent: Double = 0.0,
    val severity: String = "Low",
    @SerialName("is_low_confidence") val isLowConfidence: Boolean = false,
    @SerialName("all_probabilities") val allProbabilities: Map<String, Double> = emptyMap(),
    @SerialName("quality_warnings") val qualityWarnings: List<String> = emptyList(),
    @SerialName("is_ood_suspect") val isOodSuspect: Boolean = false,
    @SerialName("leaf_lesion_pct") val leafLesionPct: Double? = null,
    @SerialName("top_candidates") val topCandidates: List<DifferentialCandidateOut> = emptyList(),
    @SerialName("needs_differential") val needsDifferential: Boolean = false,
)

@Serializable
data class TelemetryItem(
    val parameter: String = "",
    @SerialName("parameter_key") val parameterKey: String = "",
    @SerialName("current_value") val currentValue: Double = 0.0,
    @SerialName("recommended_value") val recommendedValue: Double = 0.0,
    val unit: String = "",
    val status: String = "",
    @SerialName("status_level") val statusLevel: String = "good",
    val advice: String = "",
)

@Serializable
data class RiskAssessmentOut(
    @SerialName("risk_score") val riskScore: Int = 0,
    @SerialName("risk_level") val riskLevel: String = "Low",
    val temperature: Double? = null,
    val humidity: Double? = null,
    val rainfall: Double? = null,
    @SerialName("soil_n") val soilN: Double? = null,
    @SerialName("soil_p") val soilP: Double? = null,
    @SerialName("soil_k") val soilK: Double? = null,
    @SerialName("soil_ph") val soilPh: Double? = null,
    @SerialName("soil_moisture") val soilMoisture: Double? = null,
    @SerialName("recommended_n") val recommendedN: Double? = null,
    @SerialName("recommended_p") val recommendedP: Double? = null,
    @SerialName("recommended_k") val recommendedK: Double? = null,
    @SerialName("recommended_ph") val recommendedPh: Double? = null,
    @SerialName("recommended_moisture") val recommendedMoisture: Double? = null,
    @SerialName("contributing_factors") val contributingFactors: List<String> = emptyList(),
    @SerialName("telemetry_comparison") val telemetryComparison: List<TelemetryItem> = emptyList(),
)

@Serializable
data class AdvisoryOut(
    @SerialName("immediate_action") val immediateAction: String = "",
    @SerialName("organic_treatment") val organicTreatment: String? = null,
    @SerialName("chemical_treatment") val chemicalTreatment: String? = null,
    @SerialName("dosage_and_application") val dosageAndApplication: String? = null,
    @SerialName("ipm_recommendations") val ipmRecommendations: String? = null,
    @SerialName("spray_timing_window") val sprayTimingWindow: String? = null,
    @SerialName("harvest_safety_interval_days") val harvestSafetyIntervalDays: Int = 7,
    @SerialName("monitoring_guide") val monitoringGuide: String? = null,
    @SerialName("audio_readout_text") val audioReadoutText: String? = null,
    @SerialName("audio_readout_by_lang") val audioReadoutByLang: Map<String, String> = emptyMap(),
)

@Serializable
data class DiagnosisReportOut(
    @SerialName("report_id") val reportId: String,
    val status: String = "ANALYZED",
    @SerialName("crop_type") val cropType: String = "",
    @SerialName("crop_stage") val cropStage: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("farmer_symptoms") val farmerSymptoms: String? = null,
    @SerialName("audio_transcript") val audioTranscript: String? = null,
    val images: List<ImageScanOut> = emptyList(),
    val prediction: PredictionOut = PredictionOut(),
    @SerialName("risk_assessment") val riskAssessment: RiskAssessmentOut = RiskAssessmentOut(),
    val advisory: AdvisoryOut = AdvisoryOut(),
    @SerialName("sms_dispatched") val smsDispatched: Boolean = true,
    @SerialName("sms_text") val smsText: String? = null,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class FeedbackCreateRequest(
    @SerialName("report_id") val reportId: String,
    val outcome: String,
    val comments: String? = null,
)

@Serializable
data class FeedbackOut(
    val id: String = "",
    @SerialName("report_id") val reportId: String = "",
    val outcome: String = "",
    val comments: String? = null,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class SmsOut(
    val id: String = "",
    @SerialName("report_id") val reportId: String? = null,
    @SerialName("phone_number") val phoneNumber: String = "",
    @SerialName("message_text") val messageText: String = "",
    val status: String = "",
    @SerialName("sent_at") val sentAt: String = "",
)

@Serializable
data class ResendSmsRequest(
    @SerialName("report_id") val reportId: String,
    @SerialName("phone_number") val phoneNumber: String,
)
