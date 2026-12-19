package com.agrovision.agro.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GeoFarmPoint(
    @SerialName("farm_id") val farmId: String = "",
    val state: String = "",
    val district: String = "",
    val block: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val crop: String = "",
    @SerialName("soil_n") val soilN: Double = 0.0,
    @SerialName("soil_p") val soilP: Double = 0.0,
    @SerialName("soil_k") val soilK: Double = 0.0,
    @SerialName("soil_ph") val soilPh: Double = 6.5,
    @SerialName("live_moisture_pct") val liveMoisturePct: Double = 0.0,
    @SerialName("live_temp_c") val liveTempC: Double = 0.0,
    @SerialName("live_humidity_pct") val liveHumidityPct: Double = 0.0,
    @SerialName("live_rainfall_mm") val liveRainfallMm: Double = 0.0,
    @SerialName("visual_diagnosis") val visualDiagnosis: String = "",
    @SerialName("risk_score") val riskScore: Int = 0,
    @SerialName("risk_level") val riskLevel: String = "Optimal",
    @SerialName("boundary_available") val boundaryAvailable: Boolean = false,
    @SerialName("boundary_coordinates") val boundaryCoordinates: List<List<Double>>? = null,
    @SerialName("acreage_hectares") val acreageHectares: Double? = null,
    @SerialName("survey_status") val surveyStatus: String = "",
    @SerialName("telemetry_timestamp") val telemetryTimestamp: String = "",
    @SerialName("observed_metrics") val observedMetrics: List<String> = emptyList(),
    @SerialName("modeled_metrics") val modeledMetrics: List<String> = emptyList(),
    @SerialName("missing_metrics") val missingMetrics: List<String> = emptyList(),
    @SerialName("sporulation_risk") val sporulationRisk: String = "",
    @SerialName("recommended_action") val recommendedAction: String = "",
    @SerialName("distance_km") val distanceKm: Double? = null,
)

@Serializable
data class GeospatialSummaryOut(
    @SerialName("total_farms") val totalFarms: Int = 0,
    @SerialName("high_risk_farms") val highRiskFarms: Int = 0,
    @SerialName("moderate_risk_farms") val moderateRiskFarms: Int = 0,
    @SerialName("optimal_health_farms") val optimalHealthFarms: Int = 0,
    @SerialName("surveyed_parcels_count") val surveyedParcelsCount: Int = 0,
    @SerialName("boundary_coverage_pct") val boundaryCoveragePct: Double = 0.0,
    @SerialName("average_soil_n") val averageSoilN: Double = 0.0,
    @SerialName("average_soil_p") val averageSoilP: Double = 0.0,
    @SerialName("average_soil_k") val averageSoilK: Double = 0.0,
    @SerialName("average_soil_ph") val averageSoilPh: Double = 0.0,
    @SerialName("average_moisture") val averageMoisture: Double = 0.0,
    @SerialName("average_temperature") val averageTemperature: Double = 0.0,
    @SerialName("average_humidity") val averageHumidity: Double = 0.0,
    val states: List<String> = emptyList(),
    val districts: List<String> = emptyList(),
    val crops: List<String> = emptyList(),
    @SerialName("data_freshness") val dataFreshness: String = "",
)

@Serializable
data class GeoBaseLayer(
    val id: String = "",
    val name: String = "",
    val status: String = "",
    val available: Boolean = true,
    @SerialName("fallback_notice") val fallbackNotice: String? = null,
)

@Serializable
data class GeoOverlayLayer(
    val id: String = "",
    val name: String = "",
    val count: Int? = null,
    @SerialName("coverage_pct") val coveragePct: Double? = null,
    val type: String = "",
    val status: String = "",
)

@Serializable
data class GeospatialLayersOut(
    @SerialName("base_layers") val baseLayers: List<GeoBaseLayer> = emptyList(),
    val overlays: List<GeoOverlayLayer> = emptyList(),
    val fallbacks: Map<String, String> = emptyMap(),
)
