package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CropSummaryOut(
    @SerialName("crop_name") val cropName: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("ideal_n") val idealN: Double = 80.0,
    @SerialName("ideal_p") val idealP: Double = 45.0,
    @SerialName("ideal_k") val idealK: Double = 40.0,
    @SerialName("optimal_ph") val optimalPh: Double = 6.5,
    @SerialName("optimal_temp_c") val optimalTempC: Double = 26.0,
    @SerialName("optimal_humidity_pct") val optimalHumidityPct: Double = 65.0,
    @SerialName("optimal_rainfall_mm") val optimalRainfallMm: Double = 100.0,
    val fertilisers: String? = null,
    @SerialName("common_disease") val commonDisease: String? = null,
    @SerialName("preventive_measure") val preventiveMeasure: String? = null,
    @SerialName("critical_micronutrients") val criticalMicronutrients: String? = null,
    @SerialName("deficiency_symptoms") val deficiencySymptoms: String? = null,
    @SerialName("micronutrient_advisory") val micronutrientAdvisory: String? = null,
    @SerialName("heat_stress_threshold_c") val heatStressThresholdC: Double? = null,
    @SerialName("flood_risk_rainfall_mm") val floodRiskRainfallMm: Double? = null,
)
